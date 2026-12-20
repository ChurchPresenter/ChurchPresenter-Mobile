package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.church.presenter.churchpresentermobile.model.SLIDE_TRANSITION_MS
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideTransition

/** How far the words travel when they slide, as a fraction of the width (1/8). */
private const val SLIDE_DISTANCE_DIVISOR = 8

/** What changes the words on screen; a slide that differs only in something else does not animate. */
internal fun Slide.textKey(): List<Any?> = listOf(body, chordBody, reference, footer, kind)

/** The animation between two slides' words, in the style the operator chose. */
internal fun slideTransitionSpec(style: SlideTransition): ContentTransform {
    val spec = tween<Float>(SLIDE_TRANSITION_MS)
    val move = tween<IntOffset>(SLIDE_TRANSITION_MS)
    return when (style) {
        SlideTransition.NONE -> EnterTransition.None togetherWith ExitTransition.None
        SlideTransition.FADE -> fadeIn(spec) togetherWith fadeOut(spec)
        SlideTransition.SLIDE ->
            (slideInHorizontally(move) { it / SLIDE_DISTANCE_DIVISOR } + fadeIn(spec)) togetherWith
                (slideOutHorizontally(move) { -it / SLIDE_DISTANCE_DIVISOR } + fadeOut(spec))
    }
}
