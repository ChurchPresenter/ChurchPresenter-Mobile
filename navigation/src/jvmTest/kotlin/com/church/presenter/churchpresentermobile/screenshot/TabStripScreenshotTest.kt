package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.surface.VerticalDivider
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.ui.BottomTabBar
import com.church.presenter.churchpresentermobile.ui.GearButton
import com.church.presenter.churchpresentermobile.ui.NavRail
import com.church.presenter.churchpresentermobile.ui.ScreenHeader
import kotlin.test.Test

/** The tabs, along the bottom of a phone and down the side of a tablet, in each mode's own set. */
class TabStripScreenshotTest {

    @Test
    fun bottomBarRemoteMode() = screenshot("bottom-tab-bar__remote") {
        BottomTabBar(selectedTab = AppTab.SONGS, onTabSelected = {}, tabs = AppTab.forMode(AppMode.REMOTE))
    }

    @Test
    fun bottomBarRemoteModeLastTabSelected() = screenshot("bottom-tab-bar__remote-more-selected") {
        BottomTabBar(selectedTab = AppTab.MORE, onTabSelected = {}, tabs = AppTab.forMode(AppMode.REMOTE))
    }

    @Test
    fun bottomBarStandaloneMode() = screenshot("bottom-tab-bar__standalone") {
        // A different tab set entirely — the phone drives its own output, so
        // the Library and Announcements replace Media and the desktop's decks.
        BottomTabBar(
            selectedTab = AppTab.LIBRARY,
            onTabSelected = {},
            tabs = AppTab.forMode(AppMode.STANDALONE),
        )
    }

    /** The rail fills the height it is given, so the frame has to give it one. */
    private fun rail(selected: AppTab, tabs: List<AppTab>): @Composable () -> Unit = {
        Box(Modifier.height(420.dp)) {
            NavRail(selectedTab = selected, onTabSelected = {}, tabs = tabs)
        }
    }

    @Test
    fun railRemote() = screenshot(
        "nav-rail__remote",
        width = null,
        content = rail(AppTab.SONGS, AppTab.forMode(AppMode.REMOTE)),
    )

    @Test
    fun railStandalone() = screenshot(
        "nav-rail__standalone",
        width = null,
        // A different tab set entirely — the Library and Announcements replace
        // Media and the desktop's decks, exactly as in the bottom strip.
        content = rail(AppTab.LIBRARY, AppTab.forMode(AppMode.STANDALONE)),
    )

    @Test
    fun shellCorners() = screenshot(
        name = "shell-tablet__corners",
        width = null,
        surface = TABLET_SURFACE,
    ) {
        // Where the hamburger and the gear live beside a rail: the rail's
        // top-left and the window's top-right, not each pane's header.
        Row(Modifier.fillMaxSize()) {
            NavRail(AppTab.SONGS, onTabSelected = {}, tabs = AppTab.forMode(AppMode.REMOTE), onMenu = {})
            Box(Modifier.weight(1f).fillMaxSize()) {
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.width(380.dp).fillMaxHeight()) { ScreenHeader(title = "Songs") }
                    VerticalDivider(fullHeight = true)
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        ScreenHeader(title = "Amazing Grace", subtitle = "Hymns")
                    }
                }
                GearButton(
                    onClick = {},
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 20.dp),
                )
            }
        }
    }
}
