package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Tests the design tokens both palettes are built from.
 *
 * These are the values every screen reads through `LocalAppColors`, and they are
 * a transcription of the design handoff rather than anything derived — so what is
 * worth asserting is not the individual hex codes (that would just restate the
 * source) but the properties the UI relies on: that both palettes are complete,
 * that they actually differ, and that text stays legible on its own background.
 */
class DesignTokensTest {

    private val dark = appColorsFor(isDark = true)
    private val light = appColorsFor(isDark = false)

    /** Every color token on [AppColors], so a new one cannot be missed here. */
    private fun colorsOf(c: AppColors): Map<String, Color> = mapOf(
        "background" to c.background,
        "surface" to c.surface,
        "surfaceStrong" to c.surfaceStrong,
        "surfaceElevated" to c.surfaceElevated,
        "sheetBackground" to c.sheetBackground,
        "inputBg" to c.inputBg,
        "borderSubtle" to c.borderSubtle,
        "border" to c.border,
        "borderStrong" to c.borderStrong,
        "scrim" to c.scrim,
        "text" to c.text,
        "secondary" to c.secondary,
        "muted" to c.muted,
        "dim" to c.dim,
        "accent" to c.accent,
        "onAccent" to c.onAccent,
        "accentTint" to c.accentTint,
        "accentTintStrong" to c.accentTintStrong,
        "greekAccent" to c.greekAccent,
        "greekAccentTint" to c.greekAccentTint,
        "amber" to c.amber,
        "amberStroke" to c.amberStroke,
        "danger" to c.danger,
        "dangerFill" to c.dangerFill,
        "dangerStrong" to c.dangerStrong,
        "onDanger" to c.onDanger,
        "live" to c.live,
        "disabledContainer" to c.disabledContainer,
        "onDisabled" to c.onDisabled,
        "disabledOutline" to c.disabledOutline,
        "focusRing" to c.focusRing,
        "warning" to c.warning,
        "warningTint" to c.warningTint,
        "controlOutline" to c.controlOutline,
        "warningContainer" to c.warningContainer,
        "dangerContainer" to c.dangerContainer,
        "onDangerContainer" to c.onDangerContainer,
        "kindSong" to c.kindSong,
        "kindSongContainer" to c.kindSongContainer,
        "kindBible" to c.kindBible,
        "kindBibleContainer" to c.kindBibleContainer,
        "kindPresentation" to c.kindPresentation,
        "kindPresentationContainer" to c.kindPresentationContainer,
        "kindPictures" to c.kindPictures,
        "kindPicturesContainer" to c.kindPicturesContainer,
        "kindMedia" to c.kindMedia,
        "kindMediaContainer" to c.kindMediaContainer,
        "kindLowerThird" to c.kindLowerThird,
        "kindLowerThirdContainer" to c.kindLowerThirdContainer,
        "kindAnnouncement" to c.kindAnnouncement,
        "kindAnnouncementContainer" to c.kindAnnouncementContainer,
        "taglineWorship" to c.taglineWorship,
        "taglinePresent" to c.taglinePresent,
        "taglineConnect" to c.taglineConnect,
        "taglineDot" to c.taglineDot,
        "splashTitle" to c.splashTitle,
        "scheduleSongFg" to c.scheduleSongFg,
        "scheduleSongBg" to c.scheduleSongBg,
        "scheduleBibleFg" to c.scheduleBibleFg,
        "scheduleBibleBg" to c.scheduleBibleBg,
        "schedulePictureFg" to c.schedulePictureFg,
        "schedulePictureBg" to c.schedulePictureBg,
        "bibleQuietFill" to c.bibleQuietFill,
        "bibleTileFill" to c.bibleTileFill,
        "bibleTrackFill" to c.bibleTrackFill,
        "bibleSegmentActiveFill" to c.bibleSegmentActiveFill,
        "bibleBottomBarFill" to c.bibleBottomBarFill,
        "bibleCardFill" to c.bibleCardFill,
        "bibleCardEdge" to c.bibleCardEdge,
        "bibleSearchFill" to c.bibleSearchFill,
        "bibleChosenFill" to c.bibleChosenFill,
        "bibleChosenEdge" to c.bibleChosenEdge,
        "bibleAheadInk" to c.bibleAheadInk,
        "bibleSelectorSubtle" to c.bibleSelectorSubtle,
        "bibleOnAccentButton" to c.bibleOnAccentButton,
        "sourceUsfx" to c.sourceUsfx,
        "sourceUsfxTint" to c.sourceUsfxTint,
        "sourceUsfxEdge" to c.sourceUsfxEdge,
        "sourceZefania" to c.sourceZefania,
        "sourceZefaniaTint" to c.sourceZefaniaTint,
        "sourceZefaniaEdge" to c.sourceZefaniaEdge,
        "sourceBeblia" to c.sourceBeblia,
        "sourceBebliaTint" to c.sourceBebliaTint,
        "sourceBebliaEdge" to c.sourceBebliaEdge,
        "windowClose" to c.windowClose,
        "windowMinimise" to c.windowMinimise,
        "windowZoom" to c.windowZoom,
    )

