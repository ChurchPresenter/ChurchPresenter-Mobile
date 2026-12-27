package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.present.OutputSink
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val DISPLAY_NAME = "Google Cast"

/** Google's Cast library where Kotlin cannot call it: on iOS it is reached through Swift. */
interface CastTv {
    /** Opens the system's list of TVs. */
    fun choose()

    /** Ends the session and closes the page on the TV. */
    fun stop()

    /** Sends [message] on [CAST_SLIDE_CHANNEL] to the connected TV. */
    fun send(message: String)
}

/** What has become of the TV that was chosen. */
sealed interface CastTvState {
    /** None is chosen. */
    data object None : CastTvState

    data object Connecting : CastTvState

    data class Connected(val name: String?) : CastTvState

    /** The connection dropped, and Google's library is trying to get it back. */
    data object Waiting : CastTvState

    data class Failed(val reason: String?) : CastTvState
}

/** Shows slides on [tv], which opens its own copy of the display page and is sent each slide as a message. */
internal class CastTvSink(
    private val tv: CastTv,
    private val tvState: StateFlow<CastTvState>,
    private val scope: CoroutineScope,
) : OutputSink {

    override val id: String = CAST_SINK_ID

    private val _status = MutableStateFlow(idle())
    override val status: StateFlow<SinkStatus> = _status.asStateFlow()

    private val json = Json { encodeDefaults = true }
    private var watcher: Job? = null
    private var lastEnvelope: SlideEnvelope? = null

    override suspend fun attach() {
        if (watcher != null) return
        watcher = scope.launch { tvState.collect(::follow) }
    }

    override suspend fun detach() {
        val running = watcher ?: return
        watcher = null
        running.cancel()
        scope.launch { tv.stop() }
        _status.value = idle()
    }

    override fun render(envelope: SlideEnvelope) {
        lastEnvelope = envelope
        if (_status.value.isAttached) send(envelope)
    }

    private fun follow(state: CastTvState) {
        _status.value = when (state) {
            CastTvState.None -> idle()
            CastTvState.Connecting -> idle().copy(state = SinkState.ATTACHING)
            CastTvState.Waiting -> _status.value.searching(DISPLAY_NAME)
            is CastTvState.Failed -> _status.value.failed(state.reason, DISPLAY_NAME)
            is CastTvState.Connected -> SinkStatus(
                id = CAST_SINK_ID,
                displayName = state.name ?: DISPLAY_NAME,
                state = SinkState.ATTACHED,
                clientCount = 1,
            )
        }
        // A TV that has just arrived, or come back, has nothing on it yet.
        if (state is CastTvState.Connected) lastEnvelope?.let(::send)
    }

    private fun send(envelope: SlideEnvelope) {
        scope.launch { tv.send(json.encodeToString(envelope)) }
    }

    private fun idle() = SinkStatus(id = CAST_SINK_ID, displayName = DISPLAY_NAME)
}
