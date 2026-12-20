package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.testutil.APP_VERSION
import com.church.presenter.churchpresentermobile.ui.ContactOverlay
import com.church.presenter.churchpresentermobile.ui.ContactScreen
import kotlin.test.Test

/** The contact form, in the More tab and over calendar mode. */
class ContactScreenshotTest {

    @Test
    fun contact() = screenshot("contact__form") {
        ContactScreen(APP_VERSION)
    }

    @Test
    fun contactOverCalendarMode() = screenshot("contact__overlay") {
        // Calendar mode has no More tab, so Settings' Contact us opens the form over the planner,
        // with a Back arrow to return to it.
        ContactOverlay(APP_VERSION, onClose = {})
    }
}
