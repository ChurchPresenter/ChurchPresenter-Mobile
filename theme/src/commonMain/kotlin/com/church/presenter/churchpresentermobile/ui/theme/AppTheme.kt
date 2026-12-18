package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// ── Light palette ─────────────────────────────────────────────────────────────

private val md_light_secondary = Color(0xFF7B6F52)
private val md_light_onSecondary = Color(0xFFFFFFFF)
private val md_light_secondaryContainer = Color(0xFFEED9AD)
private val md_light_onSecondaryContainer = Color(0xFF271904)
private val md_light_tertiary = Color(0xFF5E5C71)
private val md_light_onTertiary = Color(0xFFFFFFFF)
private val md_light_tertiaryContainer = Color(0xFFE4DFF9)
private val md_light_onTertiaryContainer = Color(0xFF1B192B)
private val md_light_onError = Color(0xFFFFFFFF)
private val md_light_errorContainer = Color(0xFFFFDAD6)
private val md_light_onErrorContainer = Color(0xFF410002)
private val md_light_inverseSurface = Color(0xFF2F3033)
private val md_light_inverseOnSurface = Color(0xFFF1F0F4)
private val md_light_inversePrimary = Color(0xFF9EC3F5)

// ── Dark palette ──────────────────────────────────────────────────────────────

private val md_dark_secondary = Color(0xFFD4BC8A)
private val md_dark_onSecondary = Color(0xFF3E2E15)
private val md_dark_secondaryContainer = Color(0xFF59432A)
private val md_dark_onSecondaryContainer = Color(0xFFEED9AD)
private val md_dark_tertiary = Color(0xFFC8C3DD)
private val md_dark_onTertiary = Color(0xFF302E42)
private val md_dark_tertiaryContainer = Color(0xFF474459)
private val md_dark_onTertiaryContainer = Color(0xFFE4DFF9)
private val md_dark_onError = Color(0xFF09090B)
private val md_dark_errorContainer = Color(0xFF93000A)
private val md_dark_onErrorContainer = Color(0xFFFFDAD6)
private val md_dark_inverseSurface = Color(0xFFE2E2E6)
private val md_dark_inverseOnSurface = Color(0xFF2F3033)
private val md_dark_inversePrimary = Color(0xFF3D5A80)

// ── Color schemes ────────────────────────────────────────────────────────────

// Design-token-aligned overrides so Material components (TextField, Snackbar,
// TopAppBar, etc.) inherit the redesign palette even before a screen is migrated
// to LocalAppColors.
/**
 * Material's own scheme for each mode.
 *
 * `internal` rather than `private` so the module's tests can check the two are
 * coherent — screens mix these with [LocalAppColors], and a light Material
 * scheme under a dark [AppTheme] puts white cards on a near-black background.
 */
internal val LightColorScheme = lightColorScheme(
    primary = Color(0xFF107636),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF18181B),
    background = Color(0xFFF5F5F3),
    onBackground = Color(0xFF18181B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF0F0EE),
    onSurfaceVariant = Color(0xFF3F3F46),
    outline = Color(0xFF898994),
    outlineVariant = Color(0xFFEBEBEB),
    error = Color(0xFFD91313),
    secondary = md_light_secondary,
    onSecondary = md_light_onSecondary,
    secondaryContainer = md_light_secondaryContainer,
    onSecondaryContainer = md_light_onSecondaryContainer,
    tertiary = md_light_tertiary,
    onTertiary = md_light_onTertiary,
    tertiaryContainer = md_light_tertiaryContainer,
    onTertiaryContainer = md_light_onTertiaryContainer,
    onError = md_light_onError,
    errorContainer = md_light_errorContainer,
    onErrorContainer = md_light_onErrorContainer,
    inverseSurface = md_light_inverseSurface,
    inverseOnSurface = md_light_inverseOnSurface,
    inversePrimary = md_light_inversePrimary,
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF86EFAC),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF1A1A22),
    onPrimaryContainer = Color(0xFFFAFAFA),
    background = Color(0xFF0E0E17),
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF1A1A22),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF1A1A22),
    onSurfaceVariant = Color(0xFFD4D4D8),
    outline = Color(0xFF6B6B76),
    outlineVariant = Color(0xFF2B2B33),
    error = Color(0xFFEF4444),
    secondary = md_dark_secondary,
    onSecondary = md_dark_onSecondary,
    secondaryContainer = md_dark_secondaryContainer,
    onSecondaryContainer = md_dark_onSecondaryContainer,
    tertiary = md_dark_tertiary,
    onTertiary = md_dark_onTertiary,
    tertiaryContainer = md_dark_tertiaryContainer,
    onTertiaryContainer = md_dark_onTertiaryContainer,
    onError = md_dark_onError,
    errorContainer = md_dark_errorContainer,
    onErrorContainer = md_dark_onErrorContainer,
    inverseSurface = md_dark_inverseSurface,
    inverseOnSurface = md_dark_inverseOnSurface,
    inversePrimary = md_dark_inversePrimary,
)

// ── Theme entry point ─────────────────────────────────────────────────────────

/**
 * Root theme composable for the Church Presenter app.
 *
 * Provides the design tokens read through the [AppTheme] object (colors, type,
 * elevation) and Material's matching scheme, so a Material component that is
 * not yet restyled still draws from the same palette.
 *
 * @param themeMode The user's preferred color scheme; [ThemeMode.SYSTEM] follows the device.
 * @param content The composable content to be themed.
 */
@Composable
fun AppTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    CompositionLocalProvider(
        LocalAppColors provides appColorsFor(useDark),
        LocalAppTypography provides DefaultAppTypography,
        LocalAppElevation provides appElevationFor(useDark),
    ) {
        MaterialTheme(
            colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
            typography = DefaultAppTypography.toMaterial(),
            content = content,
        )
    }
}

/**
 * The one way a composable reads a design value.
 *
 * Colors, corner radii, type, spacing, component sizes and elevation all come
 * from here. A screen never writes its own `Color(0x…)`, `RoundedCornerShape(n.dp)`,
 * `fontSize = n.sp` or a spacing `n.dp`: if the value it needs is missing, it is
 * added to the theme first, light and dark.
 */
object AppTheme {
    /** The palette for the current light or dark mode. */
    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalAppColors.current

    /** The type scale. */
    val typography: AppTypography
        @Composable @ReadOnlyComposable
        get() = LocalAppTypography.current

    /** Shadow elevations, and the dark-mode hairline; use with `Modifier.shadow`. */
    val elevation: AppElevation
        @Composable @ReadOnlyComposable
        get() = LocalAppElevation.current

    /** Corner radii, as [androidx.compose.ui.unit.Dp]. */
    val radius: AppRadius get() = AppRadius

    /** Corner radii as ready shapes, plus `full` and `sheet`. */
    val shapes: AppShapes get() = AppShapes

    /** Gaps, padding and margins. */
    val spacing: AppSpacing get() = AppSpacing

    /** Fixed component sizes: touch target, button, field, FAB, tab bar… */
    val sizes: AppSizes get() = AppSizes
}
