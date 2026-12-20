package com.church.presenter.churchpresentermobile

import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.tooling.preview.Preview
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.network.PingReporter
import com.church.presenter.churchpresentermobile.shell.AppDependencies
import com.church.presenter.churchpresentermobile.shell.AppOverlays
import com.church.presenter.churchpresentermobile.shell.AppScaffold
import com.church.presenter.churchpresentermobile.shell.DeepLinkEffect
import com.church.presenter.churchpresentermobile.shell.DesktopConnectionLifecycle
import com.church.presenter.churchpresentermobile.shell.DesktopScreenScope
import com.church.presenter.churchpresentermobile.shell.DesktopStatus
import com.church.presenter.churchpresentermobile.shell.HeaderAccessory
import com.church.presenter.churchpresentermobile.shell.PresentationLifecycle
import com.church.presenter.churchpresentermobile.shell.ReportScreenViews
import com.church.presenter.churchpresentermobile.shell.ReportServerAddress
import com.church.presenter.churchpresentermobile.shell.ShellScope
import com.church.presenter.churchpresentermobile.shell.ShellState
import com.church.presenter.churchpresentermobile.shell.TabNavigationEffects
import com.church.presenter.churchpresentermobile.shell.WithScheduleDrawer
import com.church.presenter.churchpresentermobile.shell.currentWindowShape
import com.church.presenter.churchpresentermobile.shell.desktopScreens
import com.church.presenter.churchpresentermobile.shell.rememberAppNavigation
import com.church.presenter.churchpresentermobile.shell.rememberDemoMode
import com.church.presenter.churchpresentermobile.shell.rememberDesktopStatus
import com.church.presenter.churchpresentermobile.ui.AppBackHandler
import com.church.presenter.churchpresentermobile.ui.LocalHeaderAccessory
import com.church.presenter.churchpresentermobile.ui.LocalQrScanner
import com.church.presenter.churchpresentermobile.ui.QrScanButton
import com.church.presenter.churchpresentermobile.ui.QrScanner
import com.church.presenter.churchpresentermobile.ui.SetupScreens
import com.church.presenter.churchpresentermobile.ui.SetupState
import com.church.presenter.churchpresentermobile.ui.SetupStep
import com.church.presenter.churchpresentermobile.ui.hasCameraAvailable
import com.church.presenter.churchpresentermobile.ui.rememberSetupState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.util.Analytics
import com.church.presenter.churchpresentermobile.util.AnalyticsEvent
import com.church.presenter.churchpresentermobile.util.AnalyticsParam
import com.church.presenter.churchpresentermobile.util.appVersion
import kotlinx.coroutines.launch

/**
 * The whole app.
 *
 * Only puts the pieces together, which are in `shell/`: what the app is built from in
 * `AppDependencies`, where the operator is in `AppNavigation`, and the work that runs while it is open
 * in the two lifecycles.
 *
 * @param appSettings The persisted settings the whole shell reads. Defaults to
 * the real store; supplied by tests so what the app shows after the splash —
 * mode picker, connection setup, status check or the tab strip — is decided by
 * the test rather than by whatever happens to be on the machine running it.
 * @param onLaunchPing How the launch ping reaches the live map, taking the
 * install id. Supplied only by tests: the default is the real reporter, and
 * without this seam merely *rendering* App in a test sends a request to
 * churchpresenter.org and books a phantom install on the map. The same seam
 * shape as `providedViewModel` / `serviceFactory` elsewhere in this codebase.
 */
