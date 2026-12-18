package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import com.church.presenter.churchpresentermobile.model.CanvasFont
import com.church.presenter.churchpresentermobile.model.CanvasInk
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.image
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.ink
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.shape
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.sticky
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.text
import com.church.presenter.churchpresentermobile.model.CanvasShape
import com.church.presenter.churchpresentermobile.model.HighlightColor
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.model.ShapeFill
import com.church.presenter.churchpresentermobile.model.StickyColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The colors each ink, highlighter, fill and note is drawn in, on either board, and what the layers call each kind. */
class CanvasColorMapsTest {

    @Test
    fun `only red and violet are drawn the same on both boards`() {
        val same = CanvasInk.entries.filter { inkColor(it, isDark = true) == inkColor(it, isDark = false) }
        assertEquals(setOf(CanvasInk.RED, CanvasInk.VIOLET), same.toSet())
    }

    @Test
    fun `every ink is a solid color on either board`() {
        listOf(true, false).forEach { isDark ->
            CanvasInk.entries.forEach { ink -> assertEquals(1f, inkColor(ink, isDark).alpha, "$ink dark=$isDark") }
        }
    }

    @Test
    fun `inverse ink on the dark board is the light board's black`() {
        assertEquals(inkColor(CanvasInk.INVERSE, isDark = true), inkColor(CanvasInk.CONTRAST, isDark = false))
        assertNotEquals(inkColor(CanvasInk.CONTRAST, isDark = true), inkColor(CanvasInk.INVERSE, isDark = true))
    }

    @Test
    fun `a swatch shows the pure color, so only black and white swap between the boards`() {
        val swapped = CanvasInk.entries.filter { inkSwatch(it, isDark = true) != inkSwatch(it, isDark = false) }
        assertEquals(setOf(CanvasInk.CONTRAST, CanvasInk.INVERSE), swapped.toSet())
        assertEquals(CanvasInk.entries.size, CanvasInk.entries.map { inkSwatch(it, isDark = true) }.toSet().size)
    }

    @Test
    fun `an unreadable mixed color falls back to the named ink`() {
        assertEquals(inkColor(CanvasInk.SKY, isDark = true), inkColor(CanvasInk.SKY, "#nope", isDark = true))
    }

    @Test
    fun `every highlighter, fill and note color is its own color`() {
        assertEquals(HighlightColor.entries.size, HighlightColor.entries.map(::highlightColor).toSet().size)
        assertEquals(StickyColor.entries.size, StickyColor.entries.map(::stickyColor).toSet().size)
        val fills = ShapeFill.entries.filter { it != ShapeFill.NONE }.map(::shapeFillColor)
        assertEquals(fills.size, fills.toSet().size)
        assertTrue(fills.all { it.alpha == 1f })
        assertEquals(Color.Transparent, shapeFillColor(ShapeFill.NONE), "no fill draws nothing")
    }

    @Test
    fun `the paper and the empty picture card follow the board`() {
        assertNotEquals(paperColor(isDark = true), paperColor(isDark = false))
        assertNotEquals(pictureStripes(isDark = true), pictureStripes(isDark = false))
        listOf(true, false).forEach { isDark ->
            val (band, alt) = pictureStripes(isDark)
            assertNotEquals(band, alt, "the card has two bands")
        }
    }

    @Test
    fun `words on a fill are whichever of near-black and white stands out more`() {
        assertEquals(textOn(Color.White), textOn(stickyColor(StickyColor.YELLOW)), "dark words on a pale note")
        assertEquals(Color.White, textOn(Color.Black))
        assertNotEquals(Color.White, textOn(Color.White))
    }

    @Test
    fun `each font has its own family`() {
        assertEquals(CanvasFont.entries.size, CanvasFont.entries.map(::fontFamily).toSet().size)
        assertEquals(FontFamily.Serif, fontFamily(CanvasFont.SERIF))
    }

    @Test
    fun `the layers name every kind but a picture, which goes by its file`() {
        assertNull(image("i").kindLabel())
        val named = listOf(text("t"), shape("s"), sticky("n")) + InkKind.entries.map { ink("k", kind = it) }
        val labels = named.map { assertNotNull(it.kindLabel()) }
        assertEquals(labels.size, labels.toSet().size, "no two kinds share a name")
    }

    @Test
    fun `every shape has its own name`() {
        assertEquals(CanvasShape.entries.size, CanvasShape.entries.map { it.label() }.toSet().size)
    }
}
