package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.ui.SplashScreen
import kotlin.test.Test

/** The screen left over: the splash. */
class RemainingScreensScreenshotTest {

    @Test
    fun splash() = screenshot("splash__initial") {
        // The splash animates and then calls onComplete; the capture is of the
        // frame the composition settles on, which is what a cold launch shows.
        SplashScreen(onComplete = {})
    }
}
