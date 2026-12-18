package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.model.CanvasBounds
import com.church.presenter.churchpresentermobile.model.CanvasTextAlign
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.StickyFont
import com.church.presenter.churchpresentermobile.model.TextOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/**
 * How what the operator typed is drawn, what a picture is called before it has a
 * name, and the box round a selection.
 */
class CanvasLooksTest {

    @Test
    fun typedTextTakesEachOptionTheOperatorSet() {
        val plain = formatStyle(TextOptions(bold = false), Color.Red)
        assertEquals(Color.Red, plain.color)
        assertEquals(32.sp, plain.fontSize)
        assertEquals(40.sp, plain.lineHeight)
        assertEquals(FontWeight.Normal, plain.fontWeight)
        assertEquals(FontStyle.Normal, plain.fontStyle)
        assertEquals(TextDecoration.None, plain.textDecoration)
        assertEquals(TextAlign.Left, plain.textAlign)

        val all = formatStyle(
            TextOptions(
                bold = true,
                italic = true,
                underline = true,
                strikethrough = true,
                align = CanvasTextAlign.RIGHT,
            ),
            Color.Red,
        )
        assertEquals(FontWeight.Bold, all.fontWeight)
        assertEquals(FontStyle.Italic, all.fontStyle)
        assertEquals(
            TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough)),
            all.textDecoration,
        )
        assertEquals(TextAlign.Right, all.textAlign)
        assertEquals(TextAlign.Center, formatStyle(TextOptions(align = CanvasTextAlign.CENTER), Color.Red).textAlign)
        assertEquals(TextDecoration.Underline, formatStyle(TextOptions(underline = true), Color.Red).textDecoration)
    }

    @Test
    fun eachStickyHandwritingIsItsOwn() {
        assertEquals(FontFamily.Cursive, stickyStyle(StickyFont.MARKER).fontFamily)
        assertEquals(FontFamily.Serif, stickyStyle(StickyFont.NEAT).fontFamily)
        assertEquals(FontFamily.Default, stickyStyle(StickyFont.PLAIN).fontFamily)
        assertEquals(FontWeight.Medium, stickyStyle(StickyFont.PLAIN).fontWeight, "plain print is lighter")
        assertEquals(FontWeight.Bold, stickyStyle(StickyFont.MARKER).fontWeight)
    }

    @Test
    fun everySourceNamesItsPicturesDifferently() {
        val names = ImageSource.entries.map { it.placeholderName() }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun theBoxRoundASelectionReachesEveryEdge() {
        assertNull(union(emptyList()))
        val one = CanvasBounds(10f, 20f, 30f, 40f)
        assertEquals(one, union(listOf(one)))
        assertEquals(
            CanvasBounds(-5f, 0f, 30f, 90f),
            union(listOf(one, CanvasBounds(-5f, 60f, 0f, 90f), CanvasBounds(0f, 0f, 1f, 1f))),
        )
        assertNotEquals(one, union(listOf(one, CanvasBounds(0f, 0f, 1f, 1f))))
    }
}
