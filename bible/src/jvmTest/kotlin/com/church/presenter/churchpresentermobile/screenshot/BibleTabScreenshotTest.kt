package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.BibleScreen
import com.church.presenter.churchpresentermobile.viewmodel.BibleViewModel
import kotlin.test.Test

/**
 * The Bible tab as a whole screen, wired the way the app wires it.
 *
 * Captured in **demo mode** — the sample content the app itself ships for a device with no computer
 * to talk to — so this is a picture of the real screen with real data rather than of a spinner or an
 * error.
 */
class BibleTabScreenshotTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())

    private fun bibleTab(): @Composable () -> Unit {
        val appSettings = settings()
        val viewModel = BibleViewModel(appSettings, ServerEventService(appSettings), isDemoMode = true)
        return {
            BibleScreen(
                appSettings = appSettings,
                isDemoMode = true,
                settingsSaveToken = 0,
                onNavigationChanged = { _, _ -> },
                onRegisterBackAction = {},
                noBibles = {},
                providedViewModel = viewModel,
            )
        }
    }

    @Test
    fun bible() = screenshot("bible-tab__demo-library", content = bibleTab())
}
