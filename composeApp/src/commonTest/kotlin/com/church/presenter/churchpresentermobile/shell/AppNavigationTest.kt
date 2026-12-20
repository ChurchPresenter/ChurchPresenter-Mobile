package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.mutableStateOf
import com.church.presenter.churchpresentermobile.AppOverlay
import com.church.presenter.churchpresentermobile.LibraryEditor
import com.church.presenter.churchpresentermobile.ScheduleDestination
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppNavigationTest {

    private fun on(tab: AppTab) = AppNavigation(mutableStateOf(tab))

    private fun AppNavigation.overlay(canvas: Boolean = false, drawer: Boolean = false) =
        location(gate = null, canvasOpen = canvas, drawerOpen = drawer).overlay

    @Test
    fun tappingMoreAgainBacksOutOfItsTool() {
        val navigation = on(AppTab.SONGS)
        navigation.openTool(MoreDestination.QA)
        assertTrue(navigation.inMoreDetail)

        navigation.tapTab(AppTab.MORE)

        assertNull(navigation.moreDestination)
        assertEquals(AppTab.MORE, navigation.selectedTab)
    }

    @Test
    fun leavingMoreForAnotherTabKeepsItsToolOpen() {
        val navigation = on(AppTab.MORE)
        navigation.moreDestination = MoreDestination.QA

        navigation.tapTab(AppTab.BIBLE)
        assertFalse(navigation.inMoreDetail)
        navigation.tapTab(AppTab.MORE)

        assertEquals(MoreDestination.QA, navigation.moreDestination)
    }

    @Test
    fun aDetailCountsOnlyWhileItsOwnTabIsShowing() {
        val navigation = on(AppTab.SONGS)
        navigation.song = OpenSong("Amazing Grace", "Hymns")
        assertTrue(navigation.inSongDetail && navigation.inDetail)

        navigation.goTo(AppTab.BIBLE)
        assertFalse(navigation.inDetail)
        navigation.bibleBook = BibleBook(name = "John")
        assertTrue(navigation.inBibleDetail && navigation.inDetail)
    }

    @Test
    fun aScheduleTapClearsTheLastDetailAndLeavesWhatToOpen() {
        val navigation = on(AppTab.SONGS)
        navigation.song = OpenSong("Amazing Grace", null)

        navigation.open(
            ScheduleDestination(AppTab.BIBLE, bibleBookName = "John", bibleChapter = 3, bibleVerses = setOf(16)),
        )

        assertEquals(AppTab.BIBLE, navigation.selectedTab)
        assertNull(navigation.song)
        assertEquals("John", navigation.pending.bibleBookName)
        assertEquals(3, navigation.pending.bibleChapter)
        assertEquals(setOf(16), navigation.pending.bibleVerses)

        navigation.pending.bibleTaken()
        assertNull(navigation.pending.bibleBookName)
        assertNull(navigation.pending.bibleChapter)
        assertEquals(emptySet(), navigation.pending.bibleVerses)
    }

    @Test
    fun aScheduleTapWithNowhereToGoKeepsTheTab() {
        val navigation = on(AppTab.MEDIA)

        navigation.open(ScheduleDestination.NONE)

        assertEquals(AppTab.MEDIA, navigation.selectedTab)
        assertNull(navigation.moreDestination)
        assertNull(navigation.pending.mediaUrl)
    }

    @Test
    fun oneScreenTakingItsContentLeavesAnothersWaiting() {
        val pending = on(AppTab.SONGS).pending
        pending.take(ScheduleDestination(AppTab.SONGS, songTitle = "Amazing Grace", songBook = "Hymns"))
        pending.take(tool(MoreDestination.PICTURES).copy(pictureFolderId = "f1", pictureImageIndex = 2))

        pending.songTaken()

        assertNull(pending.songTitle)
        assertNull(pending.songBook)
        assertEquals("f1", pending.pictureFolderId)
        assertEquals(2, pending.pictureImageIndex)
        pending.pictureTaken()
        assertNull(pending.pictureFolderId)
        assertNull(pending.pictureImageIndex)
    }

    @Test
    fun everyKindOfRowReachesTheScreenThatOpensIt() {
        val notice = ScheduleItem(title = "Working bee")
        val navigation = on(AppTab.SONGS)
        listOf(
            ScheduleDestination(AppTab.PRESENTATION, presentationId = "p1"),
            ScheduleDestination(AppTab.MEDIA, mediaUrl = "clip"),
            tool(MoreDestination.ANNOUNCEMENTS).copy(announcement = notice),
            tool(MoreDestination.WEB).copy(webUrl = "page"),
            tool(MoreDestination.DICTIONARY).copy(dictionaryQuery = "agape"),
        ).forEach(navigation::open)

        val pending = navigation.pending
        assertEquals("p1", pending.presentationId)
        assertEquals("clip", pending.mediaUrl)
        assertEquals(notice, pending.announcement)
        assertEquals("page", pending.webUrl)
        assertEquals("agape", pending.dictionaryQuery)
        assertEquals(AppTab.MORE, navigation.selectedTab)
        assertEquals(MoreDestination.DICTIONARY, navigation.moreDestination)
    }

    @Test
    fun switchingModeLeavesATabAndAToolTheNewModeLacks() {
        val navigation = on(AppTab.PRESENTATION)
        navigation.moreDestination = MoreDestination.QA

        navigation.settle(AppMode.STANDALONE, tablet = false)

        assertEquals(AppTab.forMode(AppMode.STANDALONE).first(), navigation.selectedTab)
        assertNull(navigation.moreDestination)
    }

    @Test
    fun settingsForgetTheAskedForPageOnceClosed() {
        val navigation = on(AppTab.SONGS)
        navigation.openSettings(SettingsSection.DISPLAY)
        // A connect link scanned while that page is open.
        navigation.openSettings()
        assertTrue(navigation.showsSettings)
        assertEquals(SettingsSection.DISPLAY, navigation.settingsSection)

        navigation.closeSettings()
        assertFalse(navigation.showsSettings)
        navigation.openSettings()

        assertNull(navigation.settingsSection)
    }

    @Test
    fun theTopmostOverlayIsTheOneReported() {
        val navigation = on(AppTab.SONGS)
        assertNull(navigation.overlay())
        assertEquals(AppOverlay.SCHEDULE_DRAWER, navigation.overlay(drawer = true))
        assertEquals(AppOverlay.CANVAS, navigation.overlay(canvas = true, drawer = true))
        navigation.openSettings()
        assertEquals(AppOverlay.SETTINGS, navigation.overlay(canvas = true))
        navigation.biblesPage = BiblesPage.entries.first()
        assertEquals(AppOverlay.BIBLES, navigation.overlay())
        navigation.showsContact = true
        assertEquals(AppOverlay.CONTACT, navigation.overlay())
    }

    @Test
    fun theOpenEditorIsReportedForANewItemToo() {
        val navigation = on(AppTab.LIBRARY)
        assertNull(navigation.libraryEditor)
        navigation.announcementEditor = EditorTarget(null)
        assertEquals(LibraryEditor.ANNOUNCEMENT, navigation.libraryEditor)
        navigation.songEditor = EditorTarget("song-1")
        assertEquals(LibraryEditor.SONG, navigation.libraryEditor)
    }

    private fun tool(destination: MoreDestination) = ScheduleDestination(AppTab.MORE, destination)

    @Test
    fun theReportIsToldHowDeepTheOperatorIsInTheBible() {
        val navigation = on(AppTab.BIBLE)
        fun location() = navigation.location(gate = null, canvasOpen = false, drawerOpen = false)
        assertFalse(location().bibleHasBook || location().bibleHasChapter)

        navigation.bibleBook = BibleBook(name = "John")
        assertTrue(location().bibleHasBook)
        assertFalse(location().bibleHasChapter)

        navigation.bibleChapter = 3
        assertTrue(location().bibleHasChapter)
    }
}
