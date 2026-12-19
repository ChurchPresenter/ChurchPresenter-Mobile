package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The screens between opening the app and its first tab, as the app runs them: one at a time, each
 * one's buttons leading to the next.
 */
@OptIn(ExperimentalTestApi::class)
class SetupScreensTest {

    @AfterTest
    fun forgetTheMode() = AppModeHolder.resetForTest()

    private val events = mutableListOf<String>()

    private fun settings(connected: Boolean = false, modeChosen: Boolean = true) =
        AppSettings(InMemorySettingsStorage()).apply {
            isModeChosen = modeChosen
            isConnectSetupDone = connected
        }

    private fun ComposeUiTest.launch(
        settings: AppSettings,
        splash: Boolean = false,
        status: StatusUiState = StatusUiState.Error("Server not reachable."),
    ) = showScreen {
        CompositionLocalProvider(LocalSplashShown provides splash) {
            val setup = rememberSetupState(settings)
            val mode by AppModeHolder.mode.collectAsState()
            setup.step(mode)?.let { step ->
                SetupScreens(
                    step = step,
                    setup = setup,
                    status = status,
                    appVersion = "1.0",
                    twoPane = false,
                    onModeChosen = { events += "mode ${it.name}" },
                    onConnected = { events += "connected" },
                    onRecheck = { events += "recheck" },
                    onOpenSettings = { events += "settings" },
                )
            }
        }
    }

    @Test
    fun theSplashHandsOverToSetupOnANewDevice() = runComposeUiTest {
        launch(settings(), splash = true)
        assertFalse(exists(UiTags.CONNECT_SKIP))

        mainClock.advanceTimeBy(SPLASH_MS)
        waitForIdle()

        assertTrue(exists(UiTags.CONNECT_SKIP), "a device that was never set up was not asked to")
    }

    @Test
    fun skippingSetupIsRememberedAndMovesOn() = runComposeUiTest {
        // Without the flag every later launch would ask again.
        val settings = settings()
        launch(settings)

        click(UiTags.CONNECT_SKIP)

        assertTrue(settings.isConnectSetupDone)
        assertTrue(settings.isSetupComplete)
        assertTrue(exists(UiTags.STATUS_ERROR))
        assertEquals(emptyList(), events, "nothing was connected, so nothing reloads")
    }

    @Test
    fun finishingSetupIsRememberedAndReloadsTheApp() = runComposeUiTest {
        val settings = settings()
        launch(settings)

        click(UiTags.CONNECT_DONE)

        assertTrue(settings.isConnectSetupDone)
        assertTrue(exists(UiTags.STATUS_ERROR))
        assertEquals(listOf("connected"), events)
    }

    @Test
    fun aDeviceThatFinishedSetupIsNotAskedAgain() = runComposeUiTest {
        launch(settings(connected = true))

        assertFalse(exists(UiTags.CONNECT_SKIP))
        assertTrue(exists(UiTags.STATUS_ERROR))
    }

    @Test
    fun theStatusCheckCanBeRunAgainOrLeft() = runComposeUiTest {
        launch(settings(connected = true))

        click(UiTags.STATUS_RETRY)
        click(UiTags.STATUS_CONTINUE)

        assertEquals(listOf("recheck"), events)
        assertFalse(exists(UiTags.STATUS_ERROR))
    }

    @Test
    fun theStatusCheckLeadsToSettings() = runComposeUiTest {
        launch(settings(connected = true))

        click(UiTags.STATUS_OPEN_SETTINGS)

        assertEquals(listOf("settings"), events)
        assertFalse(exists(UiTags.STATUS_ERROR))
    }

    @Test
    fun theChosenModeIsSavedAndReported() = runComposeUiTest {
        val settings = settings(modeChosen = false)
        val setup = SetupState(settings, offersModes = true, showSplash = false)
        showScreen {
            setup.step(settings.appMode)?.let { step ->
                SetupScreens(
                    step = step,
                    setup = setup,
                    status = StatusUiState.Loading,
                    appVersion = "1.0",
                    twoPane = false,
                    onModeChosen = { events += "mode ${it.name}" },
                    onConnected = {},
                    onRecheck = {},
                    onOpenSettings = {},
                )
            }
        }

        click(UiTags.modeCard(AppMode.CALENDAR))
        click(UiTags.MODE_CONTINUE)

        assertEquals(AppMode.CALENDAR, settings.appMode)
        assertEquals(listOf("mode CALENDAR"), events)
        assertFalse(exists(UiTags.MODE_CONTINUE))
    }

    @Test
    fun aTabletGoesThroughTheSameSteps() = runComposeUiTest {
        val settings = settings(modeChosen = false)
        val setup = SetupState(settings, offersModes = true, showSplash = false)
        launchTablet(setup)

        click(UiTags.modeCard(AppMode.REMOTE))
        click(UiTags.MODE_CONTINUE)
        click(UiTags.CONNECT_SKIP)
        click(UiTags.STATUS_CONTINUE)

        assertNull(setup.step(AppMode.REMOTE))
    }

    private fun ComposeUiTest.launchTablet(setup: SetupState) = showScreen {
        setup.step(AppMode.REMOTE)?.let { step ->
            SetupScreens(
                step = step,
                setup = setup,
                status = StatusUiState.Error("Server not reachable."),
                appVersion = "1.0",
                twoPane = true,
                onModeChosen = {},
                onConnected = {},
                onRecheck = {},
                onOpenSettings = {},
            )
        }
    }

    private companion object {
        /** Longer than the splash's whole animation. */
        const val SPLASH_MS = 6_000L
    }
}
