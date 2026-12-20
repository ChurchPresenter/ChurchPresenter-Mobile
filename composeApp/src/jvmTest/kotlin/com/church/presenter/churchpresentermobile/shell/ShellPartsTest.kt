package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.clickable
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.SetupState
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesPage
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.util.RemoteConfig
import com.church.presenter.churchpresentermobile.util.RemoteConfigDefaults
import com.church.presenter.churchpresentermobile.util.RemoteConfigKeys
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The shell's parts on their own, with each tab's screen replaced by its name. */
@OptIn(ExperimentalTestApi::class)
class ShellPartsTest {

    private val settings = AppSettings(InMemorySettingsStorage())
    private val app = AppDependencies(settings, MutableStateFlow(AppMode.REMOTE))
    private val navigation = AppNavigation(mutableStateOf(AppTab.SONGS))
    private val shell = ShellState(settings)

    @AfterTest
    fun close() = app.desktop.closeClient()

    private val screens = DesktopScreens(
        songs = { Text("songs screen") },
        bible = { Text("bible screen") },
        media = { Text("media screen") },
        presentations = { Text("presentations screen") },
        pictures = { Text("pictures screen") },
        scheduleDrawer = { _, onItemClick ->
            Text("schedule", Modifier.testTag(SCHEDULE).clickable { onItemClick(webPage) })
        },
    )

    private fun scope(mode: AppMode = AppMode.REMOTE, window: WindowShape = phone) =
        ShellScope(app, navigation, shell, screens, window, mode)

    private fun ComposeUiTest.showHeader(opened: MutableList<String> = mutableListOf()) = showScreen {
        AppHeader(scope(), PaneActions(onMenu = { opened += "menu" }, onSettings = { opened += "settings" }))
    }

    // ── The header ───────────────────────────────────────────────────────

    @Test
    fun anOpenBookThenAChapterTakeTheHeaderAndBackGoesToTheBible() = runComposeUiTest {
        var back = 0
        navigation.goTo(AppTab.BIBLE)
        navigation.bibleBook = BibleBook(name = "John")
        navigation.bibleBack = { back++ }
        showHeader()
        assertTrue(isShowing("John"))
        assertFalse(isShowing("John ·"), "no chapter is open yet")

        navigation.bibleChapter = 3
        awaitThat { isShowing("3") }
        click(UiTags.HEADER_BACK)

        assertEquals(1, back)
    }

    @Test
    fun anOpenSongNamesItsBookAndAnotherTabDoesNot() = runComposeUiTest {
        navigation.song = OpenSong("12 - Amazing Grace", "Hymns")
        showHeader()
        assertTrue(isShowing("12 - Amazing Grace") && isShowing("Hymns"))

        navigation.goTo(AppTab.MEDIA)

        awaitThat { !isShowing("Amazing Grace") }
        assertTrue(exists(UiTags.HEADER_MENU))
    }

    @Test
    fun onlyQuestionsKeepsTheGearInsideMore() = runComposeUiTest {
        navigation.openTool(MoreDestination.DICTIONARY)
        showHeader()
        assertFalse(exists(UiTags.HEADER_SETTINGS))

        navigation.openTool(MoreDestination.QA)
        awaitThat { exists(UiTags.HEADER_SETTINGS) }
        click(UiTags.HEADER_BACK)

        assertNull(navigation.moreDestination)
    }

    @Test
    fun everyTabHasAHeaderWithTheMenuExceptTheCalendar() = runComposeUiTest {
        showHeader()
        AppTab.entries.forEach { tab ->
            navigation.goTo(tab)
            waitForIdle()
            assertEquals(tab != AppTab.CALENDAR, exists(UiTags.HEADER_MENU), "$tab")
        }
    }

    // ── The tabs ─────────────────────────────────────────────────────────

    @Test
    fun theDesktopsTabsShowItsScreens() = runComposeUiTest {
        val tab = mutableStateOf(AppTab.SONGS)
        showScreen { TabScreen(tab.value, scope(), PaneActions(null, null)) }

        mapOf(
            AppTab.SONGS to "songs screen",
            AppTab.BIBLE to "bible screen",
            AppTab.MEDIA to "media screen",
            AppTab.PRESENTATION to "presentations screen",
        ).forEach { (shown, words) ->
            tab.value = shown
            awaitThat { isShowing(words) }
        }
    }

    @Test
    fun picturesBehindMoreAreTheDesktops() = runComposeUiTest {
        navigation.openTool(MoreDestination.PICTURES)
        showScreen { TabScreen(AppTab.MORE, scope(), PaneActions(null, null)) }

        assertTrue(isShowing("pictures screen"))
    }

    @Test
    fun aToolTakesWhatTheScheduleHandedItOnce() = runComposeUiTest {
        val pending = navigation.pending
        pending.webUrl = "https://example.org/notices"
        pending.announcement = ScheduleItem(type = "announcement", text = "Tea in the hall")
        pending.dictionaryQuery = "grace"
        val tool = mutableStateOf(MoreDestination.WEB)
        showScreen {
            navigation.openTool(tool.value)
            TabScreen(AppTab.MORE, scope(), PaneActions(null, null))
        }

        awaitThat { pending.webUrl == null }
        assertTrue(isShowing("example.org/notices"))
        tool.value = MoreDestination.ANNOUNCEMENTS
        awaitThat { pending.announcement == null }
        tool.value = MoreDestination.DICTIONARY
        awaitThat { pending.dictionaryQuery == null }
        assertTrue(isShowing("grace"))
    }

