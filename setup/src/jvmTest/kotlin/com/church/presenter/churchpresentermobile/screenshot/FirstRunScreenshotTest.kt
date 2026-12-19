package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.DesktopAddressFields
import com.church.presenter.churchpresentermobile.ui.ModePickerScreen
import com.church.presenter.churchpresentermobile.ui.SplashScreen
import kotlin.test.Test

/** The first screens a new install shows, and the address form they share with Settings. */
class FirstRunScreenshotTest {

    private fun settings(host: String = "") =
        AppSettings(InMemorySettingsStorage()).apply { if (host.isNotEmpty()) this.host = host }

    @Test
    fun splash() = screenshot("splash__initial") {
        // The splash animates and then calls onComplete; the capture is of the
        // frame the composition settles on, which is what a cold launch shows.
        SplashScreen(onComplete = {})
    }

    @Test
    fun modePickerRemote() = screenshot(
        "mode-picker__remote-selected",
        width = null,
        surface = PHONE_SURFACE,
    ) {
        ModePickerScreen(onModeChosen = {}, initialMode = AppMode.REMOTE)
    }

    @Test
    fun modePickerStandalone() = screenshot(
        "mode-picker__standalone-selected",
        width = null,
        surface = PHONE_SURFACE,
    ) {
        ModePickerScreen(onModeChosen = {}, initialMode = AppMode.STANDALONE)
    }

    @Test
    fun modePickerCalendar() = screenshot(
        "mode-picker__calendar-selected",
        width = null,
        surface = PHONE_SURFACE,
    ) {
        // The third card, for a phone that plans and never projects.
        ModePickerScreen(onModeChosen = {}, initialMode = AppMode.CALENDAR)
    }

    @Test
    fun addressFields() = screenshot("desktop-address__with-hint") {
        DesktopAddressFields(settings = settings(host = "192.168.1.10"))
    }

    @Test
    fun addressFieldsWithoutHint() = screenshot("desktop-address__no-hint") {
        DesktopAddressFields(settings = settings(host = "192.168.1.10"), showHint = false)
    }

    @Test
    fun addressFieldsEmpty() = screenshot("desktop-address__empty") {
        DesktopAddressFields(settings = settings())
    }
}
