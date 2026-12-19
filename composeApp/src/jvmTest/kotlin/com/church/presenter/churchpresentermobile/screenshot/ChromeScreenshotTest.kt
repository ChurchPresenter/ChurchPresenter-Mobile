package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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

/**
 * The app's chrome: the strip along the bottom and the header along the top.
 *
 * Both are on screen for the whole session, and both change shape with what the
 * app is doing — a different set of tabs per [AppMode], a header that grows a
 * back arrow or a settings gear depending on where the operator is. Those are
 * the states captured here.
 */
class ChromeScreenshotTest {

    @Test
    fun bottomBarRemoteMode() = screenshot("bottom-tab-bar__remote") {
        BottomTabBar(selectedTab = AppTab.SONGS, onTabSelected = {})
    }

    @Test
    fun bottomBarRemoteModeLastTabSelected() = screenshot("bottom-tab-bar__remote-more-selected") {
        BottomTabBar(selectedTab = AppTab.MORE, onTabSelected = {})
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

    @Test
    fun headerTitleOnly() = screenshot("screen-header__title-only") {
        ScreenHeader(title = "Songs")
    }

    @Test
    fun headerWithSubtitle() = screenshot("screen-header__with-subtitle") {
        ScreenHeader(title = "Songs", subtitle = "412 in your library")
    }

    @Test
    fun headerWithBack() = screenshot("screen-header__with-back") {
        ScreenHeader(title = "Amazing Grace", subtitle = "Hymns", onBack = {})
    }

    @Test
    fun headerWithMenuAndSettings() = screenshot("screen-header__with-menu-and-settings") {
        ScreenHeader(title = "Songs", onMenu = {}, onSettings = {})
    }

    @Test
    fun headerCompact() = screenshot("screen-header__compact") {
        // What a pushed detail screen uses: a back arrow and no gear.
        ScreenHeader(title = "Settings", onBack = {})
    }

    @Test
    fun shellCorners() = screenshot(
        name = "shell-tablet__corners",
        width = null,
        surface = Screenshots.TABLET_SURFACE,
    ) {
        // Where the hamburger and the gear live beside a rail: the rail's
        // top-left and the window's top-right, not each pane's header.
        Row(Modifier.fillMaxSize()) {
            NavRail(selectedTab = AppTab.SONGS, onTabSelected = {}, onMenu = {})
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
