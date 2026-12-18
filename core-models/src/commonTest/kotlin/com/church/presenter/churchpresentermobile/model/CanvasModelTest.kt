package com.church.presenter.churchpresentermobile.model

import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.image
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.ink
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.shape
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.sticky
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.text
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the copy helpers every canvas element shares change, and what they leave alone. */
class CanvasModelTest {

    /** One of each kind, each carrying fields the helpers must not disturb. */
    private val everyKind: List<CanvasElement> = listOf(
        text("t", x = 1f, y = 2f).copy(style = CanvasTextStyle.TITLE, label = "Heading"),
        ink("k", pathData = "M0 0 L5 5").copy(x = 3f, y = 4f, opacity = 0.5f, highlight = HighlightColor.SKY),
        image("i", x = 5f, y = 6f).copy(photo = "photo-1", rotation = 90),
        shape("s", x = 7f, y = 8f).copy(text = "Inside", skewX = 12f, skewY = -3f, opacity = 0.4f),
        sticky("n", x = 9f, y = 10f).copy(rotation = -2f, color = StickyColor.GREEN),
    )

    private fun CanvasElement.position(): Pair<Float, Float> = when (this) {
        is CanvasElement.Text -> x to y
        is CanvasElement.Ink -> x to y
        is CanvasElement.Image -> x to y
        is CanvasElement.Shape -> x to y
        is CanvasElement.Sticky -> x to y
    }

    /** The element with the fields each helper may change put back, so the rest can be compared. */
    private fun CanvasElement.normalised(): CanvasElement = withId("_").withGroup(null).withFlags(false, false)
        .let { e ->
            val (x, y) = e.position()
            e.moved(-x, -y)
        }

    @Test
    fun `a new canvas is untitled with one blank page`() {
        val doc = CanvasDocument()
        assertNull(doc.title)
        assertEquals(listOf(CanvasPage()), doc.pages)
        assertTrue(doc.pages.single().elements.isEmpty())
    }

    @Test
    fun `bounds measure their width and height`() {
        val bounds = CanvasBounds(left = 10f, top = 20f, right = 110f, bottom = 70f)
        assertEquals(100f, bounds.width)
        assertEquals(50f, bounds.height)
    }

    @Test
    fun `locking or hiding any kind of element changes only that flag`() {
        everyKind.forEach { element ->
            val locked = element.withFlags(locked = true)
            assertTrue(locked.locked, "$element")
            assertFalse(locked.hidden, "hiding is left alone when only locking: $element")

            val hidden = locked.withFlags(hidden = true)
            assertTrue(hidden.hidden, "$element")
            assertTrue(hidden.locked, "locking is kept when only hiding: $element")

            assertEquals(element.id, hidden.id)
            assertEquals(element.position(), hidden.position())
            assertEquals(element, hidden.withFlags(locked = false, hidden = false))
        }
    }

    @Test
    fun `grouping any kind of element sets and clears only its group`() {
        everyKind.forEach { element ->
            val grouped = element.withGroup("g1")
            assertEquals("g1", grouped.group)
            assertEquals(element.id, grouped.id)
            assertEquals(element.locked, grouped.locked)
            assertNull(grouped.withGroup(null).group)
            assertEquals(element, grouped.withGroup(null))
        }
    }

    @Test
    fun `moving any kind of element shifts its position and nothing else`() {
        everyKind.forEach { element ->
            val (x, y) = element.position()
            val moved = element.moved(15f, -4f)
            assertEquals(x + 15f to y - 4f, moved.position(), "$element")
            assertEquals(element.normalised(), moved.normalised(), "only the position moved: $element")
        }
    }

    @Test
    fun `moving a stroke keeps its path — which is drawn relative to the stroke's origin`() {
        val stroke = ink("k", pathData = "M0 0 L5 5").copy(opacity = 0.5f, highlight = HighlightColor.SKY)
        val moved = stroke.moved(100f, 200f) as CanvasElement.Ink
        assertEquals("M0 0 L5 5", moved.pathData)
        assertEquals(100f, moved.x)
        assertEquals(200f, moved.y)
        assertEquals(0.5f, moved.opacity)
        assertEquals(HighlightColor.SKY, moved.highlight)
    }

    @Test
    fun `moving a sticky note keeps its size — tilt and color`() {
        val note = sticky("n", x = 10f, y = 20f).copy(rotation = -2f, color = StickyColor.PINK)
        val moved = note.moved(5f, 5f) as CanvasElement.Sticky
        assertEquals(15f, moved.x)
        assertEquals(25f, moved.y)
        assertEquals(note.width, moved.width)
        assertEquals(note.height, moved.height)
        assertEquals(-2f, moved.rotation)
        assertEquals(StickyColor.PINK, moved.color)
    }

    @Test
    fun `moving a picture keeps the photo it shows and its old quarter turn`() {
        val picture = image("i").copy(photo = "photo-1", rotation = 90)
        val moved = picture.moved(1f, 1f) as CanvasElement.Image
        assertEquals("photo-1", moved.photo)
        assertEquals(90, moved.rotation)
    }

    @Test
    fun `re-identifying a shape keeps its words — lean and opacity`() {
        val box = shape("s").copy(text = "Inside", skewX = 12f, skewY = -3f, opacity = 0.4f)
        val copy = box.withId("s-copy") as CanvasElement.Shape
        assertEquals("s-copy", copy.id)
        assertEquals("Inside", copy.text)
        assertEquals(12f, copy.skewX)
        assertEquals(-3f, copy.skewY)
        assertEquals(0.4f, copy.opacity)
    }

    @Test
    fun `giving any kind of element a new id keeps everything else`() {
        everyKind.forEach { element ->
            val copy = element.withId("fresh")
            assertEquals("fresh", copy.id)
            assertEquals(element, copy.withId(element.id))
        }
    }

    @Test
    fun `typed text is body text unless styled as a title`() {
        assertEquals(CanvasTextStyle.BODY, text("t").style)
        assertEquals(CanvasTextStyle.TITLE, text("t").copy(style = CanvasTextStyle.TITLE).style)
    }

    @Test
    fun `each kind of element is saved under its own type name`() {
        val saved = Json.encodeToString(CanvasPage.serializer(), CanvasPage(everyKind))
        listOf("text", "ink", "image", "shape", "sticky").forEach { name ->
            assertTrue(saved.contains("\"type\":\"$name\""), "$name in $saved")
        }
        assertEquals(CanvasPage(everyKind), Json.decodeFromString(CanvasPage.serializer(), saved))
    }
}
