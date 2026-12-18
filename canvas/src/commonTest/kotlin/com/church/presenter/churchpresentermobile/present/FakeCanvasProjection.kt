package com.church.presenter.churchpresentermobile.present

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A screen the canvas can be put on, following the [CanvasProjection] rules: a
 * take-over puts the page up, a refresh replaces it only while it is still showing.
 *
 * The app's real projectors (`CanvasProjector`, `RemoteCanvasProjector`) are tested
 * against their engines in :composeApp; this stands in for them here, so the canvas's
 * own tests need no output engine.
 */
internal class FakeCanvasProjection(
    override val asksFirst: Boolean = false,
    /** What [show] answers when it would otherwise put the page up; SHOWN unless a test says otherwise. */
    var answer: CanvasShowResult = CanvasShowResult.SHOWN,
) : CanvasProjection {

    /** One frame handed to [show]. */
    data class Frame(val png: ByteArray, val paper: String, val title: String, val takeOver: Boolean)

    private val _showing = MutableStateFlow(false)
    override val showing: StateFlow<Boolean> = _showing

    /** Every frame handed to [show], shown or not, oldest first. */
    val frames = mutableListOf<Frame>()

    /** The frame on screen, null while the canvas is not showing. */
    var onScreen: Frame? = null
        private set

    var stops = 0
        private set

    override suspend fun show(png: ByteArray, paper: String, title: String, takeOver: Boolean): CanvasShowResult {
        val frame = Frame(png, paper, title, takeOver)
        frames += frame
        if (!takeOver && !_showing.value) return CanvasShowResult.NOT_SHOWING
        if (answer != CanvasShowResult.SHOWN) return answer
        onScreen = frame
        _showing.value = true
        return CanvasShowResult.SHOWN
    }

    override suspend fun stop() {
        stops++
        takeAway()
    }

    /** Something else takes the screen, as another slide going up would. */
    fun takeAway() {
        onScreen = null
        _showing.value = false
    }
}
