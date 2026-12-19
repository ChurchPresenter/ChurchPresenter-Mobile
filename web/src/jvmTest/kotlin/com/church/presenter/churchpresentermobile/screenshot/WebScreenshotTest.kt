package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.remember
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.WebScreen
import kotlin.test.Test

/** The Web tab as the app shows it. */
class WebScreenshotTest {

    @Test
    fun noBookmarks() = screenshot("web__no-bookmarks") {
        WebScreen(
            appSettings = remember { AppSettings(InMemorySettingsStorage()) },
            eventService = remember { FakeWsSender() },
        )
    }
}
