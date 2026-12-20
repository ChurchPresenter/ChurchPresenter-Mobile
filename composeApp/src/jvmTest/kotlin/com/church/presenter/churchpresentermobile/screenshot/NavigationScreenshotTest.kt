package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.ui.MoreScreen
import kotlin.test.Test

/**
 * The screen that decides where the operator goes: the More launcher, whose
 * list differs between the modes.
 */
class NavigationScreenshotTest {

    @Test
    fun moreRemote() = screenshot("more__remote") {
        MoreScreen(mode = AppMode.REMOTE, onSelect = {})
    }

    @Test
    fun moreStandalone() = screenshot("more__standalone") {
        // Fewer rows: the destinations that need a desktop are not offered,
        // because reaching one can only end in a timeout.
        MoreScreen(mode = AppMode.STANDALONE, onSelect = {})
    }

    @Test
    fun moreCalendar() = screenshot("more__calendar") {
        // One row: everything else here either drives a desktop or projects.
        MoreScreen(mode = AppMode.CALENDAR, onSelect = {})
    }
}
