package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.LocalSetlistEntry
import com.church.presenter.churchpresentermobile.model.SetlistEntryType
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.ScheduleDrawerContent
import com.church.presenter.churchpresentermobile.ui.ServiceOrderDrawerContent
import kotlin.test.Test

/**
 * The two drawers: the desktop's schedule, on the app's own demo content, and the
 * phone's running order, whose empty state nobody sees until the Sunday it matters.
 */
class ScheduleScreenshotTest {

    private val entries = listOf(
        LocalSetlistEntry(type = SetlistEntryType.SONG, reference = "1", title = "Amazing Grace"),
        LocalSetlistEntry(type = SetlistEntryType.BIBLE, reference = "John 3:16", title = "John 3:16"),
        LocalSetlistEntry(
            type = SetlistEntryType.ANNOUNCEMENT,
            reference = "welcome",
            title = "Welcome and notices",
        ),
        LocalSetlistEntry(type = SetlistEntryType.SONG, reference = "104", title = "How Great Thou Art"),
    )

    @Test
    fun schedule() = screenshot("schedule-drawer__demo") {
        ScheduleDrawerContent(
            appSettings = AppSettings(InMemorySettingsStorage()),
            isDemoMode = true,
            settingsSaveToken = 0,
        )
    }

    @Test
    fun serviceOrderPopulated() = screenshot("service-order__populated") {
        ServiceOrderDrawerContent(entries = entries)
    }

    @Test
    fun serviceOrderSingleEntry() = screenshot("service-order__single-entry") {
        // One row is both first and last, so both reorder controls are disabled
        // — a state the four-row capture cannot show.
        ServiceOrderDrawerContent(entries = entries.take(1))
    }

    @Test
    fun serviceOrderEmpty() = screenshot("service-order__empty") {
        ServiceOrderDrawerContent(entries = emptyList())
    }

    @Test
    fun serviceOrderLocalFiles() = screenshot("service-order__videos-and-photos") {
        // The last video was deleted after it was scheduled.
        ServiceOrderDrawerContent(
            entries = listOf(
                LocalSetlistEntry(SetlistEntryType.VIDEO, "v1", "Countdown - 5 min"),
                LocalSetlistEntry(SetlistEntryType.PHOTO, "p1", "sunrise.jpg"),
                LocalSetlistEntry(SetlistEntryType.VIDEO, "v2", "Welcome video"),
            ),
            isMissing = { it.reference == "v2" },
        )
    }
}
