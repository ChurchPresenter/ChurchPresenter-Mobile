package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.SetupState
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneTags
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Two whole apps handed to one shell in turn: what is drawn and driven is always the one it holds now. */
@OptIn(ExperimentalTestApi::class)
class ShellHandedOverTest {

    private class Pieces(name: String) {
        val mode = MutableStateFlow(AppMode.STANDALONE)

        // Nothing listens there, so a request fails at once instead of looking for a desktop.
        val settings = AppSettings(InMemorySettingsStorage()).apply {
            host = "127.0.0.1"
            port = 1
        }
        val app = AppDependencies(settings, mode)
        val navigation = AppNavigation(mutableStateOf(AppTab.SONGS))
        val shell = ShellState(settings)
        val screens = DesktopScreens(
            songs = { Text("$name songs") },
            bible = { Text("$name bible") },
            media = { Text("$name media") },
            presentations = { Text("$name presentations") },
            pictures = { Text("$name pictures") },
            scheduleDrawer = { _, _ -> Text("$name schedule") },
        )

        fun scope(mode: AppMode, window: WindowShape) = ShellScope(app, navigation, shell, screens, window, mode)
    }

    private val both = listOf(Pieces("first"), Pieces("second"))
    private var shown by mutableStateOf(0)
    private val now get() = both[shown]

    @AfterTest
    fun close() {
        both.forEach { it.app.desktop.closeClient() }
        TabNavigationHandler.consume()
        AppModeHolder.resetForTest()
    }

    private fun ComposeUiTest.handOver() {
        shown = 1
        waitForIdle()
    }

    private fun ComposeUiTest.showHeader() = showScreen {
        AppHeader(now.scope(AppMode.REMOTE, phone), PaneActions(null, null))
    }

    // ── Where the operator is ────────────────────────────────────────────

    @Test
    fun aShortcutOpensItsTabInTheAppOnShow() = runComposeUiTest {
        val tabs = AppTab.forMode(AppMode.REMOTE)
        showScreen {
            val pager = rememberPagerState { tabs.size }
            TabNavigationEffects(now.navigation, tabs, pager, AppMode.REMOTE, tablet = false)
            HorizontalPager(pager) { page -> Text("page ${tabs[page]}") }
        }
        TabNavigationHandler.navigateTo(AppTab.MEDIA)
        awaitThat { isShowing("page MEDIA") }
        assertNull(TabNavigationHandler.requestedTab.value, "a shortcut is taken once")

        handOver()
        awaitThat { isShowing("page SONGS") }
        TabNavigationHandler.navigateTo(AppTab.BIBLE)
        awaitThat { isShowing("page BIBLE") }

        assertEquals(AppTab.MEDIA, both[0].navigation.selectedTab)
        assertEquals(AppTab.BIBLE, both[1].navigation.selectedTab)
    }

    @Test
    fun aScannedLinkReachesTheAppOnShow() = runComposeUiTest {
        val links = MutableStateFlow(1)
        val toasts = List(2) { ToastHostState() }
        var connecting by mutableStateOf(true)
        showScreen {
            DeepLinkEffect(now.settings, now.shell, now.navigation, toasts[shown], connecting, links)
        }
        awaitThat { both[0].shell.settingsSaveToken == 1 }
        assertFalse(both[0].navigation.showsSettings)

        connecting = false
        handOver()
        links.value = 2

        awaitThat { both[1].navigation.showsSettings }
        assertEquals(1, both[1].shell.settingsSaveToken)
        assertEquals(1, both[0].shell.settingsSaveToken)
        awaitThat { toasts[1].current != null }
    }

    @Test
    fun theDrawerOpensWhatItsOwnAppHolds() = runComposeUiTest {
        val drawers = List(2) { DrawerState(DrawerValue.Closed) }
        both.forEachIndexed { index, pieces ->
            pieces.app.presentation.engine.setDeck(SlideDeckBuilder.fromAnnouncements(listOf("Deck $index"), "Notices"))
        }
        var mode by mutableStateOf(AppMode.REMOTE)
        showScreen {
            val scope = now.scope(mode, phone)
            val drawer = drawers[shown]
            ReportScreenViews(now.navigation.location(null, scope.canvasOpen, drawer.isOpen), drawer)
            WithScheduleDrawer(scope, drawer) { Text("the app") }
        }
        assertTrue(isShowing("first schedule"))

        handOver()
        assertTrue(isShowing("second schedule"))
        assertFalse(isShowing("first schedule"))

        mode = AppMode.STANDALONE
        awaitThat { exists(UiTags.DRAWER_EMPTY) }
        assertFalse(isShowing("second schedule"))
    }

    // ── What it presents on ──────────────────────────────────────────────

    @Test
    fun eachAppsOutputsAreAttachedWhenItIsTheOneRunning() = runComposeUiTest {
        val screens = both.mapIndexed { index, pieces ->
            FakeOutputSink(id = "hall $index").also(pieces.app.presentation.outputs::register)
        }
        var mode by mutableStateOf(AppMode.REMOTE)
        showScreen { PresentationLifecycle(now.app.presentation, now.app.stores.playLog, mode) }
        waitForIdle()

        handOver()
        mode = AppMode.STANDALONE

        awaitThat { screens[1].attachCount == 1 }
        assertEquals(0, screens[0].attachCount)
    }

