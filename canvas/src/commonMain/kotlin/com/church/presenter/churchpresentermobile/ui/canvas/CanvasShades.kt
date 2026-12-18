// The colors of what is drawn on the page, which the operator picks and which are projected as
// they are: page content, not the app's chrome, so they are not theme tokens.
@file:Suppress("ThemeTokensOnly")

package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.graphics.Color

/**
 * The colors people draw with: the inks, highlighters, shape fills and sticky notes, and the
 * picker's wheel, plus the few fixed colors drawn with them (a note's ink, a swatch's edge, a
 * handle's white). The Tailwind shades the design is specified in, the same on either board;
 * which ink takes which shade on which board is [inkColor]'s.
 */
internal object CanvasShades {
    val zinc900: Color = Color(0xFF18181B)
    val white: Color = Color(0xFFFFFFFF)
    val red500: Color = Color(0xFFEF4444)
    val amber500: Color = Color(0xFFF59E0B)
    val amber600: Color = Color(0xFFD97706)
    val sky400: Color = Color(0xFF38BDF8)
    val sky600: Color = Color(0xFF0284C7)
    val violet400: Color = Color(0xFFA78BFA)
    val zinc50: Color = Color(0xFFFAFAFA)
    val green300: Color = Color(0xFF86EFAC)
    val green600: Color = Color(0xFF16A34A)
    val yellow300: Color = Color(0xFFFDE047)
    val sky300: Color = Color(0xFF7DD3FC)
    val pink300: Color = Color(0xFFF9A8D4)
    val orange300: Color = Color(0xFFFDBA74)
    val amber200: Color = Color(0xFFFDE68A)
    val red300: Color = Color(0xFFFCA5A5)
    val green200: Color = Color(0xFFBBF7D0)
    val sky200: Color = Color(0xFFBAE6FD)
    val pink200: Color = Color(0xFFFBCFE8)
    val orange200: Color = Color(0xFFFED7AA)
    val purple200: Color = Color(0xFFE9D5FF)
    val orange500: Color = Color(0xFFF97316)
    val orange600: Color = Color(0xFFEA580C)
    val teal300: Color = Color(0xFF5EEAD4)
    val teal400: Color = Color(0xFF2DD4BF)
    val teal600: Color = Color(0xFF0D9488)
    val indigo300: Color = Color(0xFFA5B4FC)
    val rose300: Color = Color(0xFFFDA4AF)
    val violet300: Color = Color(0xFFC4B5FD)
    val zinc300: Color = Color(0xFFD4D4D8)
    val gray400: Color = Color(0xFF9CA3AF)
    val gray500: Color = Color(0xFF6B7280)
    val yellow400: Color = Color(0xFFFACC15)
    val yellow600: Color = Color(0xFFCA8A04)
    val purple500: Color = Color(0xFFA855F7)
    val purple600: Color = Color(0xFF9333EA)
    val blue500: Color = Color(0xFF3B82F6)
    val blue600: Color = Color(0xFF2563EB)
    val pink400: Color = Color(0xFFF472B6)
    val pink600: Color = Color(0xFFDB2777)
    val lime300: Color = Color(0xFFBEF264)
    val purple300: Color = Color(0xFFD8B4FE)

    /* Brown has no Tailwind shade: a warm mid-brown, and a lift and a drop of it. */
    val brownSwatch: Color = Color(0xFFA0672F)
    val brownLight: Color = Color(0xFFC08A55)
    val brownDark: Color = Color(0xFF8B5A2B)

    /** Sticky-note text: a dark brown that reads on every note color, in either theme. */
    val stickyInk: Color = Color(0xFF4A3410)

    /** Near-black words on a light fill; white is the other choice ([white]). */
    val textOnLight: Color = Color(0xFF18181B)

    /** The edge round the picker wheel's white dot. */
    val pickerDotEdge: Color = Color(0x40000000)

    /** The faint edge that keeps a white swatch visible on a white panel. */
    val swatchEdge: Color = Color(0x26000000)

    /** Behind highlighted typed text: the highlighter's yellow ([yellow300]), soft enough to read through. */
    val textHighlight: Color = Color(0x66FDE047)

    /** The picker wheel's spectrum — the design's conic gradient, red at the top and round clockwise. */
    val spectrum: List<Color> = listOf(
        Color(0xFFEF4444),
        Color(0xFFFACC15),
        Color(0xFF22C55E),
        Color(0xFF38BDF8),
        Color(0xFFA855F7),
        Color(0xFFEF4444),
    )

    /** The page itself on the dark board: what the eraser paints with, and what a projected frame is framed by. */
    val paperDark: Color = Color(0xFF1B1D26)

    /** The page itself on the light board. */
    val paperLight: Color = Color(0xFFFFFFFF)

    /** The striped card a picture shows while it has no pixels, on the dark board: its two bands. */
    val pictureStripeDark: Color = Color(0xFF262A36)
    val pictureStripeAltDark: Color = Color(0xFF20232E)

    /** The same card on the light board. */
    val pictureStripeLight: Color = Color(0xFFE9ECF1)
    val pictureStripeAltLight: Color = Color(0xFFF2F4F7)
}
