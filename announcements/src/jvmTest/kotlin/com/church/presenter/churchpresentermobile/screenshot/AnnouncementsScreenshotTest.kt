package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.remember
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.AnnouncementsScreen
import kotlin.test.Test

/** The Announcements tab as the app shows it. */
class AnnouncementsScreenshotTest {

    @Test
    fun initial() = screenshot("announcements__initial") {
        AnnouncementsScreen(
            appSettings = remember { AppSettings(InMemorySettingsStorage()) },
            eventService = remember { FakeWsSender() },
        )
    }
}