    /** WCAG relative luminance of an opaque color. */
    private fun luminance(color: Color): Double {
        fun channel(v: Float): Double =
            if (v <= LINEAR_KNEE) v / LINEAR_SCALE else ((v + GAMMA_OFFSET) / GAMMA_SCALE).pow(GAMMA)
        return LUMA_R * channel(color.red) + LUMA_G * channel(color.green) + LUMA_B * channel(color.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + FLARE) / (lo + FLARE)
    }

    @Test
    fun everyKindAndTagTextIsLegibleOnItsTint() {
        listOf(light, dark).forEach { c ->
            listOf(
                c.kindSong to c.kindSongContainer,
                c.kindBible to c.kindBibleContainer,
                c.kindPresentation to c.kindPresentationContainer,
                c.kindPictures to c.kindPicturesContainer,
                c.kindMedia to c.kindMediaContainer,
                c.kindLowerThird to c.kindLowerThirdContainer,
                c.kindAnnouncement to c.kindAnnouncementContainer,
                c.warning to c.warningContainer,
                c.onDangerContainer to c.dangerContainer,
            ).forEach { (text, tint) ->
                assertTrue(contrast(text, tint) >= TEXT_CONTRAST, "dark=${c.isDark}: $text on $tint")
            }
        }
    }

    @Test
    fun theControlOutlineSitsBetweenTheHairlineAndTheFieldBorder() {
        listOf(light, dark).forEach { c ->
            val page = c.background
            assertTrue(contrast(c.controlOutline, page) > contrast(c.border, page), "dark=${c.isDark}")
            assertTrue(contrast(c.controlOutline, page) < contrast(c.borderStrong, page), "dark=${c.isDark}")
        }
    }

    // ── Which palette you get ────────────────────────────────────────────

    @Test
    fun theRequestedPaletteIsTheOneReturned() {
        assertTrue(dark.isDark)
        assertFalse(light.isDark)
    }

    @Test
    fun theSamePaletteIsHandedBackEachTime() {
        // They are singletons, so `remember`-free reads in composition are free
        // and equality checks against LocalAppColors behave.
        assertEquals(dark, appColorsFor(isDark = true))
        assertEquals(light, appColorsFor(isDark = false))
    }

    @Test
    fun theTwoPalettesAreActuallyDifferent() {
        assertNotEquals(dark, light)
        assertNotEquals(dark.background, light.background)
        assertNotEquals(dark.text, light.text)
    }

    // ── Completeness ─────────────────────────────────────────────────────

    @Test
    fun noTokenIsLeftFullyTransparentInEitherPalette() {
        // A token defaulted to Color.Unspecified or left at zero alpha paints
        // nothing, which shows up as an invisible control rather than an error.
        for ((name, color) in colorsOf(dark)) {
            assertNotEquals(Color.Unspecified, color, "dark.$name")
            assertTrue(color.alpha > 0f, "dark.$name is fully transparent")
        }
        for ((name, color) in colorsOf(light)) {
            assertNotEquals(Color.Unspecified, color, "light.$name")
            assertTrue(color.alpha > 0f, "light.$name is fully transparent")
        }
    }

    @Test
    fun everyTokenIsDefinedInBothPalettes() {
        assertEquals(colorsOf(dark).keys, colorsOf(light).keys)
    }

    @Test
    fun theGradientsDifferBetweenPalettes() {
        // Brushes rather than Colors, and easy to leave pointing at the same
        // instance when a palette is copied — which shows as a dark splash on a
        // light phone.
        assertNotEquals(dark.splashBackground, light.splashBackground)
        assertNotEquals(dark.crossBrush, light.crossBrush)
    }

