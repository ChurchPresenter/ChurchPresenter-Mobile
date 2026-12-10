package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.model.SlideDeck
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Where a slideshow is: not running, turning over, or holding on one picture. */
enum class SlideshowState { STOPPED, PLAYING, PAUSED }

/**
 * Turns the photos over on a timer, round and round — the loop before a service.
 *
 * It only ever moves the deck it put up. Opening anything else replaces that deck,
 * which ends the show, so the operator takes over just by choosing what is next.
 * Stepping by hand restarts the wait, so a picture chosen that way gets its full time.
 */
class Slideshow(
    private val engine: StandaloneEngine,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(SlideshowState.STOPPED)
    val state: StateFlow<SlideshowState> = _state.asStateFlow()

    private var job: Job? = null
    private var deck: SlideDeck? = null
    private var seconds = 0

    /** Puts [urls] up in order from the first, each for [secondsEach]. */
    fun start(urls: List<String>, secondsEach: Int) {
        if (urls.isEmpty()) return
        job?.cancel()
        seconds = secondsEach
        val show = SlideDeckBuilder.fromPhotos(urls)
        engine.setDeck(show)
        // Nothing was taken: the engine is not presenting from this phone.
        if (engine.deck.value !== show) return
        deck = show
        play()
    }

    fun pause() {
        if (_state.value != SlideshowState.PLAYING) return
        job?.cancel()
        _state.value = SlideshowState.PAUSED
    }

    fun resume() {
        if (_state.value == SlideshowState.PAUSED) play()
    }

    /** Changes the time per picture, from the one now showing. */
    fun setSeconds(secondsEach: Int) {
        seconds = secondsEach
        if (_state.value == SlideshowState.PLAYING) play()
    }

    /** Ends the show, leaving whatever picture is up where it is. */
    fun stop() {
        job?.cancel()
        deck = null
        _state.value = SlideshowState.STOPPED
    }

    private fun play() {
        val show = deck ?: return
        job?.cancel()
        _state.value = SlideshowState.PLAYING
        job = scope.launch {
            combine(engine.deck, engine.index) { current, index -> current to index }
                .collectLatest { (current, index) ->
                    if (current !== show) {
                        stop()
                    } else {
                        delay(seconds * MILLIS)
                        engine.showSlide((index + 1) % show.slides.size)
                    }
                }
        }
    }
}

private const val MILLIS = 1000L

/** The times per picture on offer, and the one used until another is chosen. */
val SLIDESHOW_SECONDS = listOf(5, 10, 30)
const val DEFAULT_SLIDESHOW_SECONDS = 10
