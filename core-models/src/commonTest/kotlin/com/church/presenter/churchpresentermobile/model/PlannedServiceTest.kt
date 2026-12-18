package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * Tests [PlannedService]'s row edits: the run of show's up and down buttons move a row, and
 * a move that points outside the list, or nowhere, must leave the service as it was rather
 * than throw or shuffle a neighbour.
 */
class PlannedServiceTest {

    private val service = PlannedService(
        id = "svc",
        date = "2026-12-20",
        name = "Sunday",
        startTime = "10:00",
        rows = listOf(
            PlanRow.Section("s", "Worship"),
            PlanRow.Song("a", "Opening"),
            PlanRow.Song("b", "Second"),
            PlanRow.Ref("c", "Blank outputs", kind = RowKind.CUE),
        ),
        plannedSeconds = mapOf("a" to 240, "b" to 180),
        timing = mapOf("b" to RowTiming(repeats = 2)),
    )

    private fun PlannedService.ids() = rows.map { it.id }

    @Test
    fun movingARowDownPutsItAfterItsNeighbour() {
        assertEquals(listOf("s", "b", "a", "c"), service.withRowMoved(1, 2).ids())
    }

    @Test
    fun movingARowUpPutsItBeforeItsNeighbour() {
        assertEquals(listOf("c", "s", "a", "b"), service.withRowMoved(3, 0).ids())
    }

    @Test
    fun aMoveKeepsEachRowsPlannedTimeAndTiming() {
        val moved = service.withRowMoved(2, 1)

        assertEquals(service.plannedSeconds, moved.plannedSeconds)
        assertEquals(service.timing, moved.timing)
    }

    @Test
    fun aMoveOutsideTheListChangesNothing() {
        assertSame(service, service.withRowMoved(-1, 0))
        assertSame(service, service.withRowMoved(4, 0))
        assertSame(service, service.withRowMoved(0, -1))
        assertSame(service, service.withRowMoved(0, 4))
    }

    @Test
    fun aMoveOntoItselfChangesNothing() {
        assertSame(service, service.withRowMoved(2, 2))
    }

    @Test
    fun removingARowDropsItsPlannedTimeAndTimingToo() {
        val removed = service.withoutRow("b")

        assertEquals(listOf("s", "a", "c"), removed.ids())
        assertEquals(mapOf("a" to 240), removed.plannedSeconds)
        assertEquals(emptyMap(), removed.timing)
    }

    @Test
    fun sectionHeadingsAreNotCountedAsItems() {
        assertEquals(3, service.itemCount)
    }

    // ── Adding and editing a row ─────────────────────────────────────────

    @Test
    fun `a row with no timing of its own is cued by hand`() {
        assertEquals(RowTiming.DEFAULT, service.timingFor("a"))
        assertEquals(RowTiming(repeats = 2), service.timingFor("b"))
    }

    @Test
    fun `a row with no planned length has none`() {
        assertEquals(240, service.plannedSecondsFor("a"))
        assertNull(service.plannedSecondsFor("s"))
    }

    @Test
    fun `a new row goes at the end by default`() {
        val added = service.withRow(PlanRow.Ministry("m", "Prayer"), seconds = 60, rowTiming = RowTiming.DEFAULT)

        assertEquals(listOf("s", "a", "b", "c", "m"), added.ids())
        assertEquals(60, added.plannedSecondsFor("m"))
        assertFalse("m" in added.timing)
    }

    @Test
    fun `a new row goes where it is asked to`() {
        val added = service.withRow(
            PlanRow.Bible("p", "Psalm 100"),
            seconds = null,
            rowTiming = RowTiming.DEFAULT,
            at = 1,
        )

        assertEquals(listOf("s", "p", "a", "b", "c"), added.ids())
        assertNull(added.plannedSecondsFor("p"))
    }

    @Test
    fun `a position outside the list is clamped to its ends`() {
        val row = PlanRow.Ministry("m", "Prayer")

        assertEquals("m", service.withRow(row, null, RowTiming.DEFAULT, at = -5).rows.first().id)
        assertEquals("m", service.withRow(row, null, RowTiming.DEFAULT, at = 99).rows.last().id)
    }

    @Test
    fun `saving a known row replaces it in place and keeps its position`() {
        val edited = service.withRow(
            PlanRow.Song("a", "Opening (key of G)"),
            seconds = 200,
            rowTiming = RowTiming(followsPrevious = true),
            at = 0,
        )

        assertEquals(listOf("s", "a", "b", "c"), edited.ids())
        assertEquals("Opening (key of G)", edited.rows[1].title)
        assertEquals(200, edited.plannedSecondsFor("a"))
        assertEquals(RowTiming(followsPrevious = true), edited.timingFor("a"))
    }

    @Test
    fun `clearing a rows length and timing drops them from the maps`() {
        val cleared = service.withRow(PlanRow.Song("b", "Second"), seconds = null, rowTiming = RowTiming.DEFAULT)

        assertEquals(mapOf("a" to 240), cleared.plannedSeconds)
        assertEquals(emptyMap(), cleared.timing)
        assertEquals(RowTiming.DEFAULT, cleared.timingFor("b"))
    }
}
