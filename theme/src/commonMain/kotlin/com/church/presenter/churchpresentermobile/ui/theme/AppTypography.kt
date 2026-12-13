package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The type scale, from the design's Typography board.
 *
 * Sizes are sp, so they follow the system font size: at 200% labels wrap and
 * buttons grow taller, and nothing may clip. Weights are 400, 500, 600 and 700.
 * The color is not part of a style: pair a style with [AppColors.text],
 * [AppColors.secondary] or [AppColors.muted].
 *
 * The design names Inter, as the desktop uses. Until its font files are bundled
 * the styles use the platform sans (Roboto on Android, SF Pro on iOS), which the
 * design names as the fallback.
 *
 * Read it through [AppTheme.typography].
 */
@Immutable
data class AppTypography(
    /** Screen header title. */
    val titleLarge: TextStyle,
    /** Dialog title. */
    val titleMedium: TextStyle,
    /** Empty state title, card title. */
    val titleSmall: TextStyle,
    /** Field value, list primary text; a nav rail item is this at weight 500. */
    val bodyLarge: TextStyle,
    /** Body copy, messages, dialog text. */
    val bodyMedium: TextStyle,
    /** Button label. */
    val labelLarge: TextStyle,
    /** Field label, segment label. */
    val labelMedium: TextStyle,
    /** Tab bar label, chip. */
    val labelSmall: TextStyle,
    /** Helper and error text, subtitles, meta. */
    val caption: TextStyle,
    /** Section header only; the text is set in capitals by the caller. */
    val overline: TextStyle,
)

private val AppFontFamily: FontFamily = FontFamily.SansSerif

private fun style(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = AppFontFamily,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)

internal val DefaultAppTypography = AppTypography(
    titleLarge = style(size = 22, lineHeight = 28, weight = FontWeight.Bold),
    titleMedium = style(size = 18, lineHeight = 24, weight = FontWeight.Bold),
    titleSmall = style(size = 17, lineHeight = 24, weight = FontWeight.Bold),
    bodyLarge = style(size = 16, lineHeight = 24, weight = FontWeight.Normal),
    bodyMedium = style(size = 14, lineHeight = 20, weight = FontWeight.Normal),
    labelLarge = style(size = 15, lineHeight = 20, weight = FontWeight.SemiBold),
    labelMedium = style(size = 13, lineHeight = 18, weight = FontWeight.SemiBold),
    labelSmall = style(size = 12, lineHeight = 16, weight = FontWeight.SemiBold),
    caption = style(size = 13, lineHeight = 18, weight = FontWeight.Normal),
    overline = style(size = 11, lineHeight = 16, weight = FontWeight.Bold).copy(letterSpacing = 0.08.em),
)

/**
 * The same scale under Material's names, so Material components and the
 * remaining `MaterialTheme.typography` readers draw from it too.
 */
internal fun AppTypography.toMaterial(): Typography = Typography(
    titleLarge = titleLarge,
    titleMedium = titleMedium,
    titleSmall = titleSmall,
    bodyLarge = bodyLarge,
    bodyMedium = bodyMedium,
    bodySmall = caption,
    labelLarge = labelLarge,
    labelMedium = labelMedium,
    labelSmall = labelSmall,
)

/** The type scale in effect; read it through [AppTheme.typography]. */
val LocalAppTypography = staticCompositionLocalOf { DefaultAppTypography }
