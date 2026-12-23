package com.church.presenter.churchpresentermobile.shell

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHost
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.showsTabBar
import com.church.presenter.churchpresentermobile.tabDrawsOwnHeader
import com.church.presenter.churchpresentermobile.tabForPage
import com.church.presenter.churchpresentermobile.ui.BottomTabBar
import com.church.presenter.churchpresentermobile.ui.GearButton
import com.church.presenter.churchpresentermobile.ui.LocalHeaderAccessory
import com.church.presenter.churchpresentermobile.ui.NavRail
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** The header, the tab on show and the way between tabs, in the phone's shape or the tablet's. */
@Composable
internal fun AppScaffold(
    scope: ShellScope,
    pagerState: PagerState,
    toast: ToastHostState,
    onOpenDrawer: () -> Unit,
) {
    val useRail = scope.window.useRail
    val pane = PaneActions(
        onMenu = onOpenDrawer.takeIf { !useRail && scope.hasDrawer },
        onSettings = scope.openSettings.takeUnless { useRail },
    )
    Scaffold(
        containerColor = AppTheme.colors.background,
        snackbarHost = { ToastHost(toast) },
        topBar = { if (!useRail) AppHeader(scope, pane) },
        bottomBar = { if (!useRail) PhoneBottomBar(scope) },
    ) { innerPadding ->
        // Consumed as well as applied: the bars stay behind the keyboard, so an editor's imePadding
        // counts only the part of the keyboard above them.
        val modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)
        if (useRail) {
            RailLayout(scope, pane, onOpenDrawer, modifier)
        } else {
            // Locked inside a detail. There is no pager beside a rail, where a horizontal swipe
            // belongs to the content.
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !scope.navigation.inDetail,
                modifier = modifier,
                beyondViewportPageCount = 0,
            ) { page -> TabScreen(tabForPage(page, scope.tabs), scope, pane) }
        }
    }
}

@Composable
private fun PhoneBottomBar(scope: ShellScope) {
    Column {
        LiveControlsBar(scope)
        if (showsTabBar(scope.tabs)) {
            BottomTabBar(
                selectedTab = scope.navigation.selectedTab,
                tabs = scope.tabs,
                onTabSelected = scope.navigation::tapTab,
            )
        } else {
            // The tab bar clears the system navigation bar; with a single tab (calendar mode) this does.
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun RailLayout(scope: ShellScope, pane: PaneActions, onOpenDrawer: () -> Unit, modifier: Modifier) {
    val selectedTab = scope.navigation.selectedTab
    val hasTabs = showsTabBar(scope.tabs)
    Row(modifier = modifier) {
        if (hasTabs || scope.hasDrawer) {
            NavRail(
                selectedTab = selectedTab,
                tabs = if (hasTabs) scope.tabs else emptyList(),
                onTabSelected = scope.navigation::tapTab,
                onMenu = onOpenDrawer.takeIf { scope.hasDrawer },
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            // The window's corner carries the gear and the live chip for every header beneath it. The
            // calendar keeps Add service in that corner, so there its own header draws both.
            val paneAccessory = if (scope.calendarOpen) LocalHeaderAccessory.current else null
            CompositionLocalProvider(LocalHeaderAccessory provides paneAccessory) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (!tabDrawsOwnHeader(selectedTab, scope.window.twoPane)) AppHeader(scope, pane)
                    Box(modifier = Modifier.weight(1f)) { TabScreen(selectedTab, scope, pane) }
                    LiveControlsBar(scope)
                }
            }
            if (!scope.calendarOpen) {
                WindowCorner(
                    onSettings = scope.openSettings,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
    }
}

/** The one gear for a tablet's whole window, in its top corner. */
@Composable
private fun WindowCorner(onSettings: () -> Unit, modifier: Modifier) {
    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = AppTheme.spacing.spacing16, end = AppTheme.spacing.spacing20),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        LocalHeaderAccessory.current?.invoke()
        GearButton(onClick = onSettings, modifier = Modifier.testTag(UiTags.HEADER_SETTINGS))
    }
}
