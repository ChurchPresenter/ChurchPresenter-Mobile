package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.foundation.border
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * How far a surface floats, from the design's Elevation board.
 *
 * Anything that sits in the layout is [Flat], with a hairline if it needs an
 * edge. Only floating things get a shadow, and at most one [Overlay] and one
 * [Modal] are on screen at a time. There is no tonal tint: every level keeps
 * its own surface color.
 */
enum class ElevationLevel {
    /** Page, cards, text fields, tab bar, nav rail, list rows, messages. */
    Flat,

    /** Selected segment; a floating button while pressed. */
    Raised,

    /** Floating buttons at rest. */
    Floating,

    /** Toast, floating live bar, menus and popovers; a floating button hovered. */
    Overlay,

    /** Dialogs, bottom sheets, color picker, upload overlay; always over the scrim. */
    Modal,
}

/** One level's shadow: CSS `0 [offsetY] [blur] black @ [alpha]`. */
@Immutable
data class ElevationShadow(val offsetY: Dp, val blur: Dp, val alpha: Float)

/**
 * The shadows for one palette.
 *
 * In dark mode a shadow barely shows on the page, so every raised surface also
 * gets a 1dp [hairline] edge, which does the separating.
 */
@Immutable
data class AppElevation(
    val raised: ElevationShadow,
    val floating: ElevationShadow,
    val overlay: ElevationShadow,
    val modal: ElevationShadow,
    /** Edge drawn on every raised surface, or null where the shadow is enough. */
    val hairline: Color?,
) {
    /** The shadow for [level]; null for [ElevationLevel.Flat]. */
    fun shadowOf(level: ElevationLevel): ElevationShadow? = when (level) {
        ElevationLevel.Flat -> null
        ElevationLevel.Raised -> raised
        ElevationLevel.Floating -> floating
        ElevationLevel.Overlay -> overlay
        ElevationLevel.Modal -> modal
    }
}

private val LightElevation = AppElevation(
    raised = ElevationShadow(offsetY = 1.dp, blur = 2.dp, alpha = 0.08f),
    floating = ElevationShadow(offsetY = 2.dp, blur = 6.dp, alpha = 0.18f),
    overlay = ElevationShadow(offsetY = 6.dp, blur = 16.dp, alpha = 0.16f),
    modal = ElevationShadow(offsetY = 12.dp, blur = 32.dp, alpha = 0.28f),
    hairline = null,
)

private val DarkElevation = AppElevation(
    raised = ElevationShadow(offsetY = 1.dp, blur = 2.dp, alpha = 0.40f),
    floating = ElevationShadow(offsetY = 2.dp, blur = 6.dp, alpha = 0.50f),
    overlay = ElevationShadow(offsetY = 6.dp, blur = 16.dp, alpha = 0.55f),
    modal = ElevationShadow(offsetY = 12.dp, blur = 32.dp, alpha = 0.60f),
    hairline = Color(0xFF2B2B33),
)

/** The shadows for the light or dark palette. */
fun appElevationFor(isDark: Boolean): AppElevation = if (isDark) DarkElevation else LightElevation

/** The shadows in effect; read them through [AppTheme.elevation]. */
val LocalAppElevation = staticCompositionLocalOf { DarkElevation }

/**
 * Draws [level]'s shadow, following [shape], and in dark mode the hairline edge.
 *
 * Pass `AppTheme.elevation` as [elevation]. Place it before the background, so
 * the shadow sits under the surface: `Modifier.elevation(...).background(...)`.
 */
fun Modifier.elevation(level: ElevationLevel, shape: Shape, elevation: AppElevation): Modifier {
    val shadow = elevation.shadowOf(level) ?: return this
    val withShadow = dropShadow(
        shape = shape,
        shadow = Shadow(
            radius = shadow.blur,
            color = Color.Black,
            offset = DpOffset(x = 0.dp, y = shadow.offsetY),
            alpha = shadow.alpha,
        ),
    )
    val hairline = elevation.hairline ?: return withShadow
    return withShadow.border(width = 1.dp, color = hairline, shape = shape)
}
