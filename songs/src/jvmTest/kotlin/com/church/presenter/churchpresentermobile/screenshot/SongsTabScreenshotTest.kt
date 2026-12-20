package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasText
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.SongsTable
import kotlin.test.Test

/**
 * The Songs tab as a whole screen, in **demo mode**: the sample content the app itself ships for a
 * device with no computer to talk to, so these are pictures of the real screen with real data.
 */
class SongsTabScreenshotTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())

    private fun songsTab(): @Composable () -> Unit = {
        SongsTable(appSettings = settings(), isDemoMode = true, settingsSaveToken = 0)
    }

    @Test
    fun songs() = screenshot(
        "songs-tab__demo-library",
        until = { onAllNodes(hasText("Amazing", substring = true)).fetchSemanticsNodes().isNotEmpty() },
        content = songsTab(),
    )

    @Test
    fun songsOnATablet() = screenshot(
        "songs-tab__tablet",
        width = TABLET_WIDTH,
        until = { onAllNodes(hasText("Amazing", substring = true)).fetchSemanticsNodes().isNotEmpty() },
        content = songsTab(),
    )
}
