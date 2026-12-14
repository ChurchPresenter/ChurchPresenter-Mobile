package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests [CalendarDocument]'s edits and [RowTiming]'s questions: a delete has to outrank the
 * copy it removed on every device, and a template saved under an existing name replaces it
 * rather than piling up a second one.
 */
class CalendarDocumentTest {

    private fun service(
        id: String,
        date: String = "2026-12-20",
        time: String = "10:00",
        version: Long = 0,
        rev: Long = 0,
    ) = PlannedService(id = id, date = date, name = "Sunday", startTime = time, version = version, rev = rev)

    @Test
    fun servicesOnADayComeInStartTimeOrder() {
        val document = CalendarDocument().withServices(
            listOf(
                service("late", time = "18:00"),
                service("early", time = "09:00"),
                service("other", date = "2026-12-21"),
            ),
        )

        assertEquals(listOf("early", "late"), document.servicesOn("2026-12-20").map { it.id })
        assertEquals(setOf("2026-12-20", "2026-12-21"), document.plannedDates())
    }

    @Test
    fun savingAServiceWithAKnownIdReplacesIt() {
        val document = CalendarDocument().withService(service("a")).withService(service("a", time = "11:00"))

        assertEquals(listOf("11:00"), document.services.map { it.startTime })
    }

    @Test
    fun deletingAServiceOutranksTheCopyItRemoved() {
        val document = CalendarDocument(pendingPush = setOf("a"))
            .withService(service("a", version = 4, rev = 9))
            .withoutService("a", at = "2026-12-14T10:00:00Z")

        assertNull(document.serviceById("a"))
        assertEquals("2026-12-14T10:00:00Z", document.deletedServices["a"])
        assertEquals(5L, document.deletedVersions["a"])
        assertEquals(9L, document.deletedRevs["a"])
        assertFalse("a" in document.pendingPush)
        assertTrue("a" in document.pendingDeletes)
    }

    @Test
    fun deletingAgainCountsOnFromTheLastDeletion() {
        val document = CalendarDocument(deletedVersions = mapOf("a" to 7L), deletedRevs = mapOf("a" to 3L))
            .withoutService("a", at = "2026-12-14T10:00:00Z")

        assertEquals(8L, document.deletedVersions["a"])
        assertEquals(3L, document.deletedRevs["a"])
    }

    @Test
    fun deletingAServiceNeverSeenStartsAtOne() {
        val document = CalendarDocument().withoutService("ghost", at = "2026-12-14T10:00:00Z")

        assertEquals(1L, document.deletedVersions["ghost"])
        assertEquals(0L, document.deletedRevs["ghost"])
    }

    @Test
    fun aTemplateSavedUnderAnExistingNameReplacesIt() {
        val document = CalendarDocument()
            .withTemplate(SavedTemplate("t1", "Sunday morning"))
            .withTemplate(SavedTemplate("t2", "SUNDAY MORNING", startTime = "09:30"))
            .withTemplate(SavedTemplate("t3", "Evening"))

        assertEquals(listOf("t2", "t3"), document.templates.map { it.id })
        assertEquals("09:30", document.templates.first().startTime)
    }

    @Test
    fun aTemplateSavedUnderItsOwnIdReplacesItEvenWhenRenamed() {
        val document = CalendarDocument()
            .withTemplate(SavedTemplate("t1", "Sunday"))
            .withTemplate(SavedTemplate("t1", "Sunday renamed"))

        assertEquals(listOf("Sunday renamed"), document.templates.map { it.name })
    }

    @Test
    fun aRowsTimingSaysHowItStartsAndWhetherItLoops() {
        assertTrue(RowTiming.DEFAULT.isDefault())
        assertFalse(RowTiming.DEFAULT.startsWithoutCue())
        assertFalse(RowTiming.DEFAULT.loops())

        assertTrue(RowTiming(startAt = "10:30").startsOnItsOwn())
        assertTrue(RowTiming(followsPrevious = true).startsWithoutCue())
        assertTrue(RowTiming(repeats = 0).loops())
        assertFalse(RowTiming(repeats = 3).isDefault())
    }
}
