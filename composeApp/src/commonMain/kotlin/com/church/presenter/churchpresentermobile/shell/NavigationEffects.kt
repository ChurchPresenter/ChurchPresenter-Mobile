package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.church.presenter.churchpresentermobile.DeepLinkHandler
import com.church.presenter.churchpresentermobile.ScreenLocation
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.currentScreenName
import com.church.presenter.churchpresentermobile.deepLinkOpensSettings
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.pageForTab
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.deep_link_connected
import com.church.presenter.churchpresentermobile.tabForPage
import com.church.presenter.churchpresentermobile.util.Analytics
import com.church.presenter.churchpresentermobile.util.AnalyticsEvent
import com.church.presenter.churchpresentermobile.util.AnalyticsParam
import com.church.presenter.churchpresentermobile.util.CrashReporting
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.stringResource

/**
 * Keeps the selected tab, the pager and the mode's tab strip in step, and answers shortcuts.
 *
 * Every effect that turns a page into a tab is keyed on [tabs] as well as the pager. Two modes can have
 * strips of the same length, and a tab can sit at a different index in each, so an effect that
 * outlived the switch would go on reading the old strip. That once looped the app through three tabs.
 */
@Composable
internal fun TabNavigationEffects(
    navigation: AppNavigation,
    tabs: List<AppTab>,
    pagerState: PagerState,
    mode: AppMode,
    tablet: Boolean,
) {
    LaunchedEffect(mode, tablet) { navigation.settle(mode, tablet) }

    val shortcutTab by TabNavigationHandler.requestedTab.collectAsState()
    LaunchedEffect(shortcutTab) {
        shortcutTab?.let { tab ->
            navigation.goTo(tab)
            TabNavigationHandler.consume()
        }
    }

    // The tab the pager last reached, or null while it is on its way to one.
    var reachedTab by remember { mutableStateOf<AppTab?>(null) }

    // settledPage skips the pages an animation passes through. The first emission only repeats where
    // the pager started, and taking it would undo a shortcut still waiting above.
    //
    // A second tap stops the first one's scroll, and the pager then settles for a moment on whatever
    // page it was passing. Nobody chose that page: taking it would undo the second tap.
    LaunchedEffect(pagerState, tabs) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect { page ->
            if (reachedTab == navigation.selectedTab) navigation.goTo(tabForPage(page, tabs))
        }
    }

    val selectedTab = navigation.selectedTab
    LaunchedEffect(selectedTab, tabs) {
        val targetPage = pageForTab(selectedTab, tabs)
        reachedTab = null
        try {
            // A scroll that was stopped can leave the right page part way across.
            if (pagerState.currentPage != targetPage || pagerState.currentPageOffsetFraction != 0f) {
                pagerState.animateScrollToPage(targetPage)
            }
        } finally {
            // Also when a finger stops the scroll: from then on the page is the operator's to choose.
            reachedTab = selectedTab
        }
        val name = selectedTab.name.lowercase()
        Analytics.logEvent(AnalyticsEvent.TAB_SELECTED, mapOf(AnalyticsParam.TAB_NAME to name))
        // A breadcrumb, so a crash report shows which tabs led up to it.
        CrashReporting.log("Tab selected: $name")
    }
}

/** Reports the screen on show, again when an overlay closes over the one beneath it. */
@Composable
internal fun ReportScreenViews(location: ScreenLocation, drawerState: DrawerState) {
    LaunchedEffect(drawerState.currentValue) {
        if (drawerState.currentValue == DrawerValue.Open) {
            Analytics.logEvent(AnalyticsEvent.SCHEDULE_DRAWER_OPENED)
        }
    }
    val screenName = currentScreenName(location)
    LaunchedEffect(screenName) {
        screenName?.let(Analytics::logScreenView)
    }
}

/** Tells the operator a scanned link changed the server, and has every screen load again. */
@Composable
internal fun DeepLinkEffect(
    settings: AppSettings,
    shell: ShellState,
    navigation: AppNavigation,
    toast: ToastHostState,
    isConnecting: Boolean,
    applied: StateFlow<Int> = DeepLinkHandler.appliedCount,
) {
    val appliedCount by applied.collectAsState()
    // Read while composing, so it names the host and port the link has just written.
    val message = stringResource(Res.string.deep_link_connected, settings.host, settings.port.toString())
    LaunchedEffect(appliedCount) {
        if (appliedCount > 0) {
            shell.settingsSaved()
            if (deepLinkOpensSettings(isConnecting)) navigation.openSettings()
            toast.show(message)
        }
    }
}
