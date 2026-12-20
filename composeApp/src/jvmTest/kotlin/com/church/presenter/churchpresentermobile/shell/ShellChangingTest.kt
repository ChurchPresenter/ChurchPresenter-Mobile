package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.pageForTab
import com.church.presenter.churchpresentermobile.tabForPage
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.SetupState
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.library.LibraryTags
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneTags
import com.church.presenter.churchpresentermobile.ui.standalone.VideoTags
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The shell while the mode, the window or the theme changes under it, as it does in the operator's hands. */
@OptIn(ExperimentalTestApi::class)
class ShellChangingTest {

    private val settings = AppSettings(InMemorySettingsStorage())
    private val modeFlow = MutableStateFlow(AppMode.REMOTE)
    private val app = AppDependencies(settings, modeFlow)
    private val navigation = AppNavigation(mutableStateOf(AppTab.SONGS))
    private val shell = ShellState(settings)

    private var mode by mutableStateOf(AppMode.REMOTE)
    private var window by mutableStateOf(phone)
    private var theme by mutableStateOf(ThemeMode.DARK)

    @AfterTest
    fun close() {
        app.desktop.closeClient()
        AppModeHolder.resetForTest()
    }

    private val screens = DesktopScreens(
        songs = { Text("songs screen") },
        bible = { Text("bible screen") },
        media = { Text("media screen") },
        presentations = { Text("presentations screen") },
        pictures = { Text("pictures screen") },
        scheduleDrawer = { _, _ -> Text("desktop schedule") },
    )

    private fun scope() = ShellScope(app, navigation, shell, screens, window, mode)

    private fun switchTo(next: AppMode) {
        modeFlow.value = next
        mode = next
    }

    @Test
    fun thePagerFollowsTheTabsWhenTheModeBringsOthers() = runComposeUiTest {
        lateinit var pager: PagerState
        setContent {
            AppTheme(themeMode = theme) {
                val tabs = AppTab.forMode(mode)
                pager = rememberPagerState { tabs.size }
                TabNavigationEffects(navigation, tabs, pager, mode, window.tablet)
                HorizontalPager(pager) { page -> Text("page ${tabForPage(page, tabs)}") }
            }
        }
        navigation.goTo(AppTab.PRESENTATION)
        awaitThat { isShowing("page PRESENTATION") }

        switchTo(AppMode.STANDALONE)
        awaitThat { navigation.selectedTab in AppTab.forMode(AppMode.STANDALONE) }
        waitForIdle()
        runOnIdle { navigation.goTo(AppTab.LIBRARY) }
        awaitThat { isShowing("page LIBRARY") }

        window = tablet
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertEquals(AppTab.LIBRARY, navigation.selectedTab)
        assertEquals(pageForTab(AppTab.LIBRARY, AppTab.forMode(mode)), pager.currentPage)
    }

    @Test
    fun theDrawerHoldsTheListOfWhicheverModeIsOn() = runComposeUiTest {
        lateinit var drawer: DrawerState
        setContent {
            AppTheme(themeMode = theme) {
                drawer = rememberDrawerState(DrawerValue.Open)
                val current = scope()
                ReportScreenViews(navigation.location(null, current.canvasOpen, drawer.isOpen), drawer)
                WithScheduleDrawer(current, drawer) { Text("the app") }
            }
        }
        awaitThat { isShowing("desktop schedule") }

        switchTo(AppMode.STANDALONE)
        awaitThat { exists(UiTags.DRAWER_EMPTY) }
        assertFalse(isShowing("desktop schedule"))

        theme = ThemeMode.LIGHT
        click(UiTags.DRAWER_CLOSE)
        awaitThat { drawer.currentValue == DrawerValue.Closed }

        switchTo(AppMode.CALENDAR)
        awaitThat { !exists(UiTags.DRAWER_EMPTY) }
        assertTrue(isShowing("the app"))
    }

    @Test
    fun theLiveControlsAreStandalonesAloneAndKeepTheirFold() = runComposeUiTest {
        setContent {
            AppTheme(themeMode = theme) {
                Column {
                    HeaderAccessory(scope())
                    LiveControlsBar(scope())
                }
            }
        }
        waitForIdle()
        assertFalse(exists(StandaloneTags.LIVE_BAR) || exists(StandaloneTags.LIVE_CHIP))

        switchTo(AppMode.STANDALONE)
        app.presentation.engine.setDeck(SlideDeckBuilder.fromAnnouncements(listOf("One", "Two"), "Notices"))
        awaitThat { exists(StandaloneTags.LIVE_BAR) }
        click(StandaloneTags.LIVE_BAR_STATUS)
        assertTrue(navigation.showsSettings)
        assertEquals(SettingsSection.DISPLAY, navigation.settingsSection)

        theme = ThemeMode.LIGHT
        click(StandaloneTags.LIVE_BAR_COLLAPSE)
        awaitThat { exists(StandaloneTags.LIVE_CHIP) }
        assertFalse(exists(StandaloneTags.LIVE_BAR))
        assertTrue(settings.liveBarCollapsed)

        click(StandaloneTags.LIVE_CHIP)
        awaitThat { exists(StandaloneTags.LIVE_BAR) }

        switchTo(AppMode.REMOTE)
        awaitThat { !exists(StandaloneTags.LIVE_BAR) && !exists(StandaloneTags.LIVE_CHIP) }
    }

