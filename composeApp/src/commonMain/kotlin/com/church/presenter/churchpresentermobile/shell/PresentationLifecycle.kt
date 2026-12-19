package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.church.presenter.churchpresentermobile.library.PlayLogRepository
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.present.PlayRecorder
import com.church.presenter.churchpresentermobile.present.PresentationKeepAlive
import com.church.presenter.churchpresentermobile.present.reportNowShowing
import com.church.presenter.churchpresentermobile.present.runVideoClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Runs [presentation] for as long as the app is open, and follows [mode] with its outputs. */
@Composable
internal fun PresentationLifecycle(presentation: Presentation, playLog: PlayLogRepository, mode: AppMode) {
    val engine = presentation.engine
    val outputs = presentation.outputs

    LaunchedEffect(presentation) { presentation.photos.restore(Dispatchers.Default) }
    LaunchedEffect(presentation) { runVideoClock(presentation.videoTransport, engine::refreshVideo) }
    // Counts a song or verse only while it is on an attached screen, so a rehearsal with nothing
    // plugged in never reaches the report.
    LaunchedEffect(presentation, playLog) {
        PlayRecorder(engine.currentSlide, outputs.statuses, playLog).run()
    }
    // The notification follows the engine rather than whoever changed the slide.
    LaunchedEffect(presentation) { reportNowShowing(engine, PresentationKeepAlive::show) }

    // Before the effect that attaches them.
    LaunchedEffect(presentation) {
        presentation.registerOutputs()
        // A display can appear seconds after attach, or vanish mid-service.
        outputs.all().forEach { output ->
            launch { output.status.collect { outputs.refreshStatuses() } }
        }
    }
    // Never attached in remote mode: no presentation window opens behind the operator's back.
    LaunchedEffect(mode) { presentation.attachOutputsFor(mode) }
}
