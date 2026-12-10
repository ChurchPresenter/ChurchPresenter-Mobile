package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.present.AudioOutput
import com.church.presenter.churchpresentermobile.present.MusicLibrary
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.Track
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class MusicState { STOPPED, PLAYING, PAUSED }

/**
 * Plays the playlist round and round, on its own: the pictures keep their own time.
 *
 * It fades out when a song or verse goes up, since that is the service starting.
 */
class MusicViewModel(
    private val library: MusicLibrary,
    private val output: AudioOutput,
    private val presenter: StandaloneEngine?,
    private val settings: AppSettings? = null,
) : ViewModel() {

    val tracks: StateFlow<List<Track>> = library.tracks

    private val _state = MutableStateFlow(MusicState.STOPPED)
    val state: StateFlow<MusicState> = _state.asStateFlow()

    private val _current = MutableStateFlow<Track?>(null)
    val current: StateFlow<Track?> = _current.asStateFlow()

    private val _volume = MutableStateFlow((settings?.musicVolume ?: FULL) / FULL.toFloat())
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private var watcher: Job? = null

    fun addFiles(files: List<PickedMediaFile>) {
        viewModelScope.launch { files.forEach { library.add(it) } }
    }

    fun remove(track: Track) {
        if (_current.value == track) stop()
        library.remove(track)
    }

    /** Starts at [track], or at the top of the list. */
    fun play(track: Track? = null) {
        output.setVolume(_volume.value)
        startAt(tracks.value.indexOf(track).coerceAtLeast(0))
        if (_state.value != MusicState.PLAYING) return
        watcher?.cancel()
        watcher = presenter?.let { engine ->
            // Only what goes up from now on: starting music with a verse already showing is deliberate.
            val showing = engine.currentSlide.value
            viewModelScope.launch {
                engine.currentSlide.first { it.isWords() && (it.body != showing.body || it.kind != showing.kind) }
                fadeOut()
            }
        }
    }

    fun togglePause() {
        when (_state.value) {
            MusicState.PLAYING -> {
                output.pause()
                _state.value = MusicState.PAUSED
            }
            MusicState.PAUSED -> {
                output.resume()
                _state.value = MusicState.PLAYING
            }
            MusicState.STOPPED -> play()
        }
    }

    fun stop() {
        watcher?.cancel()
        output.stop()
        _current.value = null
        _state.value = MusicState.STOPPED
    }

    fun setVolume(level: Float) {
        _volume.value = level
        settings?.musicVolume = (level * FULL).toInt()
        output.setVolume(level)
    }

    override fun onCleared() {
        output.stop()
    }

    /** Plays from [index], stepping past files that will not play and giving up if none will. */
    private fun startAt(index: Int) {
        val list = tracks.value
        for (step in list.indices) {
            val at = (index + step) % list.size
            if (output.play(library.pathOf(list[at])) { startAt(at + 1) }) {
                _current.value = list[at]
                _state.value = MusicState.PLAYING
                return
            }
        }
        stop()
    }

    private suspend fun fadeOut() {
        for (step in FADE_STEPS - 1 downTo 0) {
            output.setVolume(_volume.value * step / FADE_STEPS)
            delay(FADE_STEP_MS)
        }
        stop()
    }
}

private fun Slide.isWords(): Boolean =
    (kind == SlideKind.SONG || kind == SlideKind.BIBLE) && !isBlank && isLive && body.isNotBlank()

private const val FULL = 100
private const val FADE_STEPS = 20
private const val FADE_STEP_MS = 100L
