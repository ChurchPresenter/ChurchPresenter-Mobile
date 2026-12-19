package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.SettingsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The offer to scan the desktop's code in Settings, which only a device with a camera is made. On the
 * JVM because the card is found by its words, which do not resolve in the wasm test runtime.
 */
@OptIn(ExperimentalTestApi::class)
class SettingsScanCardTest {

    private fun ComposeUiTest.showServer(hasCamera: Boolean, body: String, twoPane: Boolean = false) {
        val settings = AppSettings(InMemorySettingsStorage())
        val status = statusVm(settings, body)
        showScreen {
            CompositionLocalProvider(LocalQrScanner provides QrScanner(hasCamera) { _, _ -> }) {
                SettingsScreen(
                    appSettings = settings,
                    onDismiss = {},
                    onSaved = {},
                    onContact = {},
                    providedViewModel = SettingsViewModel(settings),
                    providedStatusViewModel = status,
                    twoPane = twoPane,
                    initialSection = SettingsSection.SERVER,
                    onThemeChange = {},
                )
            }
        }
        awaitThat { status.uiState.value !is StatusUiState.Loading }
        waitForIdle()
    }

    @Test
    fun withoutACameraNoScanIsOffered() = runComposeUiTest {
        showServer(hasCamera = false, body = NOT_CHURCH_PRESENTER)

        assertFalse(isShowing(FASTEST))
        assertFalse(isShowing(SCAN))
    }

    @Test
    fun scanningIsTheFastestWayWhileNothingIsConnected() = runComposeUiTest {
        showServer(hasCamera = true, body = NOT_CHURCH_PRESENTER)

        assertTrue(isShowing(FASTEST))
    }

    @Test
    fun onceConnectedScanningIsOnlyOffered() = runComposeUiTest {
        showServer(hasCamera = true, body = healthyDesktop, twoPane = true)

        assertTrue(isShowing(SCAN))
        assertFalse(isShowing(FASTEST))
    }

    private companion object {
        const val FASTEST = "Fastest way to connect"
        const val SCAN = "Connect with a QR code"
    }
}
