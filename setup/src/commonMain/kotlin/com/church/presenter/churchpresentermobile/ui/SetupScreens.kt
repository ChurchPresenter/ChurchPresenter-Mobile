package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState

/**
 * Draws [step] full screen, and moves [setup] on when the operator finishes it.
 *
 * @param status What the last check of the desktop found.
 * @param appVersion This app's version, shown beside the desktop's.
 * @param onModeChosen The mode has been saved.
 * @param onConnected An address was applied, so whatever reads the desktop should start again.
 * @param onRecheck Check the desktop again.
 * @param onOpenSettings The operator left the status check for Settings.
 */
@Composable
fun SetupScreens(
    step: SetupStep,
    setup: SetupState,
    status: StatusUiState,
    appVersion: String,
    twoPane: Boolean,
    onModeChosen: (AppMode) -> Unit,
    onConnected: () -> Unit,
    onRecheck: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    when (step) {
        SetupStep.SPLASH -> SplashScreen(onComplete = setup::splashDone, twoPane = twoPane)
        SetupStep.MODE_PICKER -> ModePickerScreen(
            initialMode = setup.settings.appMode,
            twoPane = twoPane,
            onModeChosen = { mode ->
                setup.modeChosen(mode)
                onModeChosen(mode)
            },
        )
        SetupStep.STATUS -> StatusScreen(
            state = status,
            appVersion = appVersion,
            onRetry = onRecheck,
            onContinue = setup::statusDone,
            onOpenSettings = {
                setup.statusDone()
                onOpenSettings()
            },
            twoPane = twoPane,
        )
        SetupStep.CONNECT_SETUP -> ConnectSetupScreen(
            appSettings = setup.settings,
            onDone = {
                setup.connectDone()
                onConnected()
            },
            onSkip = setup::connectDone,
        )
    }
}
