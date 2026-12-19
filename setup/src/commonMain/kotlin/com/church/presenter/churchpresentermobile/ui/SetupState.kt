package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.supportsStandalone

/** A full-screen step between opening the app and its first tab. */
enum class SetupStep { SPLASH, MODE_PICKER, STATUS, CONNECT_SETUP }

/**
 * Whether opening the app plays the splash. False only in tests of what comes after it, which would
 * otherwise draw its whole animation every time.
 */
val LocalSplashShown = staticCompositionLocalOf { true }

/**
 * Which step of setup is on screen, and what follows it.
 *
 * A first launch goes splash, mode picker, connect setup, status check. Later ones go from the
 * splash to the status check, and standalone and calendar, which have no desktop, to the app.
 *
 * @param offersModes Whether this device can present by itself, so there is a mode to choose.
 */
@Stable
class SetupState(
    internal val settings: AppSettings,
    private val offersModes: Boolean,
    showSplash: Boolean = true,
) {
    private var queued by mutableStateOf<SetupStep?>(SetupStep.SPLASH)

    init {
        if (!showSplash) splashDone()
    }

    /** Whether connect setup is waiting or on screen, so it handles a scanned code itself. */
    val isConnecting: Boolean get() = queued == SetupStep.CONNECT_SETUP

    /**
     * The step covering the app in [mode], or null when setup is out of the way. The two steps that
     * talk to a desktop have nothing to say in the other modes, even if one was queued before a switch.
     */
    fun step(mode: AppMode): SetupStep? = when (queued) {
        SetupStep.STATUS -> queued.takeIf { mode == AppMode.REMOTE }
        SetupStep.CONNECT_SETUP -> queued.takeIf { mode == AppMode.REMOTE && !settings.isConnectSetupDone }
        else -> queued
    }

    /** Asks for the desktop's address again: settings were saved before setup was finished. */
    fun askToConnect() {
        queued = SetupStep.CONNECT_SETUP
    }

    internal fun splashDone() {
        queued = if (offersModes && !settings.isModeChosen) SetupStep.MODE_PICKER else desktopStep()
    }

    internal fun modeChosen(mode: AppMode) {
        AppModeHolder.set(settings, mode)
        settings.isModeChosen = true
        queued = desktopStep()
    }

    /** Done or skipped. Either is remembered, and either way the desktop is checked next. */
    internal fun connectDone() {
        settings.isConnectSetupDone = true
        settings.isSetupComplete = true
        queued = SetupStep.STATUS
    }

    internal fun statusDone() {
        queued = null
    }

    private fun desktopStep(): SetupStep? = when {
        settings.appMode != AppMode.REMOTE -> null
        !settings.isConnectSetupDone -> SetupStep.CONNECT_SETUP
        else -> SetupStep.STATUS
    }
}

@Composable
fun rememberSetupState(settings: AppSettings): SetupState {
    val showSplash = LocalSplashShown.current
    return remember { SetupState(settings, supportsStandalone, showSplash) }
}
