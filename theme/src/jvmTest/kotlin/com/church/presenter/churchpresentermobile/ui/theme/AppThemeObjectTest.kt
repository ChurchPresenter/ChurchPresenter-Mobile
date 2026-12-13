package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/**
 * Tests the [AppTheme] object, the one way a composable reads a token: inside
 * [AppTheme] it hands back the palette, type and elevation of the mode chosen, and
 * the fixed scales as they are defined.
 */
@OptIn(ExperimentalTestApi::class)
class AppThemeObjectTest {

    /** What a composable sees through the [AppTheme] object. */
    private data class Read(
        val colors: AppColors,
        val typography: AppTypography,
        val elevation: AppElevation,
        val radius: AppRadius,
        val shapes: AppShapes,
        val spacing: AppSpacing,
        val sizes: AppSizes,
    )

    @Composable
    private fun read() = Read(
        colors = AppTheme.colors,
        typography = AppTheme.typography,
        elevation = AppTheme.elevation,
        radius = AppTheme.radius,
        shapes = AppTheme.shapes,
        spacing = AppTheme.spacing,
        sizes = AppTheme.sizes,
    )

    @Test
    fun theLightThemeIsReadBack() = runComposeUiTest {
        var seen: Read? = null
        setContent { AppTheme(themeMode = ThemeMode.LIGHT) { seen = read() } }

        val read = seen!!
        assertEquals(appColorsFor(isDark = false), read.colors)
        assertEquals(appElevationFor(isDark = false), read.elevation)
        assertEquals(DefaultAppTypography, read.typography)
    }

    @Test
    fun theDarkThemeIsReadBack() = runComposeUiTest {
        var seen: Read? = null
        setContent { AppTheme(themeMode = ThemeMode.DARK) { seen = read() } }

        val read = seen!!
        assertEquals(appColorsFor(isDark = true), read.colors)
        assertEquals(appElevationFor(isDark = true), read.elevation)
    }

    @Test
    fun theFixedScalesAreTheOnesDefined() = runComposeUiTest {
        var seen: Read? = null
        setContent { AppTheme(themeMode = ThemeMode.LIGHT) { seen = read() } }

        val read = seen!!
        assertSame(AppRadius, read.radius)
        assertSame(AppShapes, read.shapes)
        assertSame(AppSpacing, read.spacing)
        assertSame(AppSizes, read.sizes)
    }

    @Test
    fun withoutAnAppThemeTheDarkDefaultsApply() = runComposeUiTest {
        // A composable previewed or tested outside AppTheme still gets a whole
        // theme, not a crash: the dark palette, which is the app's own default.
        var seen: Read? = null
        setContent { seen = read() }

        val read = seen!!
        assertEquals(appColorsFor(isDark = true), read.colors)
        assertEquals(appElevationFor(isDark = true), read.elevation)
        assertEquals(DefaultAppTypography, read.typography)
    }
}
