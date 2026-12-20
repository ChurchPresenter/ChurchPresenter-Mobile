package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.church.presenter.churchpresentermobile.library.PlayLogRepository
import com.church.presenter.churchpresentermobile.model.AppMode

/** Runs [presentation] for as long as the app is open, and follows [mode] with its outputs. */
@Composable
internal fun PresentationLifecycle(presentation: Presentation, playLog: PlayLogRepository, mode: AppMode) {
    // Registers the outputs, so it comes before the effect that attaches them.
    LaunchedEffect(presentation, playLog) { presentation.run(playLog) }
    // Never attached in remote mode: no presentation window opens behind the operator's back.
    LaunchedEffect(mode) { presentation.attachOutputsFor(mode) }
}
