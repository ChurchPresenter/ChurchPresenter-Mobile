package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.church.presenter.churchpresentermobile.App
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.library.LibraryTags
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneTags
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What passes between the screens in the modes without a desktop: a song written in the Library is
 * opened in Songs, put on the running order and on the screen, and Settings is left for the places it
 * leads to. Each screen has its own tests; only `App()` joins them, so only here can the joins break.
 */
@OptIn(ExperimentalTestApi::class)
class LocalModesFlowTest {

    private val settings = AppSettings(InMemorySettingsStorage()).apply {
        isModeChosen = true
        isConnectSetupDone = true
        host = "127.0.0.1"
        port = 1
    }

    @AfterTest
    fun leaveNoModeBehind() {
        AppModeHolder.resetForTest()
        TabNavigationHandler.consume()
    }

    private fun onPhone(test: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 393, height = 852) { test() }

    private fun onTablet(test: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 1366, height = 900) { test() }

    private fun ComposeUiTest.showApp(mode: AppMode = AppMode.STANDALONE) {
        setContent {
            CompositionLocalProvider(LocalSplashShown provides false) {
                App(appSettings = settings, onLaunchPing = {})
            }
        }
        AppModeHolder.setForTest(mode)
        awaitTag(if (mode == AppMode.CALENDAR) UiTags.HEADER_SETTINGS else UiTags.tab(AppTab.MORE))
    }

    private fun ComposeUiTest.awaitTag(tag: String) = awaitThat { exists(tag) }

    private fun ComposeUiTest.awaitGone(tag: String) = awaitThat { !exists(tag) }

    /** Writes a one-verse song in the Library, as the operator would. */
    private fun ComposeUiTest.writeSong(title: String, words: String) {
        click(UiTags.tab(AppTab.LIBRARY))
        awaitTag(LibraryTags.ADD)
        click(LibraryTags.ADD)
        click(LibraryTags.ADD_SONG)
        awaitTag(LibraryTags.FIELD_TITLE)
        type(LibraryTags.FIELD_TITLE, title)
        onNode(hasScrollAction() and hasTestTag(LibraryTags.EDITOR_LIST))
            .performScrollToNode(hasTestTag(LibraryTags.verse(0)))
        type(LibraryTags.verse(0), words)
        click(LibraryTags.SAVE)
        awaitTag(LibraryTags.SONGS_HEADING)
    }

