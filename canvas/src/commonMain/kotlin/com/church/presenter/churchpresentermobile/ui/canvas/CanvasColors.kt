package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.church.presenter.churchpresentermobile.model.CanvasInk
import com.church.presenter.churchpresentermobile.model.HighlightColor
import com.church.presenter.churchpresentermobile.model.ShapeFill
import com.church.presenter.churchpresentermobile.model.StickyColor
import com.church.presenter.churchpresentermobile.ui.standalone.parseHexColorOrNull

/** The page itself, on the dark board or the light one. */
internal fun paperColor(isDark: Boolean): Color = if (isDark) CanvasShades.paperDark else CanvasShades.paperLight

/** The two bands of the card a picture shows while it has no pixels. */
internal fun pictureStripes(isDark: Boolean): Pair<Color, Color> =
    if (isDark) {
        CanvasShades.pictureStripeDark to CanvasShades.pictureStripeAltDark
    } else {
        CanvasShades.pictureStripeLight to CanvasShades.pictureStripeAltLight
    }

/**
 * The color [ink] is drawn in on the dark board, or the light one.
 *
 * Contrast ink is white on the dark board and black on the light one; the bright
 * inks drop a shade on white so a thin stroke of them still reads.
 */
internal fun inkColor(ink: CanvasInk, isDark: Boolean): Color = when (ink) {
    CanvasInk.CONTRAST -> if (isDark) CanvasShades.zinc50 else CanvasShades.zinc900
    CanvasInk.INVERSE -> if (isDark) CanvasShades.zinc900 else CanvasShades.white
    CanvasInk.RED -> CanvasShades.red500
    CanvasInk.AMBER -> if (isDark) CanvasShades.amber500 else CanvasShades.amber600
    CanvasInk.GREEN -> if (isDark) CanvasShades.green300 else CanvasShades.green600
    CanvasInk.SKY -> if (isDark) CanvasShades.sky400 else CanvasShades.sky600
    CanvasInk.VIOLET -> CanvasShades.violet400
    CanvasInk.ORANGE -> if (isDark) CanvasShades.orange500 else CanvasShades.orange600
    CanvasInk.TEAL -> if (isDark) CanvasShades.teal400 else CanvasShades.teal600
    CanvasInk.BLUE -> if (isDark) CanvasShades.blue500 else CanvasShades.blue600
    CanvasInk.PINK -> if (isDark) CanvasShades.pink400 else CanvasShades.pink600
    CanvasInk.BROWN -> if (isDark) CanvasShades.brownLight else CanvasShades.brownDark
    CanvasInk.GRAY -> if (isDark) CanvasShades.gray400 else CanvasShades.gray500
    CanvasInk.YELLOW -> if (isDark) CanvasShades.yellow400 else CanvasShades.yellow600
    CanvasInk.PURPLE -> if (isDark) CanvasShades.purple500 else CanvasShades.purple600
}

/** [ink] on this board, unless the operator mixed a [custom] color, which wins. */
internal fun inkColor(ink: CanvasInk, custom: String?, isDark: Boolean): Color =
    custom?.let(::parseHexColorOrNull) ?: inkColor(ink, isDark)

/** The color a swatch for [ink] shows — the pure color, whichever board it will land on. */
internal fun inkSwatch(ink: CanvasInk, isDark: Boolean): Color = when (ink) {
    CanvasInk.CONTRAST -> if (isDark) CanvasShades.zinc50 else CanvasShades.zinc900
    CanvasInk.INVERSE -> if (isDark) CanvasShades.zinc900 else CanvasShades.zinc50
    CanvasInk.RED -> CanvasShades.red500
    CanvasInk.AMBER -> CanvasShades.amber500
    CanvasInk.GREEN -> CanvasShades.green300
    CanvasInk.SKY -> CanvasShades.sky400
    CanvasInk.VIOLET -> CanvasShades.violet400
    CanvasInk.ORANGE -> CanvasShades.orange500
    CanvasInk.TEAL -> CanvasShades.teal400
    CanvasInk.BLUE -> CanvasShades.blue500
    CanvasInk.PINK -> CanvasShades.pink400
    CanvasInk.BROWN -> CanvasShades.brownSwatch
    CanvasInk.GRAY -> CanvasShades.gray400
    CanvasInk.YELLOW -> CanvasShades.yellow400
    CanvasInk.PURPLE -> CanvasShades.purple500
}

internal fun highlightColor(color: HighlightColor): Color = when (color) {
    HighlightColor.YELLOW -> CanvasShades.yellow300
    HighlightColor.GREEN -> CanvasShades.green300
    HighlightColor.SKY -> CanvasShades.sky300
    HighlightColor.PINK -> CanvasShades.pink300
    HighlightColor.ORANGE -> CanvasShades.orange300
    HighlightColor.LIME -> CanvasShades.lime300
    HighlightColor.TEAL -> CanvasShades.teal300
    HighlightColor.PURPLE -> CanvasShades.purple300
    HighlightColor.RED -> CanvasShades.rose300
    HighlightColor.BLUE -> CanvasShades.indigo300
}

/** A shape's fill swatch; [ShapeFill.NONE] has none, and is drawn as a slashed circle instead. */
internal fun shapeFillColor(fill: ShapeFill): Color = when (fill) {
    ShapeFill.NONE -> Color.Transparent
    ShapeFill.GREEN -> CanvasShades.green300
    ShapeFill.SKY -> CanvasShades.sky400
    ShapeFill.YELLOW -> CanvasShades.amber200
    ShapeFill.PINK -> CanvasShades.red300
    ShapeFill.VIOLET -> CanvasShades.violet300
    ShapeFill.ORANGE -> CanvasShades.orange300
    ShapeFill.ROSE -> CanvasShades.pink300
    ShapeFill.GRAY -> CanvasShades.zinc300
    ShapeFill.BLACK -> CanvasShades.zinc900
}

internal fun stickyColor(color: StickyColor): Color = when (color) {
    StickyColor.YELLOW -> CanvasShades.amber200
    StickyColor.GREEN -> CanvasShades.green200
    StickyColor.BLUE -> CanvasShades.sky200
    StickyColor.PINK -> CanvasShades.pink200
    StickyColor.ORANGE -> CanvasShades.orange200
    StickyColor.PURPLE -> CanvasShades.purple200
}

/**
 * Words that read on a solid [fill]: near-black or white, whichever stands out more. The
 * outline's color — what the words were drawn in over the old faint tint — would vanish
 * into a solid fill of the same family.
 */
internal fun textOn(fill: Color): Color {
    val dark = CanvasShades.textOnLight
    val light = CanvasShades.white
    return if (contrast(fill, dark) >= contrast(fill, light)) dark else light
}

/**
 * The WCAG contrast ratio between [a] and [b], 1 to 21. Chosen by ratio rather than a
 * brightness cut-off: sky blue is just under half bright, yet white on it reads at about 2:1
 * and near-black at about 10:1.
 */
private fun contrast(a: Color, b: Color): Float {
    val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (light + CONTRAST_OFFSET) / (dark + CONTRAST_OFFSET)
}

private const val CONTRAST_OFFSET = 0.05f