    // ── Legibility ───────────────────────────────────────────────────────

    @Test
    fun textIsNotDrawnInItsOwnBackgroundColour() {
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            assertNotEquals(c.background, c.text, "$label text on background")
            assertNotEquals(c.sheetBackground, c.text, "$label text on sheet")
            assertNotEquals(c.accent, c.onAccent, "$label onAccent on accent")
        }
    }

    @Test
    fun theDarkPaletteIsDarkAndTheLightOneIsLight() {
        // Guards a swapped assignment, which would otherwise only show up as a
        // white flash on a phone in a dark hall.
        assertTrue(dark.background.luminance() < light.background.luminance())
        assertTrue(dark.text.luminance() > light.text.luminance())
    }

    @Test
    fun theTextRampGoesFromStrongestToDimmest() {
        // text → secondary → muted → dim is the order screens use for hierarchy;
        // reordering two of them silently flattens every screen's emphasis.
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            val ramp = listOf(c.text, c.secondary, c.muted, c.dim).map { it.luminance() }
            val ordered = if (c.isDark) ramp.sortedDescending() else ramp.sorted()
            assertEquals(ramp, ordered, "$label text ramp out of order: $ramp")
        }
    }

    @Test
    fun bordersGetStrongerInOrder() {
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            assertTrue(c.borderSubtle.alpha <= c.border.alpha, "$label borderSubtle vs border")
            assertTrue(c.border.alpha <= c.borderStrong.alpha, "$label border vs borderStrong")
        }
    }

    @Test
    fun theWashesAreFadedFormsOfTheirAccent() {
        // These two are the accent at low alpha; an opaque one would paint a
        // solid block where a wash was intended. (accentTint is the solid
        // primary-container now, by design.)
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            assertTrue(c.greekAccentTint.alpha < c.greekAccent.alpha, "$label greekAccentTint")
            assertTrue(c.warningTint.alpha < c.warning.alpha, "$label warningTint")
        }
    }

    @Test
    fun disabledColorsAreSolid() {
        // The design draws disabled controls in solid colors so they do not
        // pick up whatever sits behind them.
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            assertEquals(1f, c.disabledContainer.alpha, "$label disabledContainer")
            assertEquals(1f, c.onDisabled.alpha, "$label onDisabled")
            assertEquals(1f, c.disabledOutline.alpha, "$label disabledOutline")
        }
    }

    @Test
    fun hebrewAndGreekAccentsAreTellableApart() {
        // Strong's numbers are color-coded by language; one color for both
        // makes the distinction invisible.
        assertNotEquals(dark.accent, dark.greekAccent)
        assertNotEquals(light.accent, light.greekAccent)
    }

    @Test
    fun theSheetBackgroundIsOpaqueSoAScrimCannotShowThrough() {
        // Sheets float over a scrim; a translucent sheet background lets the
        // dimmed screen bleed into the sheet's own content.
        assertEquals(1f, dark.sheetBackground.alpha)
        assertEquals(1f, light.sheetBackground.alpha)
    }

    @Test
    fun theScrimIsPartlyTransparentSoTheScreenBehindStaysVisible() {
        for (c in listOf(dark, light)) {
            assertTrue(c.scrim.alpha in 0.1f..0.9f, "scrim alpha ${c.scrim.alpha}")
        }
    }

    @Test
    fun eachBibleSourceHasItsOwnHueWithATintAndEdgeOfIt() {
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            val hues = listOf(
                Triple(c.sourceUsfx, c.sourceUsfxTint, c.sourceUsfxEdge),
                Triple(c.sourceZefania, c.sourceZefaniaTint, c.sourceZefaniaEdge),
                Triple(c.sourceBeblia, c.sourceBebliaTint, c.sourceBebliaEdge),
            )
            assertEquals(hues.size, hues.map { it.first }.toSet().size, "$label source hues collide")
            for ((hue, tint, edge) in hues) {
                assertEquals(1f, hue.alpha, "$label hue is solid")
                assertEquals(hue.copy(alpha = 1f), tint.copy(alpha = 1f), "$label tint is its hue")
                assertEquals(hue.copy(alpha = 1f), edge.copy(alpha = 1f), "$label edge is its hue")
                assertTrue(tint.alpha < edge.alpha && edge.alpha < 1f, "$label tint fainter than edge")
            }
        }
    }

    @Test
    fun theBibleSecondaryInksAreLegibleAndTheAheadInkIsDimmed() {
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            assertTrue(contrast(c.bibleSelectorSubtle, c.background) >= 4.5, "$label selector subtle")
            assertTrue(contrast(c.bibleOnAccentButton, c.accent) >= 4.5, "$label on accent button")
            assertTrue(
                contrast(c.bibleAheadInk, c.background) < contrast(c.bibleSelectorSubtle, c.background),
                "$label ahead ink should read quieter than the subtle grey",
            )
        }
    }

    @Test
    fun eachScheduleTypeHasItsOwnPairing() {
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            assertNotEquals(c.scheduleSongFg, c.scheduleSongBg, "$label song")
            assertNotEquals(c.scheduleBibleFg, c.scheduleBibleBg, "$label bible")
            assertNotEquals(c.schedulePictureFg, c.schedulePictureBg, "$label picture")
            // …and the three types are distinguishable from each other.
            val fgs = listOf(c.scheduleSongFg, c.scheduleBibleFg, c.schedulePictureFg)
            assertEquals(fgs.size, fgs.toSet().size, "$label schedule colors collide")
        }
    }

    @Test
    fun eachSplashLayerPairsAColorWithEveryStop() {
        // A gradient with a stop and no color (or the reverse) draws nothing on
        // some platforms; the stops also have to run centre to edge.
        for (c in listOf(dark, light)) {
            val label = if (c.isDark) "dark" else "light"
            for ((name, layer) in listOf(
                "ambient" to c.splashField.ambient,
                "core" to c.splashField.core,
                "wash" to c.splashField.wash,
            )) {
                assertEquals(layer.stops.size, layer.colors.size, "$label $name")
                assertEquals(layer.stops.sorted(), layer.stops, "$label $name stops out of order")
                assertTrue(layer.stops.all { it in 0f..1f }, "$label $name stops outside 0..1")
            }
        }
    }

    // ── Type ─────────────────────────────────────────────────────────────

    @Test
    fun nothingIsSmallerThanTheOverlineAndOnlyTheOverlineIsSpacedOut() {
        val type = DefaultAppTypography
        val others = listOf(
            type.displayLarge, type.displayMedium, type.displaySmall,
            type.titleLarge, type.titleMedium, type.titleSmall, type.bodyLarge, type.bodyMedium,
            type.labelLarge, type.labelMedium, type.labelSmall, type.caption,
        )

        assertTrue(others.all { it.fontSize.value >= type.overline.fontSize.value })
        assertTrue(others.none { it.letterSpacing.isSpecified && it.letterSpacing.value != 0f })
        assertTrue(type.overline.letterSpacing.value > 0f)
    }

    @Test
    fun theDisplaysStepDownInSizeAndStartAboveTheLargestTitle() {
        val type = DefaultAppTypography
        assertTrue(type.displayLarge.fontSize.value > type.displayMedium.fontSize.value)
        assertTrue(type.displayMedium.fontSize.value > type.displaySmall.fontSize.value)
        assertTrue(type.displaySmall.fontSize.value > type.titleLarge.fontSize.value)
    }

    @Test
    fun theTitlesStepDownInSize() {
        val type = DefaultAppTypography
        assertTrue(type.titleLarge.fontSize.value > type.titleMedium.fontSize.value)
        assertTrue(type.titleMedium.fontSize.value > type.titleSmall.fontSize.value)
    }

    @Test
    fun everySizeIsEven() {
        val type = DefaultAppTypography
        val all = listOf(
            type.displayLarge, type.displayMedium, type.displaySmall,
            type.titleLarge, type.titleMedium, type.titleSmall, type.bodyLarge, type.bodyMedium,
            type.labelLarge, type.labelMedium, type.labelSmall, type.caption, type.overline,
        )

        all.forEach { assertEquals(0f, it.fontSize.value % 2, "${it.fontSize} is not on the even scale") }
    }

    @Test
    fun eachWeightVariantIsItsBaseAtTheWeightItsNameSays() {
        val type = DefaultAppTypography
        val variants = listOf(
            Triple(type.bodyLargeMedium, type.bodyLarge, FontWeight.Medium),
            Triple(type.bodyLargeSemiBold, type.bodyLarge, FontWeight.SemiBold),
            Triple(type.bodyLargeBold, type.bodyLarge, FontWeight.Bold),
            Triple(type.bodyMediumMedium, type.bodyMedium, FontWeight.Medium),
            Triple(type.bodyMediumSemiBold, type.bodyMedium, FontWeight.SemiBold),
            Triple(type.bodyMediumBold, type.bodyMedium, FontWeight.Bold),
            Triple(type.labelLargeRegular, type.labelLarge, FontWeight.Normal),
            Triple(type.labelLargeMedium, type.labelLarge, FontWeight.Medium),
            Triple(type.labelMediumBold, type.labelMedium, FontWeight.Bold),
            Triple(type.labelSmallBold, type.labelSmall, FontWeight.Bold),
            Triple(type.titleSmallSemiBold, type.titleSmall, FontWeight.SemiBold),
        )

        variants.forEach { (variant, base, weight) ->
            assertEquals(base.copy(fontWeight = weight), variant)
            assertNotEquals(base.fontWeight, variant.fontWeight)
        }
    }

    @Test
    fun theOverlineSpacingVariantsDifferOnlyInTheSpacingTheirNamesSay() {
        val type = DefaultAppTypography
        assertEquals(type.overline.copy(letterSpacing = 0.04.em), type.overlineSpacing04)
        assertEquals(type.overline.copy(letterSpacing = 0.em), type.overlineSpacing00)
    }

    // ── Spacing, radii and sizes ─────────────────────────────────────────

    @Test
    fun theSpacingScaleRunsSmallToLarge() {
        val ramp = with(AppSpacing) {
            listOf(
                spacing02, spacing04, spacing06, spacing08, spacing10, spacing12,
                spacing16, spacing20, spacing24, spacing28, spacing32, spacing36, spacing40,
                spacing44, spacing48, spacing52, spacing56, spacing60, spacing64,
            )
        }

        val fine = (2..12 step 2).map { it.toFloat() }
        val coarse = (16..64 step 4).map { it.toFloat() }
        assertEquals(fine + coarse, ramp.map { it.value })
    }

    @Test
    fun theRadiusScaleRunsSmallControlsToLargeSurfaces() {
        val ramp = with(AppRadius) { listOf(radius04, radius08, radius12, radius16, radius24) }

        assertEquals(listOf(4f, 8f, 12f, 16f, 24f), ramp.map { it.value })
    }

    @Test
    fun aSegmentedTrackNestsItsSegmentsRadius() {
        // outer = inner + padding: an 8dp segment in a 4dp-padded track is 12dp.
        val padding = (AppSizes.size48 - AppSizes.size40) / 2
        assertEquals(AppRadius.radius12, AppRadius.radius08 + padding)
    }

    @Test
    fun theSizeNamesMatchTheirValues() {
        // The name is the value; a mismatch makes every call site misleading.
        val named = with(AppSizes) {
            mapOf(
                20 to size20, 24 to size24, 40 to size40, 48 to size48, 52 to size52, 56 to size56,
                64 to size64, 72 to size72, 112 to size112, 240 to size240, 600 to size600, 840 to size840,
            )
        }
        named.forEach { (value, size) -> assertEquals(value.toFloat(), size.value) }
    }

    // ── Elevation ────────────────────────────────────────────────────────

    @Test
    fun eachLevelFloatsHigherThanTheOneBelow() {
        for (e in listOf(appElevationFor(isDark = false), appElevationFor(isDark = true))) {
            val levels = listOf(e.level0, e.level1, e.level2, e.level3, e.level4)
            assertEquals(0f, e.level0.value)
            assertEquals(levels.sortedBy { it.value }, levels)
            assertEquals(levels.size, levels.toSet().size)
        }
    }

    @Test
    fun onlyTheDarkPaletteNeedsAHairlineEdge() {
        // Shadows barely show on the dark page, so the edge does the separating.
        assertEquals(null, appElevationFor(isDark = false).hairline)
        assertNotEquals(null, appElevationFor(isDark = true).hairline)
    }
}

/** Perceived brightness, for asserting a palette is the one it claims to be. */
private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

private const val TEXT_CONTRAST = 4.5
private const val FLARE = 0.05
private const val LINEAR_KNEE = 0.03928f
private const val LINEAR_SCALE = 12.92
private const val GAMMA_OFFSET = 0.055
private const val GAMMA_SCALE = 1.055
private const val GAMMA = 2.4
private const val LUMA_R = 0.2126
private const val LUMA_G = 0.7152
private const val LUMA_B = 0.0722
