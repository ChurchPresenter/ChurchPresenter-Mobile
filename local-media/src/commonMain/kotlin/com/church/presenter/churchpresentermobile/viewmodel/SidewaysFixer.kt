package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.canStandUp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Makes upright videos ones that every TV plays the right way up, one at a time.
 *
 * @param onFailure told why when a video could not be made so; the video stays as it was.
 */
internal class SidewaysFixer(
    private val library: VideoLibrary,
    private val transport: VideoTransport,
    private val engine: StandaloneEngine,
    private val onFailure: (String) -> Unit,
) {
    private val _progress = MutableStateFlow<Float?>(null)

    /** 0..1 while a video is being fixed, null otherwise. */
    val progress: StateFlow<Float?> = _progress.asStateFlow()

    /** [video] fixed, or as it came when it needs nothing, another is being fixed, or it failed. */
    suspend fun fixed(video: LocalVideo): LocalVideo {
        if (_progress.value != null || !library.canStandUp(video)) return video
        _progress.value = 0f
        return try {
            library.standUp(video.id) { _progress.value = it }
                .onFailure { onFailure("Could not fix the video: ${it.message}") }
                .getOrDefault(video)
        } finally {
            _progress.value = null
        }
    }

    /** Fixes the video in the player and hands the new one to [select], off the hall screen. */
    suspend fun fixLoaded(select: (LocalVideo) -> Unit) {
        val video = transport.state.value.video ?: return
        val wide = fixed(video)
        // The operator may have opened another video meanwhile; that one stays.
        if (wide == video || transport.state.value.video?.id != video.id) return
        if (showsLoadedVideo(engine.currentSlide.value, transport.state.value)) engine.clear()
        select(wide)
    }
}