    @Test
    fun theLiveBarPresentsFromTheAppOnShow() = runComposeUiTest {
        both.forEach {
            it.app.presentation.engine.setDeck(SlideDeckBuilder.fromAnnouncements(listOf("One", "Two"), "Notices"))
        }
        showScreen { LiveControlsBar(now.scope(AppMode.STANDALONE, phone)) }
        awaitThat { exists(StandaloneTags.LIVE_BAR) }

        handOver()
        click(StandaloneTags.LIVE_BAR_STATUS)
        assertTrue(both[1].navigation.showsSettings)
        click(StandaloneTags.LIVE_BAR_COLLAPSE)

        awaitThat { !exists(StandaloneTags.LIVE_BAR) }
        assertTrue(both[1].shell.liveBarCollapsed)
        assertFalse(both[0].shell.liveBarCollapsed || both[0].navigation.showsSettings)
    }

    // ── The screens ──────────────────────────────────────────────────────

    @Test
    fun everyDesktopScreenLeavesDemoContentForTheAppItIsGiven() = runComposeUiTest {
        val status = DesktopStatus(StatusUiState.Loading, recheck = {}, refreshQuietly = {})
        var demo by mutableStateOf(true)
        var tab by mutableStateOf(AppTab.SONGS)
        showScreen {
            val window = if (demo) phone else tablet
            val screens = desktopScreens(
                DesktopScreenScope(now.app, now.navigation, now.shell, status, demo, window.twoPane),
            )
            Box(Modifier.size(1200.dp, 800.dp)) {
                when (tab) {
                    AppTab.SONGS -> screens.songs(PaneActions(null, null))
                    AppTab.BIBLE -> screens.bible(PaneActions(null, null))
                    AppTab.PRESENTATION -> screens.presentations()
                    AppTab.MEDIA -> screens.media(PaneActions(null, null))
                    AppTab.MORE -> screens.pictures()
                    else -> screens.scheduleDrawer({}, {})
                }
            }
        }
        awaitThat { isShowing("Amazing Grace") }

        demo = false
        handOver()
        awaitThat { !isShowing("Amazing Grace") }

        listOf(AppTab.BIBLE, AppTab.PRESENTATION, AppTab.MEDIA, AppTab.MORE, AppTab.LIBRARY).forEach {
            tab = it
            waitForIdle()
        }
        both[1].navigation.pending.mediaUrl = "https://example.org/second.mp4"
        tab = AppTab.MEDIA
        awaitThat { isShowing("example.org/second.mp4") }
        assertNull(both[1].navigation.pending.mediaUrl)
    }

    @Test
    fun theTabletDrawsTheAppOnShowBesideItsRail() = runComposeUiTest {
        val toast = ToastHostState()
        var opened = 0
        var mode by mutableStateOf(AppMode.REMOTE)
        showScreen {
            val scope = now.scope(mode, tablet)
            val pager = rememberPagerState { scope.tabs.size }
            Box(Modifier.size(1200.dp, 800.dp)) { AppScaffold(scope, pager, toast, onOpenDrawer = { opened++ }) }
        }
        assertTrue(isShowing("first songs"))

        handOver()
        assertTrue(isShowing("second songs"))
        click(UiTags.tab(AppTab.BIBLE))
        awaitThat { isShowing("second bible") }
        assertEquals(AppTab.SONGS, both[0].navigation.selectedTab)
        click(UiTags.HEADER_MENU)
        assertEquals(1, opened)

        // Calendar has one tab and no list, so nothing is left for a rail to hold.
        both[1].navigation.goTo(AppTab.CALENDAR)
        mode = AppMode.CALENDAR
        awaitThat { !exists(UiTags.NAV_RAIL_BRAND) }
    }

    // ── The header and what covers it ────────────────────────────────────

    @Test
    fun aSongWithNoBookHasNoSubtitleAndBackWaitsForItsScreen() = runComposeUiTest {
        both[0].navigation.song = OpenSong("Be Thou My Vision", " ")
        both[1].navigation.song = OpenSong("How Great Thou Art", null)
        showHeader()
        click(UiTags.HEADER_BACK)
        assertTrue(isShowing("Be Thou My Vision"), "its screen has not said how to go back yet")

        handOver()
        assertTrue(isShowing("How Great Thou Art"))
        var back = 0
        both[1].navigation.songBack = { back++ }
        click(UiTags.HEADER_BACK)
        assertEquals(1, back)
    }

    @Test
    fun aBookOpenBeforeItsScreenIsReadyStaysOpen() = runComposeUiTest {
        both[0].navigation.goTo(AppTab.BIBLE)
        both[0].navigation.bibleBook = BibleBook(name = "Ruth")
        showHeader()

        click(UiTags.HEADER_BACK)

        assertTrue(isShowing("Ruth"))
    }

    @Test
    fun contactFromSettingsOpensWhereTheModeKeepsIt() = runComposeUiTest {
        var mode by mutableStateOf(AppMode.REMOTE)
        val setups = both.map { SetupState(it.settings, offersModes = true, showSplash = false) }
        both.forEach { it.navigation.openSettings(SettingsSection.ABOUT) }
        showScreen {
            Box(Modifier.size(1200.dp, 800.dp)) { AppOverlays(now.scope(mode, tablet), setups[shown]) }
        }
        awaitThat { exists(UiTags.SETTINGS_CONTACT) }
        click(UiTags.SETTINGS_CONTACT)
        awaitThat { !both[0].navigation.showsSettings }
        assertEquals(MoreDestination.CONTACT, both[0].navigation.moreDestination)
        assertFalse(both[0].navigation.showsContact)

        // Calendar has no More tab to hold it.
        mode = AppMode.CALENDAR
        handOver()
        awaitThat { exists(UiTags.SETTINGS_CONTACT) }
        click(UiTags.SETTINGS_CONTACT)
        awaitThat { exists(UiTags.CONTACT_OVERLAY) }
        assertNull(both[1].navigation.moreDestination)
    }

    private companion object {
        val phone = WindowShape(useRail = false, twoPane = false, tablet = false)
        val tablet = WindowShape(useRail = true, twoPane = true, tablet = true)
    }
}
