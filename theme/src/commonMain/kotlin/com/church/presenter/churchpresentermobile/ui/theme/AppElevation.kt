package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How far a surface floats, from the design's Elevation board, as a shadow elevation:
 * `Modifier.shadow(AppTheme.elevation.level2, shape)`.
 *
 * Anything that sits in the layout is [level0], with a hairline if it needs an
 * edge. Only floating things get a shadow, and at most one [level3] and one
 * [level4] are on screen at a time. There is no tonal tint: every level keeps
 * its own surface color.
 *
 * In dark mode a shadow barely shows on the page, so every raised surface also
 * gets a 1dp [hairline] border, which does the separating.
 */
@Immutable
data class AppElevation(
    /** Flat: page, cards, text fields, tab bar, nav rail, list rows, messages. */
    val level0: Dp,
    /** Raised: selected segment; a floating button while pressed. */
    val level1: Dp,
    /** Floating: floating buttons at rest. */
    val level2: Dp,
    /** Overlay: toast, floating live bar, menus and popovers; a floating button hovered. */
    val level3: Dp,
    /** Modal: dialogs, bottom sheets, color picker, upload overlay; always over the scrim. */
    val level4: Dp,
    /** Border for every raised surface, or null where the shadow is enough. */
    val hairline: Color?,
)

private val LightElevation = AppElevation(
    level0 = 0.dp,
    level1 = 1.dp,
    level2 = 2.dp,
    level3 = 6.dp,
    level4 = 12.dp,
    hairline = null,
)

private val DarkElevation = LightElevation.copy(hairline = Color(0xFF2B2B33))

/** The elevation for the light or dark palette. */
fun appElevationFor(isDark: Boolean): AppElevation = if (isDark) DarkElevation else LightElevation

/** The elevation in effect; read it through [AppTheme.elevation]. */
val LocalAppElevation = staticCompositionLocalOf { DarkElevation }
