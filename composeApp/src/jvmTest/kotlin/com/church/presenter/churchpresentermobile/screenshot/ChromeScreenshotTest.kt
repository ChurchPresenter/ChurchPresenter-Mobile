package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.ui.ScreenHeader
import kotlin.test.Test

/**
 * The header along the top, which grows a back arrow or a settings gear
 * depending on where the operator is. The tab strips are `:navigation`'s.
 */
class ChromeScreenshotTest {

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
}
