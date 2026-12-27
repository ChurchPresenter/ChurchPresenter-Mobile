package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.canStandUp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * Makes upright and upside down videos ones that every TV plays the right way up, one at a time.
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

    /** The video [fixAll] has a new file for, while the old one is still being watched. */
    private val waiting = MutableStateFlow<String?>(null)

    /**
     * Fixes every video that needs it, one after another, until it is cancelled. None is started while a
     * video is on the hall screen, and one that is being watched is not swapped until it no longer is.
     * One that fails is left for the button.
     */
    suspend fun fixAll(select: (LocalVideo) -> Unit) {
        val failed = mutableSetOf<String>()
        while (true) {
            val video = nextToFix(failed)
            _progress.value = 0f
            library.standUp(video.id, beforeSwap = { untilUnwatched(video.id) }) { _progress.value = it }
                .onSuccess { if (transport.state.value.video?.id == it.id) swapLoaded(it, select) }
                .onFailure {
                    _progress.value = null
                    failed += video.id
                }
        }
    }

    private suspend fun nextToFix(failed: Set<String>): LocalVideo =
        combine(library.videos, _progress, engine.currentSlide, transport.state) { videos, progress, slide, state ->
            videos.firstOrNull { library.canStandUp(it) && it.id !in failed }
                .takeIf { progress == null && !showsLoadedVideo(slide, state) }
        }.filterNotNull().first()

    private suspend fun untilUnwatched(id: String) {
        _progress.value = null
        waiting.value = id
        try {
            combine(waiting, engine.currentSlide, transport.state) { wanted, slide, state ->
                val watched = state.video?.id == id && (state.playing || showsLoadedVideo(slide, state))
                wanted == null || !watched
            }.first { it }
        } finally {
            waiting.value = null
        }
    }

    private fun swapLoaded(wide: LocalVideo, select: (LocalVideo) -> Unit) {
        if (showsLoadedVideo(engine.currentSlide.value, transport.state.value)) engine.clear()
        select(wide)
    }

    /** Fixes the video in the player and hands the new one to [select], off the hall screen. */
    suspend fun fixLoaded(select: (LocalVideo) -> Unit) {
        val video = transport.state.value.video ?: return
        if (waiting.value == video.id) {
            // Its new file is ready: the operator would rather have it now.
            waiting.value = null
            return
        }
        val wide = fixed(video)
        // The operator may have opened another video meanwhile; that one stays.
        if (wide == video || transport.state.value.video?.id != video.id) return
        swapLoaded(wide, select)
    }
}
