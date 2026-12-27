package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.present.OutputSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Where Swift hands over Google's Cast library (`CastTvController.swift`) and says what the TV is doing.
 *
 * Called on the main thread only.
 */
object CastTvs {
    /** Set at launch, before any Kotlin runs; left null in a build with no Cast app ID. */
    var tv: CastTv? = null

    internal val state = MutableStateFlow<CastTvState>(CastTvState.None)

    fun connecting() {
        state.value = CastTvState.Connecting
    }

    fun connected(name: String?) {
        state.value = CastTvState.Connected(name)
    }

    fun waiting() {
        state.value = CastTvState.Waiting
    }

    fun failed(reason: String?) {
        state.value = CastTvState.Failed(reason)
    }

    fun ended() {
        state.value = CastTvState.None
    }
}

actual fun createCastSink(): OutputSink? = CastTvs.tv?.let {
    CastTvSink(it, CastTvs.state, CoroutineScope(SupervisorJob() + Dispatchers.Main))
}

actual fun chooseCastTv() {
    CastTvs.tv?.choose()
}

actual fun stopCasting() {
    CastTvs.tv?.stop()
}
