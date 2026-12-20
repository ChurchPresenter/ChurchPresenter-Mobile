package com.church.presenter.churchpresentermobile.service

import android.graphics.Color
import android.text.Layout
import com.church.presenter.churchpresentermobile.model.AUTO_FIT_FLOOR
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideTextAlign
import com.church.presenter.churchpresentermobile.model.SlideVerticalAlign
import com.church.presenter.churchpresentermobile.model.showsReference
import com.church.presenter.churchpresentermobile.present.ScreenState

/*
 * The decisions the presenting notification's picture encodes (see
 * [buildPresentationNotification]), pulled out of the drawing and made `internal`
 * so they can be tested without a real Canvas, Bitmap or StaticLayout.
 */

/** Whether the room sees words: only live, and only when there are some. Blanked or held back it sees the backdrop. */
internal fun showsWords(state: ScreenState, words: String): Boolean = state == ScreenState.LIVE && words.isNotBlank()

/** How far down the words zone, [zoneHeight] tall, words [layoutHeight] tall start for [align]. */
internal fun wordsTop(align: SlideVerticalAlign, zoneHeight: Float, layoutHeight: Int): Float = when (align) {
    SlideVerticalAlign.TOP -> 0f
    SlideVerticalAlign.MIDDLE -> (zoneHeight - layoutHeight) / 2
    SlideVerticalAlign.BOTTOM -> zoneHeight - layoutHeight
}

/** The reference line under the words, or null where the slide has none or does not show it. */
internal fun shownReference(slide: Slide): String? =
    slide.reference?.takeIf { it.isNotBlank() && slide.showsReference() }

/**
 * Whether auto-fit shrinks words laid out [layoutHeight] tall at [size] once more:
 * only with auto-fit on, while they overflow [zoneHeight], and never below the
 * floor of their [full] size.
 */
internal fun shrinksFurther(autoFit: Boolean, layoutHeight: Int, zoneHeight: Float, size: Float, full: Float): Boolean =
    autoFit && layoutHeight > zoneHeight && size > full * AUTO_FIT_FLOOR

/** The text layout's alignment for the slide's [align]. */
internal fun alignmentOf(align: SlideTextAlign): Layout.Alignment = when (align) {
    SlideTextAlign.LEFT -> Layout.Alignment.ALIGN_NORMAL
    SlideTextAlign.CENTER -> Layout.Alignment.ALIGN_CENTER
    SlideTextAlign.RIGHT -> Layout.Alignment.ALIGN_OPPOSITE
}

/** [hex] as a colour, or [fallback] where it is not one. */
internal fun parseColor(hex: String, fallback: Int): Int =
    runCatching { Color.parseColor(hex) }.getOrDefault(fallback)