    /** Opens the Songs tab and the song called [title] on it. */
    private fun ComposeUiTest.openSong(title: String) {
        click(UiTags.tab(AppTab.SONGS))
        awaitTag(UiTags.SONGS_SEARCH)
        awaitGone(LibraryTags.ADD)
        awaitThat { isShowing(title) }
        onNode(hasText(title, substring = true) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        awaitTag(UiTags.verseCard(0))
    }

    /** Writes a song and leaves it on the running order, with the song list showing. */
    private fun ComposeUiTest.plan(title: String) {
        writeSong(title, "Words of $title")
        openSong(title)
        click(UiTags.FAB_ADD_TO_SCHEDULE)
        click(UiTags.HEADER_BACK)
        awaitGone(UiTags.verseCard(0))
    }

    private fun ComposeUiTest.openSettingsPage(section: SettingsSection) {
        click(UiTags.HEADER_SETTINGS)
        awaitTag(UiTags.settingsSection(section.name))
        click(UiTags.settingsSection(section.name))
        awaitTag(UiTags.SETTINGS_SAVE)
    }

    @Test
    fun aSongOpensFromItsTabAndBackReturnsToTheList() = onPhone {
        showApp()
        writeSong("In Christ Alone", "My hope is found")

        openSong("In Christ Alone")
        assertFalse(exists(UiTags.SONGS_SEARCH))
        click(UiTags.HEADER_BACK)

        awaitTag(UiTags.SONGS_SEARCH)
        assertFalse(exists(UiTags.HEADER_BACK), "the list has nothing to go back to")
    }

    @Test
    fun plannedSongsAreReorderedRemovedAndClearedInTheDrawer() = onPhone {
        showApp()
        plan("Amazing Grace")
        plan("Be Thou My Vision")
        click(UiTags.HEADER_MENU)
        awaitTag(UiTags.orderRow(1))

        click(UiTags.orderMoveDown(0))
        click(UiTags.orderRemove(0))
        awaitGone(UiTags.orderRow(1))
        assertTrue(isShowing("Amazing Grace"), "the one moved down is the one left")

        click(UiTags.DRAWER_CLEAR)
        awaitTag(UiTags.DRAWER_EMPTY)
    }

    @Test
    fun aPlannedSongOpensFromTheDrawerWhateverTabIsShowing() = onPhone {
        showApp()
        plan("Amazing Grace")
        click(UiTags.tab(AppTab.MORE))
        awaitTag(UiTags.moreRow(MoreDestination.REPORT))
        click(UiTags.HEADER_MENU)
        awaitTag(UiTags.orderRow(0))

        click(UiTags.orderRow(0))

        awaitTag(UiTags.verseCard(0))
        assertTrue(isShowing("Words of Amazing Grace"))
    }

    @Test
    fun theLiveBarFoldsIntoTheHeaderAndBackAndIsRemembered() = onPhone {
        showApp()
        writeSong("Amazing Grace", "How sweet the sound")
        openSong("Amazing Grace")
        click(UiTags.verseCard(0))
        click(UiTags.FAB_CAST)
        awaitTag(StandaloneTags.LIVE_BAR)

        click(StandaloneTags.LIVE_BAR_COLLAPSE)
        awaitTag(StandaloneTags.LIVE_CHIP)
        assertFalse(exists(StandaloneTags.LIVE_BAR))
        assertTrue(settings.liveBarCollapsed)

        click(StandaloneTags.LIVE_CHIP)
        awaitTag(StandaloneTags.LIVE_BAR)
        assertFalse(settings.liveBarCollapsed)
    }

    @Test
    fun theLiveBarsScreensDotOpensSettingsOnTheDisplayPage() = onTablet {
        showApp()
        writeSong("Amazing Grace", "How sweet the sound")
        openSong("Amazing Grace")
        click(UiTags.verseCard(0))
        click(UiTags.FAB_CAST)
        awaitTag(StandaloneTags.LIVE_BAR_STATUS)

        click(StandaloneTags.LIVE_BAR_STATUS)

        awaitTag(UiTags.SETTINGS_DISPLAY_SECTION)
    }

    @Test
    fun aThemeIsAppliedWhenPickedAndSavingClosesSettings() = onPhone {
        showApp()
        openSettingsPage(SettingsSection.APPEARANCE)

        click(UiTags.settingsTheme(ThemeMode.entries.indexOf(ThemeMode.DARK)))
        awaitThat { settings.themeMode == ThemeMode.DARK }
        click(UiTags.SETTINGS_SAVE)

        awaitGone(UiTags.SETTINGS_SAVE)
        assertTrue(exists(UiTags.tab(AppTab.MORE)))
        assertEquals(ThemeMode.DARK, settings.themeMode)
    }

    @Test
    fun contactUsInSettingsOpensTheFormAndComesBackToSettings() = onPhone {
        showApp()
        openSettingsPage(SettingsSection.ABOUT)

        click(UiTags.SETTINGS_CONTACT)

        awaitTag(UiTags.CONTACT_MESSAGE)
        click(UiTags.HEADER_BACK)
        awaitTag(UiTags.SETTINGS_CONTACT_ROW)
    }

    @Test
    fun contactUsInCalendarModeOpensOverTheCalendarAndCloses() = onTablet {
        showApp(AppMode.CALENDAR)
        openSettingsPage(SettingsSection.ABOUT)

        click(UiTags.SETTINGS_CONTACT)
        awaitTag(UiTags.CONTACT_OVERLAY)
        click(UiTags.HEADER_BACK)

        awaitGone(UiTags.CONTACT_OVERLAY)
        awaitTag(UiTags.SETTINGS_CONTACT_ROW)
    }

    // ── The tablet's shell ───────────────────────────────────────────────────

    @Test
    fun theCanvasCoversTheShellAndBackUncoversIt() = onTablet {
        showApp()
        click(UiTags.tab(AppTab.MORE))
        awaitTag(UiTags.moreRow(MoreDestination.CANVAS))

        click(UiTags.moreRow(MoreDestination.CANVAS))
        awaitTag(CANVAS_BACK)
        click(CANVAS_BACK)

        awaitGone(CANVAS_BACK)
        awaitTag(UiTags.moreRow(MoreDestination.CANVAS))
    }

    @Test
    fun theCalendarTakesTheWholeWindowAndBackReturnsToTheTools() = onTablet {
        showApp()
        click(UiTags.tab(AppTab.MORE))
        awaitTag(UiTags.moreRow(MoreDestination.CALENDAR))
        click(UiTags.moreRow(MoreDestination.CALENDAR))
        awaitGone(UiTags.moreRow(MoreDestination.CALENDAR))

        onNode(hasContentDescription("Back")).performSemanticsAction(SemanticsActions.OnClick)

        awaitTag(UiTags.moreRow(MoreDestination.CALENDAR))
    }

    @Test
    fun theCalendarsOwnGearOpensSettings() = onTablet {
        showApp()
        click(UiTags.tab(AppTab.MORE))
        awaitTag(UiTags.moreRow(MoreDestination.CALENDAR))
        click(UiTags.moreRow(MoreDestination.CALENDAR))
        awaitGone(UiTags.moreRow(MoreDestination.CALENDAR))

        click(UiTags.HEADER_SETTINGS)

        awaitTag(UiTags.SETTINGS_SAVE)
    }

    @Test
    fun theReportOpensFromMoreAndBackReturnsToTheTools() = onPhone {
        showApp()
        click(UiTags.tab(AppTab.MORE))
        awaitTag(UiTags.moreRow(MoreDestination.REPORT))

        click(UiTags.moreRow(MoreDestination.REPORT))
        awaitTag(REPORT_EMPTY)
        click(UiTags.HEADER_BACK)

        awaitGone(REPORT_EMPTY)
        awaitTag(UiTags.moreRow(MoreDestination.REPORT))
    }

    @Test
    fun theRailsMenuOpensTheRunningOrder() = onTablet {
        showApp()

        click(UiTags.HEADER_MENU)
        awaitTag(UiTags.DRAWER_EMPTY)
        click(UiTags.DRAWER_CLOSE)
        waitForIdle()

        assertTrue(exists(UiTags.NAV_RAIL_BRAND))
    }

    @Test
    fun anExistingSongIsEditedInPlace() = onPhone {
        showApp()
        writeSong("Amazing Grase", "How sweet the sound")

        onNode(songEditButton).performSemanticsAction(SemanticsActions.OnClick)
        awaitTag(LibraryTags.FIELD_TITLE)
        type(LibraryTags.FIELD_TITLE, "Amazing Grace")
        click(LibraryTags.SAVE)

        awaitTag(LibraryTags.SONGS_HEADING)
        awaitThat { isShowing("Amazing Grace") }
        assertFalse(isShowing("Amazing Grase"), "the song was corrected, not added again")
    }

    @Test
    fun aNoticeIsWrittenOnAPhoneAndReturnsToTheList() = onPhone {
        showApp()
        click(UiTags.tab(AppTab.LIBRARY))
        awaitTag(LibraryTags.ADD)
        click(LibraryTags.ADD)
        click(LibraryTags.ADD_NOTICE)
        awaitTag(LibraryTags.FIELD_BODY)
        assertFalse(exists(LibraryTags.ADD), "the editor takes the whole screen")

        type(LibraryTags.FIELD_BODY, "Working bee on Saturday")
        click(LibraryTags.SAVE)

        awaitTag(LibraryTags.NOTICES_HEADING)
        assertTrue(isShowing("Working bee on Saturday"))
    }

    /** The edit button of the one song in the Library, whose id only the app knows. */
    private val songEditButton = SemanticsMatcher("is a library row's edit button") { node ->
        val tag = node.config.getOrNull(SemanticsProperties.TestTag).orEmpty()
        tag.startsWith("library:row:") && tag.endsWith(":edit")
    }

    private companion object {
        /** `:canvas` keeps its tags to itself; this is its way back to the app. */
        const val CANVAS_BACK = "canvas:back"

        /** `:statistics` likewise: the report on a device that has projected nothing. */
        const val REPORT_EMPTY = "report:empty"
    }

    @Test
    fun aNoticeDeletedAfterItWasScheduledSaysSoOnTheRunningOrder() = onPhone {
        showApp()
        click(UiTags.tab(AppTab.ANNOUNCEMENTS))
        awaitTag(StandaloneTags.QUICK_TEXT)
        type(StandaloneTags.QUICK_TEXT, "Coffee in the hall")
        click(StandaloneTags.QUICK_TEXT_SAVE)
        pressNotice(":schedule")

        click(UiTags.HEADER_MENU)
        awaitTag(UiTags.orderRow(0))
        assertFalse(isShowing("No longer on this phone"))
        click(UiTags.orderRow(0))
        awaitTag(StandaloneTags.QUICK_TEXT)

        pressNotice(":delete")
        awaitTag(StandaloneTags.NOTICE_DELETE_CONFIRM)
        click(StandaloneTags.NOTICE_DELETE_CONFIRM)
        awaitThat { isShowing("No longer on this phone") }
    }

    /** Presses the button ending in [action] on the only notice there is; its id was made up as it was saved. */
    private fun ComposeUiTest.pressNotice(action: String) {
        val button = SemanticsMatcher("a notice's $action") {
            val tag = it.config.getOrNull(SemanticsProperties.TestTag).orEmpty()
            tag.startsWith(StandaloneTags.notice("")) && tag.endsWith(action)
        }
        awaitThat { onAllNodes(button, useUnmergedTree = true).fetchSemanticsNodes().size == 1 }
        onNode(button, useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }
}