@Composable
@Preview
fun App(
    appSettings: AppSettings = remember { AppSettings() },
    onLaunchPing: (String) -> Unit = { PingReporter.pingOnOpen(it) },
) {
    // Before anything reads it. AppSettings keeps it at REMOTE where there is nothing to present on.
    remember(appSettings) { AppModeHolder.init(appSettings) }
    val mode by AppModeHolder.mode.collectAsState()
    val tabs = AppTab.forMode(mode)
    val window = currentWindowShape()

    val dependencies = remember { AppDependencies(appSettings) }
    val shell = remember { ShellState(appSettings) }
    val navigation = rememberAppNavigation(tabs)
    val setup = rememberSetupState(appSettings)
    val status = rememberDesktopStatus(appSettings, shell.settingsSaveToken)
    val toast = remember { ToastHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val pagerState = rememberPagerState(
        initialPage = pageForTab(navigation.selectedTab, tabs),
        pageCount = { tabs.size },
    )

    DesktopConnectionLifecycle(appSettings, dependencies.desktop, onLaunchPing, PingReporter::pingConnected)
    PresentationLifecycle(dependencies.presentation, dependencies.stores.playLog, mode)
    ReportServerAddress(appSettings, shell.settingsSaveToken)
    DeepLinkEffect(appSettings, shell, navigation, toast, setup.isConnecting)
    TabNavigationEffects(navigation, tabs, pagerState, mode, window.tablet)
    // Uploads can be switched off at the desktop at any time, so Media asks again when it opens.
    LaunchedEffect(navigation.selectedTab) {
        if (navigation.selectedTab == AppTab.MEDIA && mode == AppMode.REMOTE) status.refreshQuietly()
    }
    // Not in two panes, where the launcher never went away and back would only empty the other pane.
    AppBackHandler(enabled = navigation.inMoreDetail && !window.twoPane) { navigation.moreDestination = null }

    // Here, outside the setup screens, so content loads behind the splash.
    val screens = desktopScreens(
        DesktopScreenScope(dependencies, navigation, shell, status, rememberDemoMode(), window.twoPane),
    )
    val scope = ShellScope(dependencies, navigation, shell, screens, window, mode)
    val step = setup.step(mode)
    ReportScreenViews(
        navigation.location(step, scope.canvasOpen, drawerState.currentValue == DrawerValue.Open),
        drawerState,
    )

    AppFrame(themeMode = shell.themeMode) {
        if (step != null) {
            SetupGate(step, setup, scope, status)
        } else {
            AppShell(scope, setup, drawerState, pagerState, toast)
        }
    }
}

/** The splash, the first run and the status check, which cover the app until they are done. */
@Composable
private fun SetupGate(step: SetupStep, setup: SetupState, scope: ShellScope, status: DesktopStatus) {
    SetupScreens(
        step = step,
        setup = setup,
        status = status.state,
        appVersion = appVersion,
        twoPane = scope.window.twoPane,
        onModeChosen = { chosen ->
            Analytics.logEvent(
                AnalyticsEvent.SETTINGS_SAVED,
                mapOf(AnalyticsParam.TAB_NAME to chosen.name.lowercase()),
            )
        },
        onConnected = scope.shell::settingsSaved,
        onRecheck = status.recheck,
        onOpenSettings = scope.openSettings,
    )
}

/** The app itself: the tabs, what covers them, and the schedule drawer around it all. */
@Composable
private fun AppShell(
    scope: ShellScope,
    setup: SetupState,
    drawerState: DrawerState,
    pagerState: PagerState,
    toast: ToastHostState,
) {
    val coroutineScope = rememberCoroutineScope()
    WithScheduleDrawer(scope, drawerState) {
        CompositionLocalProvider(LocalHeaderAccessory provides { HeaderAccessory(scope) }) {
            AppScaffold(scope, pagerState, toast, onOpenDrawer = { coroutineScope.launch { drawerState.open() } })
            AppOverlays(scope, setup)
        }
    }
}

/** The theme, and the camera button the screens in other modules cannot build for themselves. */
@Composable
private fun AppFrame(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val hasCamera = hasCameraAvailable()
    val scanner = remember(hasCamera) {
        QrScanner(
            hasCamera = hasCamera,
            launcher = { onScanned, button -> QrScanButton(onScanned, button = button) },
            button = { onScanned, modifier -> QrScanButton(onScanned, modifier) },
        )
    }
    AppTheme(themeMode = themeMode) {
        CompositionLocalProvider(LocalQrScanner provides scanner, content = content)
    }
}