    @Test
    fun aPresentationFromTheScheduleIsTakenOnce() = runComposeUiTest {
        val status = DesktopStatus(StatusUiState.Loading, recheck = {}, refreshQuietly = {})
        navigation.pending.presentationId = "easter"
        showScreen {
            desktopScreens(DesktopScreenScope(app, navigation, shell, status, isDemoMode = true, twoPane = false))
                .presentations()
        }

        awaitThat { navigation.pending.presentationId == null }
    }

    @Test
    fun aBibleCanBeFetchedFromTheBibleTab() = runComposeUiTest {
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val local = AppDependencies(settings, mode)
        val status = DesktopStatus(StatusUiState.Loading, recheck = {}, refreshQuietly = {})
        showScreen {
            desktopScreens(DesktopScreenScope(local, navigation, shell, status, isDemoMode = false, twoPane = false))
                .bible(PaneActions(null, null))
        }
        awaitThat { exists(BIBLES_GET) }

        click(BIBLES_GET)

        assertEquals(BiblesPage.GET, navigation.biblesPage)
        local.desktop.closeClient()
    }

    @Test
    fun theCanvasNeedsATabletSoAPhoneDrawsNothingForIt() = runComposeUiTest {
        navigation.openTool(MoreDestination.CANVAS)
        showScreen { TabScreen(AppTab.MORE, scope(), PaneActions(null, null)) }

        assertFalse(exists(UiTags.moreRow(MoreDestination.CANVAS)) || exists(CANVAS_BACK))
    }

    @Test
    fun aRowInTheDesktopsScheduleClosesTheDrawerAndOpensItsTool() = runComposeUiTest {
        val drawer = DrawerState(DrawerValue.Open)
        showScreen { WithScheduleDrawer(scope(), drawer) { Text("the app") } }

        click(SCHEDULE)

        awaitThat { navigation.moreDestination == MoreDestination.WEB }
        assertEquals(webPage.url, navigation.pending.webUrl)
        assertEquals(DrawerValue.Closed, drawer.currentValue)
    }

    // ── What covers them ─────────────────────────────────────────────────

    @Test
    fun theBiblesManagerOpensOverTheTabsAndCloses() = runComposeUiTest {
        navigation.biblesPage = BiblesPage.INSTALLED
        showScreen { AppOverlays(scope(), SetupState(settings, offersModes = true, showSplash = false)) }
        awaitThat { exists(BIBLES_BACK) }

        click(BIBLES_BACK)

        awaitThat { navigation.biblesPage == null }
    }

    @Test
    fun theContactFormClosesBackToTheApp() = runComposeUiTest {
        navigation.showsContact = true
        showScreen { AppOverlays(scope(), SetupState(settings, offersModes = true, showSplash = false)) }
        awaitThat { exists(UiTags.CONTACT_OVERLAY) }

        click(UiTags.HEADER_BACK)

        awaitThat { !exists(UiTags.CONTACT_OVERLAY) }
        assertFalse(navigation.showsContact)
    }

    @Test
    fun aMediaRowFromTheScheduleIsTakenOnce() = runComposeUiTest {
        val status = DesktopStatus(StatusUiState.Loading, recheck = {}, refreshQuietly = {})
        navigation.goTo(AppTab.MEDIA)
        navigation.pending.mediaUrl = "https://example.org/clip.mp4"
        showScreen {
            desktopScreens(DesktopScreenScope(app, navigation, shell, status, isDemoMode = true, twoPane = false))
                .media(PaneActions(null, null))
        }

        awaitThat { isShowing("example.org/clip.mp4") }
        assertNull(navigation.pending.mediaUrl)
    }

    // ── A scanned link ───────────────────────────────────────────────────

    @Test
    fun aScannedLinkReloadsEveryScreenAndOpensSettingsUnlessConnectingAlready() {
        listOf(true, false).forEach { isConnecting ->
            runComposeUiTest {
                val links = MutableStateFlow(0)
                val shown = AppNavigation(mutableStateOf(AppTab.SONGS))
                val state = ShellState(settings)
                val toast = ToastHostState()
                showScreen { DeepLinkEffect(settings, state, shown, toast, isConnecting, links) }
                waitForIdle()
                val before = state.settingsSaveToken
                assertFalse(shown.showsSettings, "nothing was scanned")

                links.value = 1

                awaitThat { state.settingsSaveToken > before }
                awaitThat { toast.current != null }
                assertEquals(!isConnecting, shown.showsSettings)
            }
        }
    }

    private companion object {
        const val SCHEDULE = "schedule"

        /** `:canvas` keeps its tags to itself; this is its way back to the app. */
        const val CANVAS_BACK = "canvas:back"
        val webPage = ScheduleItem(type = "website", url = "https://example.org/notices")

        /** `:bible-library` keeps its tags to itself; this is its way back to the app. */
        const val BIBLES_BACK = "bibles_catalog_back"

        /** And the button it puts on a Bible tab with no Bibles. */
        const val BIBLES_GET = "bibles_empty_get"
        val phone = WindowShape(useRail = false, twoPane = false, tablet = false)
    }

    @Test
    fun onlyAReleaseBuildObeysTheRemoteDemoSwitch() = runComposeUiTest {
        var isDebug by mutableStateOf(false)
        RemoteConfig.init(mapOf(RemoteConfigKeys.IS_DEMO_MODE to true))
        try {
            showScreen { Text(if (key(isDebug) { rememberDemoMode(isDebug) }) "demo" else "live data") }
            assertTrue(isShowing("demo"))

            isDebug = true
            awaitThat { isShowing("live data") }
        } finally {
            RemoteConfig.init(mapOf(RemoteConfigKeys.IS_DEMO_MODE to RemoteConfigDefaults.IS_DEMO_MODE))
        }
    }
}
