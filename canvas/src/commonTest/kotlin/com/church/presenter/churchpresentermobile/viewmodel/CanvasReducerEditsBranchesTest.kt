package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.CanvasBounds
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasInk
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.image
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.ink
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.shape
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.sticky
import com.church.presenter.churchpresentermobile.model.CanvasLogicFixtures.text
import com.church.presenter.churchpresentermobile.model.CanvasPage
import com.church.presenter.churchpresentermobile.model.CanvasPoint
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.model.StickyColor
import com.church.presenter.churchpresentermobile.model.StoredPicture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The canvas edits' less travelled paths: where a highlight lands, what Replace replaces, regrouping, restyling. */
class CanvasReducerEditsBranchesTest {

    private var next = 0
    private val newId: () -> String = { "new-${++next}" }

    private fun state(vararg elements: CanvasElement, tool: CanvasTool = CanvasTool.SELECT) =
        CanvasUiState(document = CanvasDocument(pages = listOf(CanvasPage(elements.toList()))), tool = tool)

    private fun CanvasUiState.go(vararg intents: CanvasIntent): CanvasUiState =
        intents.fold(this) { s, intent -> s.reduce(intent, newId) }

    private fun CanvasUiState.ids() = page.elements.map { it.id }

    private inline fun <reified T : CanvasElement> CanvasUiState.el(id: String): T =
        page.elements.first { it.id == id } as T

    private val points = listOf(CanvasPoint(0f, 0f), CanvasPoint(10f, 5f), CanvasPoint(20f, 0f))

    @Test
    fun `a highlight behind ink with no writing on the page goes on top`() {
        val s = state(ink("earlier", kind = InkKind.HIGHLIGHTER), tool = CanvasTool.HIGHLIGHTER)

        val drawn = s.go(CanvasIntent.Stroke(points))

        assertEquals(listOf("earlier", "new-1"), drawn.ids())
    }

    @Test
    fun `replace aimed at something that is not a picture inserts a new one`() {
        val s = state(shape("s")).copy(replaceTarget = "s")

        val inserted = s.go(CanvasIntent.InsertImage(ImageSource.FILES))

        assertEquals(2, inserted.page.elements.size)
        assertEquals("s", inserted.ids().first())
        assertTrue(inserted.page.elements.last() is CanvasElement.Image)
        assertEquals(listOf(inserted.ids().last()), inserted.selectedIds)
    }

    @Test
    fun `replacing with a picked picture keeps its key`() {
        val s = state(image("i", x = 10f)).copy(replaceTarget = "i")
        val picture = StoredPicture("canvas-picture-7", width = 400, height = 300)

        val replaced = s.go(CanvasIntent.InsertImage(ImageSource.PHOTOS, picture = picture))

        val image = replaced.el<CanvasElement.Image>("i")
        assertEquals("canvas-picture-7", image.photo)
        assertEquals(10f, image.x)
        assertNull(replaced.replaceTarget)
    }

    @Test
    fun `grouping a selection from two groups ties it into one new group`() {
        val s = state(shape("a", group = "g1"), shape("b", group = "g2"))
            .go(CanvasIntent.SelectMany(listOf("a", "b")))
        val bounds = mapOf("a" to CanvasBounds(0f, 0f, 10f, 10f), "b" to CanvasBounds(20f, 0f, 30f, 10f))

        val grouped = s.go(CanvasIntent.Arrange(ArrangeAction.GROUP, bounds))

        val group = assertNotNull(grouped.page.elements.first().group)
        assertTrue(grouped.page.elements.all { it.group == group })
        assertNotEquals("g1", group)
        assertNotEquals("g2", group)
    }

    @Test
    fun `changing one tool's options leaves the other kinds of selected element as they were`() {
        val s = state(text("t"), sticky("n"), ink("arrow", kind = InkKind.ARROW), ink("pen"), image("i"))
            .go(CanvasIntent.SelectMany(listOf("t", "n", "arrow", "pen", "i")))
        val o = s.options

        val changed = s.go(CanvasIntent.SetOptions(o.copy(image = o.image.copy(opacity = 0.4f))))

        assertEquals(0.4f, changed.el<CanvasElement.Image>("i").opacity)
        assertEquals(s.el<CanvasElement.Text>("t"), changed.el<CanvasElement.Text>("t"))
        assertEquals(s.el<CanvasElement.Sticky>("n"), changed.el<CanvasElement.Sticky>("n"))
        assertEquals(CanvasInk.RED, changed.el<CanvasElement.Ink>("arrow").ink)
        assertEquals(s.el<CanvasElement.Ink>("pen"), changed.el<CanvasElement.Ink>("pen"))
    }

    @Test
    fun `a note restyled with tilt on leans`() {
        val s = state(sticky("n").copy(rotation = 0f)).go(CanvasIntent.Select("n"))
        val o = s.options
        val tilted = o.sticky.copy(color = StickyColor.BLUE, tilt = true)

        val changed = s.go(CanvasIntent.SetOptions(o.copy(sticky = tilted)))

        assertEquals(StickyColor.BLUE, changed.el<CanvasElement.Sticky>("n").color)
        assertNotEquals(0f, changed.el<CanvasElement.Sticky>("n").rotation)
    }
}