    @Test
    fun outputsAreHeldOnlyWhileStandaloneIsOn() = runComposeUiTest {
        val screen = FakeOutputSink(id = "hall")
        app.presentation.outputs.register(screen)
        setContent {
            AppTheme(themeMode = theme) { PresentationLifecycle(app.presentation, app.stores.playLog, mode) }
        }
        waitForIdle()
        assertEquals(0, screen.attachCount)

        switchTo(AppMode.STANDALONE)
        awaitThat { app.presentation.outputs.hasAttachedSink }
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertEquals(1, screen.attachCount, "a new theme does not attach it again")

        switchTo(AppMode.CALENDAR)
        awaitThat { !app.presentation.outputs.hasAttachedSink }
    }

    @Test
    fun oneTabShowsWhatItsModeHasForIt() = runComposeUiTest {
        var tab by mutableStateOf(AppTab.MEDIA)
        setContent {
            AppTheme(themeMode = theme) {
                Box(Modifier.size(1200.dp, 800.dp)) { TabScreen(tab, scope(), PaneActions(null, null)) }
            }
        }
        awaitThat { isShowing("media screen") }

        switchTo(AppMode.STANDALONE)
        awaitThat { exists(VideoTags.PREVIEW) }
        window = tablet
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertTrue(exists(VideoTags.PREVIEW))

        tab = AppTab.ANNOUNCEMENTS
        awaitThat { exists(StandaloneTags.NOTICES_EMPTY) }

        tab = AppTab.LIBRARY
        awaitThat { exists(LibraryTags.EMPTY_LIBRARY) }
        navigation.songEditor = EditorTarget(null)
        awaitThat { exists(LibraryTags.FIELD_TITLE) }
        navigation.songEditor = null
        navigation.announcementEditor = EditorTarget(null)
        awaitThat { exists(LibraryTags.FIELD_BODY) }
        navigation.announcementEditor = null
        awaitThat { !exists(LibraryTags.FIELD_BODY) }
    }

    @Test
    fun turningATabletMovesTheTabsToTheRailAndKeepsTheTab() = runComposeUiTest {
        var drawerOpened = 0
        val toast = ToastHostState()
        setContent {
            AppTheme(themeMode = theme) {
                val current = scope()
                val pager = rememberPagerState { current.tabs.size }
                Box(Modifier.size(1200.dp, 800.dp)) {
                    AppScaffold(current, pager, toast, onOpenDrawer = { drawerOpened++ })
                }
            }
        }
        awaitThat { isShowing("songs screen") }
        assertFalse(exists(UiTags.NAV_RAIL_BRAND))
        click(UiTags.HEADER_MENU)

        window = tablet
        awaitThat { exists(UiTags.NAV_RAIL_BRAND) }
        assertTrue(isShowing("songs screen"))
        click(UiTags.HEADER_MENU)
        assertEquals(2, drawerOpened)

        theme = ThemeMode.LIGHT
        click(UiTags.tab(AppTab.BIBLE))
        awaitThat { isShowing("bible screen") }
        click(UiTags.HEADER_SETTINGS)
        assertTrue(navigation.showsSettings)

        switchTo(AppMode.STANDALONE)
        awaitThat { exists(UiTags.tab(AppTab.LIBRARY)) }
        assertFalse(exists(UiTags.tab(AppTab.PRESENTATION)))
    }

    @Test
    fun whatCoversTheTabsStaysUpThroughAChangeOfTheme() = runComposeUiTest {
        val setup = SetupState(settings, offersModes = true, showSplash = false)
        window = tablet
        navigation.openTool(MoreDestination.CANVAS)
        setContent {
            AppTheme(themeMode = theme) {
                Box(Modifier.size(1200.dp, 800.dp)) { AppOverlays(scope(), setup) }
            }
        }
        awaitThat { exists(CANVAS_BACK) }
        switchTo(AppMode.STANDALONE)
        theme = ThemeMode.LIGHT
        waitForIdle()
        click(CANVAS_BACK)
        awaitThat { !exists(CANVAS_BACK) }
        assertNull(navigation.moreDestination)

        // Settings reads the app-wide mode, and has a Display page only in standalone.
        AppModeHolder.setForTest(AppMode.STANDALONE)
        navigation.openSettings(SettingsSection.DISPLAY)
        awaitThat { exists(UiTags.SETTINGS_DISPLAY_SECTION) }
        theme = ThemeMode.DARK
        waitForIdle()
        assertTrue(navigation.showsSettings)
        navigation.closeSettings()
        awaitThat { !exists(UiTags.SETTINGS_DISPLAY_SECTION) }
    }

    private companion object {
        /** `:canvas` keeps its tags to itself; this is its way back to the app. */
        const val CANVAS_BACK = "canvas:back"
        val phone = WindowShape(useRail = false, twoPane = false, tablet = false)
        val tablet = WindowShape(useRail = true, twoPane = true, tablet = true)
    }
}
