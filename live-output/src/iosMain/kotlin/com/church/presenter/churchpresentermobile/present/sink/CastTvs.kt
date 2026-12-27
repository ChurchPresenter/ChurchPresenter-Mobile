package com.church.presenter.churchpresentermobile.present.sink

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
