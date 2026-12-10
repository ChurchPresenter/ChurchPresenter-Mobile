package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import com.church.presenter.churchpresentermobile.model.SlideFont
import com.church.presenter.churchpresentermobile.model.SlideTextAlign
import com.church.presenter.churchpresentermobile.model.SlideVerticalAlign

/**
 * The desktop resolves the same three names to the same three alignments.
 *
 * Absolute Left/Right rather than Start/End, and deliberately so: this is the
 * one place in the app where mirroring would be wrong. The operator picked a
 * side for the words on the hall screen, and that side is a property of the
 * slide — it must not flip because the phone driving it happens to be set to
 * Arabic. Everything that is app *chrome* uses start/end and does mirror.
 */
internal fun SlideTextAlign.toTextAlign(): TextAlign = when (this) {
    SlideTextAlign.LEFT -> TextAlign.Left
    SlideTextAlign.RIGHT -> TextAlign.Right
    SlideTextAlign.CENTER -> TextAlign.Center
}

/** Absolute for the same reason [toTextAlign] is. */
internal fun SlideTextAlign.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    SlideTextAlign.LEFT -> AbsoluteAlignment.Left
    SlideTextAlign.RIGHT -> AbsoluteAlignment.Right
    SlideTextAlign.CENTER -> Alignment.CenterHorizontally
}

internal fun SlideVerticalAlign.toVerticalArrangement(): Arrangement.Vertical = when (this) {
    SlideVerticalAlign.TOP -> Arrangement.Top
    SlideVerticalAlign.BOTTOM -> Arrangement.Bottom
    SlideVerticalAlign.MIDDLE -> Arrangement.Center
}

internal fun SlideFont.toFontFamily(): FontFamily = when (this) {
    SlideFont.SERIF -> FontFamily.Serif
    SlideFont.SANS -> FontFamily.SansSerif
}
