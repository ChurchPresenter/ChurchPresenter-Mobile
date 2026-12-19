package com.church.presenter.churchpresentermobile.ui.bibles

import com.church.presenter.churchpresentermobile.bibleimport.BibleXmlFormat
import com.church.presenter.churchpresentermobile.bibleimport.catalog.Testament
import com.church.presenter.churchpresentermobile.ui.theme.appColorsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [hueOf], [testamentColor] and [errorTint]: which theme color each archive and testament
 * is drawn in, in both palettes.
 */
class SourceHueTest {

    private val palettes = listOf(appColorsFor(isDark = true), appColorsFor(isDark = false))

    @Test
    fun eachArchiveIsDrawnInItsOwnHue() {
        for (c in palettes) {
            val hues = BibleXmlFormat.entries.map { c.hueOf(it).fg }
            assertEquals(hues.size, hues.toSet().size, "dark=${c.isDark}: two archives share a hue")
        }
    }

    @Test
    fun anArchivesTintAndEdgeAreItsOwnHueFaded() {
        for (c in palettes) {
            for (format in BibleXmlFormat.entries) {
                val hue = c.hueOf(format)
                assertEquals(hue.fg, hue.tint.copy(alpha = 1f), "$format tint")
                assertEquals(hue.fg, hue.edge.copy(alpha = 1f), "$format edge")
                assertTrue(hue.tint.alpha < hue.edge.alpha, "$format tint should be fainter than its edge")
            }
        }
    }

    @Test
    fun aWholeBibleIsMarkedInTheAccentAndEachTestamentInAnArchiveHue() {
        for (c in palettes) {
            assertEquals(c.accent, c.testamentColor(Testament.FULL))
            assertEquals(c.hueOf(BibleXmlFormat.USFX).fg, c.testamentColor(Testament.NEW))
            assertEquals(c.hueOf(BibleXmlFormat.BEBLIA).fg, c.testamentColor(Testament.OLD))
        }
    }

    @Test
    fun theErrorTintIsTheDangerColorFainterOnLightThanOnDark() {
        val (dark, light) = palettes
        assertEquals(dark.danger, dark.errorTint.copy(alpha = 1f))
        assertEquals(light.danger, light.errorTint.copy(alpha = 1f))
        assertTrue(light.errorTint.alpha < dark.errorTint.alpha)
    }
}
