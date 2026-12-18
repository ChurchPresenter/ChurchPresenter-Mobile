package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.SettingsStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "New" badges last one session, and the canvas is offered on a tablet either way up. */
class NewBadgesTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())

    @Test
    fun aFirstSessionShowsEveryNewBadge() {
        assertEquals(NewFeatures, NewBadges(settings(), seenAtLaunch = emptySet()).showing)
    }

    @Test
    fun aBadgeSeenStaysUpForTheRestOfTheSession() {
        val settings = settings()
        val session = NewBadges(settings, seenAtLaunch = settings.seenNewBadges)
        session.shown(setOf(MoreDestination.CANVAS))
        assertTrue(MoreDestination.CANVAS in session.showing, "not taken down the moment it is drawn")
    }

    @Test
    fun theNextSessionLeavesOffWhatTheLastOneShowed() {
        val settings = settings()
        NewBadges(settings, seenAtLaunch = settings.seenNewBadges).shown(setOf(MoreDestination.CANVAS))

        val next = NewBadges(settings, seenAtLaunch = settings.seenNewBadges)

        assertEquals(setOf(MoreDestination.CALENDAR), next.showing, "only the one never seen is left")
    }

    @Test
    fun seenBadgesSurviveBeingWrittenAndReadBack() {
        val settings = settings()
        settings.seenNewBadges = setOf("CANVAS", "CALENDAR")
        assertEquals(setOf("CANVAS", "CALENDAR"), settings.seenNewBadges)
        assertEquals(emptySet(), settings().seenNewBadges, "a fresh install has seen none")
    }

    @Test
    fun aTabletIsATabletEitherWayUp() {
        assertTrue(isTabletWindow(820.dp, 1180.dp), "iPad upright")
        assertTrue(isTabletWindow(1180.dp, 820.dp), "iPad on its side")
        assertFalse(isTabletWindow(932.dp, 430.dp), "a phone on its side is still a phone")
        assertFalse(isTabletWindow(320.dp, 1180.dp), "an iPad in narrow Split View")
    }

    @Test
    fun showingABadgeAlreadyRecordedWritesNothing() {
        val storage = InMemorySettingsStorage()
        var writes = 0
        val settings = AppSettings(
            object : SettingsStorage by storage {
                override fun putString(key: String, value: String) {
                    writes++
                    storage.putString(key, value)
                }
            },
        )
        settings.seenNewBadges = setOf("CANVAS", "CALENDAR")
        val session = NewBadges(settings, seenAtLaunch = settings.seenNewBadges)
        assertEquals(emptySet(), session.showing, "every badge was seen in an earlier session")
        writes = 0

        session.shown(setOf(MoreDestination.CANVAS))

        assertEquals(0, writes, "recording a badge already seen writes nothing")
    }

    @Test
    fun whatWasSeenAtLaunchIsReadOnceForTheWholeProcess() {
        val first = settings().apply { seenNewBadges = setOf("CANVAS") }
        val launch = NewBadgeSession.seenAtLaunch(first)

        // A second screen — an Android rotation — built after this session has
        // recorded more must still see what the session started with.
        val later = settings().apply { seenNewBadges = setOf("CANVAS", "CALENDAR", "QA") }

        assertEquals(launch, NewBadgeSession.seenAtLaunch(later))
        assertEquals(NewBadges(later).showing, newBadgesToShow(NewFeatures, launch))
    }

    @Test
    fun onlyTheFeaturesNotSeenBeforeAreShown() {
        val features = setOf(MoreDestination.CALENDAR, MoreDestination.CANVAS, MoreDestination.QA)
        assertEquals(
            setOf(MoreDestination.CALENDAR, MoreDestination.QA),
            newBadgesToShow(features, seenBefore = setOf("CANVAS", "WEB")),
        )
    }
}
