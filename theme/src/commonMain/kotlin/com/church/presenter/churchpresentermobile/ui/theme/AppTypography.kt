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
 * buttons grow taller, and nothing may clip. Sizes are even — 12, 14, 16, 18 and
 * 22, with 24, 30 and 36 for display — and weights are 400, 500, 600 and 700.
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
    /** The largest headline: a tablet hero title, the TV's title. */
    val displayLarge: TextStyle,
    /** A large headline: the phone's start screen title, a TV heading. */
    val displayMedium: TextStyle,
    /** A small headline: a tablet screen's title, a big count. */
    val displaySmall: TextStyle,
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
    // The weights the boards set on a base style. Each is its base at another weight,
    // named base + weight; read one instead of copying a fontWeight onto the base.
    /** [bodyLarge] at 500: list row title, settings toggle row, sheet action, nav rail item. */
    val bodyLargeMedium: TextStyle,
    /** [bodyLarge] at 600: upload title, the date picker's month and year. */
    val bodyLargeSemiBold: TextStyle,
    /** [bodyLarge] at 700: the selected nav rail item. */
    val bodyLargeBold: TextStyle,
    /** [bodyMedium] at 500: a toast's action. */
    val bodyMediumMedium: TextStyle,
    /** [bodyMedium] at 600: tab label, segment label, live bar title, today in the date picker. */
    val bodyMediumSemiBold: TextStyle,
    /** [bodyMedium] at 700: the picked day in the date picker. */
    val bodyMediumBold: TextStyle,
    /** [labelLarge] at 400: a menu line that is not the selected one, a list group's header. */
    val labelLargeRegular: TextStyle,
    /** [labelLarge] at 500: a key–value row's value. */
    val labelLargeMedium: TextStyle,
    /** [labelMedium] at 700: the percent inside a progress ring. */
    val labelMediumBold: TextStyle,
    /** [labelSmall] at 700: tag, number pill, LIVE / BLANK chip, the slider's value bubble. */
    val labelSmallBold: TextStyle,
    /** [titleSmall] at 600: a stepper's value. */
    val titleSmallSemiBold: TextStyle,
    /** [overline] spaced 0.04em instead of 0.08em: a tag, set in capitals by the caller. */
    val overlineSpacing04: TextStyle,
    /** [overline] with no letter spacing: the count in a badge, which is numbers only. */
    val overlineSpacing00: TextStyle,
)

private val AppFontFamily: FontFamily = FontFamily.SansSerif

private fun style(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = AppFontFamily,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)

private val Overline = style(size = 12, lineHeight = 16, weight = FontWeight.Bold).copy(letterSpacing = 0.08.em)
private val TitleSmall = style(size = 16, lineHeight = 24, weight = FontWeight.Bold)
private val BodyLarge = style(size = 16, lineHeight = 24, weight = FontWeight.Normal)
private val BodyMedium = style(size = 14, lineHeight = 20, weight = FontWeight.Normal)
private val LabelLarge = style(size = 14, lineHeight = 20, weight = FontWeight.SemiBold)
private val LabelMedium = style(size = 14, lineHeight = 20, weight = FontWeight.SemiBold)
private val LabelSmall = style(size = 12, lineHeight = 16, weight = FontWeight.SemiBold)
private val Caption = style(size = 12, lineHeight = 16, weight = FontWeight.Normal)

internal val DefaultAppTypography = AppTypography(
    displayLarge = style(size = 36, lineHeight = 44, weight = FontWeight.Bold),
    displayMedium = style(size = 30, lineHeight = 36, weight = FontWeight.Bold),
    displaySmall = style(size = 24, lineHeight = 32, weight = FontWeight.Bold),
    titleLarge = style(size = 22, lineHeight = 28, weight = FontWeight.Bold),
    titleMedium = style(size = 18, lineHeight = 24, weight = FontWeight.Bold),
    titleSmall = TitleSmall,
    bodyLarge = BodyLarge,
    bodyMedium = BodyMedium,
    labelLarge = LabelLarge,
    labelMedium = LabelMedium,
    labelSmall = LabelSmall,
    caption = Caption,
    overline = Overline,
    bodyLargeMedium = BodyLarge.copy(fontWeight = FontWeight.Medium),
    bodyLargeSemiBold = BodyLarge.copy(fontWeight = FontWeight.SemiBold),
    bodyLargeBold = BodyLarge.copy(fontWeight = FontWeight.Bold),
    bodyMediumMedium = BodyMedium.copy(fontWeight = FontWeight.Medium),
    bodyMediumSemiBold = BodyMedium.copy(fontWeight = FontWeight.SemiBold),
    bodyMediumBold = BodyMedium.copy(fontWeight = FontWeight.Bold),
    labelLargeRegular = LabelLarge.copy(fontWeight = FontWeight.Normal),
    labelLargeMedium = LabelLarge.copy(fontWeight = FontWeight.Medium),
    labelMediumBold = LabelMedium.copy(fontWeight = FontWeight.Bold),
    labelSmallBold = LabelSmall.copy(fontWeight = FontWeight.Bold),
    titleSmallSemiBold = TitleSmall.copy(fontWeight = FontWeight.SemiBold),
    overlineSpacing04 = Overline.copy(letterSpacing = 0.04.em),
    overlineSpacing00 = Overline.copy(letterSpacing = 0.em),
)

/**
 * The same scale under Material's names, so Material components and the
 * remaining `MaterialTheme.typography` readers draw from it too.
 */
internal fun AppTypography.toMaterial(): Typography = Typography(
    displayLarge = displayLarge,
    displayMedium = displayMedium,
    displaySmall = displaySmall,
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
