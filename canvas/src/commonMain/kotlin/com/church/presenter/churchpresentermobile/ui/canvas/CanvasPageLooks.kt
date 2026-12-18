@file:Suppress("ThemeTokensOnly")

package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.model.StickyFont

/*
 * The looks of what the page itself shows — its headings and body text, sticky notes, the words
 * in a shape, rounded corners — drawn at the page's own scale and projected as they are. They are
 * the page's look, not the app's chrome, so they keep their own values rather than the theme's
 * (ThemeTokensOnly is suppressed for this file alone). Chrome never goes here.
 */

/** The corners of a rounded shape, and of a picture with Rounded corners on. */
internal val RoundedElementShape: Shape = RoundedCornerShape(14.dp)

/** A sticky note's outline: square corners but the folded-up bottom end. */
internal val StickyShape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomEnd = 22.dp, bottomStart = 4.dp)

/** The handwriting on a sticky note, in the [font] the operator picked. */
internal fun stickyStyle(font: StickyFont) = TextStyle(
    fontSize = 19.sp,
    lineHeight = 25.6.sp,
    fontWeight = if (font == StickyFont.PLAIN) FontWeight.Medium else FontWeight.Bold,
    fontFamily = when (font) {
        StickyFont.MARKER -> FontFamily.Cursive
        StickyFont.NEAT -> FontFamily.Serif
        StickyFont.PLAIN -> FontFamily.Default
    },
)

/** The words inside a shape with no fill. */
internal val ShapeLabel =
    TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

/** The words inside a filled shape, a step smaller so they sit inside the color. */
internal val FilledShapeLabel = ShapeLabel.copy(fontSize = 22.sp)

/** A heading placed from the text styles. */
internal val PageTitleStyle = TextStyle(
    fontSize = 54.sp,
    lineHeight = 54.sp,
    fontWeight = FontWeight.ExtraBold,
    fontFamily = FontFamily.Serif,
    letterSpacing = (-0.02).em,
)

/** Body text placed from the text styles. */
internal val PageBodyStyle = TextStyle(fontSize = 22.sp, lineHeight = 33.sp, fontWeight = FontWeight.Medium)

/** A note color's swatch in the panel: a small [StickyShape], with the note's folded-up bottom end. */
internal val NoteSwatchShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomEnd = 12.dp, bottomStart = 6.dp)
