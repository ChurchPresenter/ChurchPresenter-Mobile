package com.church.presenter.churchpresentermobile.ui.canvas

import com.church.presenter.churchpresentermobile.model.CanvasBounds
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasInk
import com.church.presenter.churchpresentermobile.model.CanvasPoint
import com.church.presenter.churchpresentermobile.model.CanvasShape
import com.church.presenter.churchpresentermobile.model.CanvasToolOptions
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.model.LassoOptions
import com.church.presenter.churchpresentermobile.model.LassoPicks
import com.church.presenter.churchpresentermobile.model.SelectOptions
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What the drawing tools decide once a touch is over: what a lasso may pick, the
 * shape a drag places, whether a touch types into a box or starts a new one, what
 * the eraser may take, and where a dragged layer row goes.
 */
class CanvasGestureDecisionsTest {

    private val pen = ink("pen", InkKind.PEN)
    private val marker = ink("marker", InkKind.HIGHLIGHTER)
    private val rubbed = ink("rubbed", InkKind.ERASER)
    private val picture =
        CanvasElement.Image("picture", x = 0f, y = 0f, width = 100f, height = 100f, fileName = "a.jpg")
    private val lockedShape = CanvasElement.Shape(
        "locked",
        x = 200f,
        y = 0f,
        width = 100f,
        height = 100f,
        shape = CanvasShape.ELLIPSE,
        ink = CanvasInk.SKY,
        locked = true,
    )
    private val everything = listOf(pen, marker, rubbed, picture, lockedShape)

    private fun ink(id: String, kind: InkKind, locked: Boolean = false) = CanvasElement.Ink(
        id,
        x = 0f,
        y = 0f,
        pathData = "M0 0 L10 0",
        ink = CanvasInk.RED,
        width = 4f,
        kind = kind,
        locked = locked,
    )

    private fun lassoPicking(picks: LassoPicks, selectLocked: Boolean = false) = CanvasToolOptions(
        lasso = LassoOptions(picks = picks),
        select = SelectOptions(selectLocked = selectLocked),
    )

    private fun ids(elements: List<CanvasElement>) = elements.map { it.id }

    @Test
    fun `a lasso for everything picks ink and objects but not eraser marks or locked things`() {
        assertEquals(
            listOf("pen", "marker", "picture"),
            ids(lassoCandidates(everything, lassoPicking(LassoPicks.EVERYTHING))),
        )
    }

    @Test
    fun `a lasso for ink picks only strokes`() {
        assertEquals(listOf("pen", "marker"), ids(lassoCandidates(everything, lassoPicking(LassoPicks.INK))))
    }

    @Test
    fun `a lasso for objects picks only what is not a stroke`() {
        assertEquals(listOf("picture"), ids(lassoCandidates(everything, lassoPicking(LassoPicks.OBJECTS))))
    }

    @Test
    fun `a lasso picks locked things when select is allowed them`() {
        assertEquals(
            listOf("picture", "locked"),
            ids(lassoCandidates(everything, lassoPicking(LassoPicks.OBJECTS, selectLocked = true))),
        )
    }

    @Test
    fun `a drag with the shape tool places the box it spans`() {
        val box = draggedShape(listOf(CanvasPoint(10f, 20f), CanvasPoint(50f, 60f), CanvasPoint(110f, 90f)))

        assertEquals(CanvasBounds(10f, 20f, 110f, 90f), box)
    }

    @Test
    fun `a drag too narrow for a shape places a default one where it ended`() {
        val box = draggedShape(listOf(CanvasPoint(10f, 20f), CanvasPoint(15f, 200f)))

        assertEquals(defaultShapeAt(CanvasPoint(15f, 200f)), box)
    }

    @Test
    fun `a drag too short for a shape places a default one where it ended`() {
        val box = draggedShape(listOf(CanvasPoint(10f, 20f), CanvasPoint(200f, 25f)))

        assertEquals(defaultShapeAt(CanvasPoint(200f, 25f)), box)
    }

    @Test
    fun `the default shape is centred on the finger`() {
        val box = defaultShapeAt(CanvasPoint(300f, 200f))

        assertEquals(CanvasBounds(200f, 130f, 400f, 270f), box)
    }

    private val title = CanvasElement.Text("title", x = 0f, y = 0f, text = "Hello")
    private val lockedTitle = CanvasElement.Text("lockedTitle", x = 0f, y = 200f, text = "Fixed", locked = true)
    private val note = CanvasElement.Sticky("note", x = 0f, y = 0f, width = 100f, height = 100f, text = "Hi")
    private val page = listOf(title, lockedTitle, note)

    /** Every element here takes up the 100 dp square at its corner. */
    private fun square(element: CanvasElement): CanvasBounds = when (element) {
        is CanvasElement.Text -> CanvasBounds(element.x, element.y, element.x + 100f, element.y + 100f)
        is CanvasElement.Sticky -> CanvasBounds(element.x, element.y, element.x + 100f, element.y + 100f)
        else -> CanvasBounds(0f, 0f, 0f, 0f)
    }

    @Test
    fun `a text tool touch on a text box types into it`() {
        assertEquals(CanvasIntent.StartEditing("title"), typeOrPlace(page, CanvasPoint(50f, 50f), true, ::square))
    }

    @Test
    fun `a sticky tool touch on a note types into it rather than the text box under it`() {
        assertEquals(CanvasIntent.StartEditing("note"), typeOrPlace(page, CanvasPoint(50f, 50f), false, ::square))
    }

    @Test
    fun `a text tool touch on a locked box starts a new one`() {
        val at = CanvasPoint(50f, 250f)

        assertEquals(CanvasIntent.PlaceText(at), typeOrPlace(page, at, true, ::square))
    }

    @Test
    fun `a sticky tool touch on empty board places a new note`() {
        val at = CanvasPoint(500f, 500f)

        assertEquals(CanvasIntent.PlaceSticky(at), typeOrPlace(page, at, false, ::square))
    }

    @Test
    fun `the image tool takes a picture from the source chosen when it can be picked`() {
        assertEquals(ImageSource.FILES, insertableSource(ImageSource.FILES))
        assertEquals(ImageSource.PHOTOS, insertableSource(ImageSource.PHOTOS))
    }

    @Test
    fun `a source this device cannot pick from falls back to the photo library`() {
        assertEquals(ImageSource.PHOTOS, insertableSource(ImageSource.CAMERA))
        assertEquals(ImageSource.PHOTOS, insertableSource(ImageSource.CLIPBOARD))
    }

    @Test
    fun `the eraser takes strokes and objects but not eraser marks or locked things`() {
        val lockedPen = ink("lockedPen", InkKind.PEN, locked = true)

        assertEquals(
            listOf("pen", "marker", "picture"),
            ids(erasable(everything + lockedPen, highlighterOnly = false)),
        )
    }

    @Test
    fun `erasing highlighter only takes only highlighter strokes`() {
        assertEquals(listOf("marker"), ids(erasable(everything, highlighterOnly = true)))
    }

    @Test
    fun `a quick swipe is filled in so the eraser cannot jump what lies between`() {
        val dense = densified(listOf(CanvasPoint(0f, 0f), CanvasPoint(10f, 0f)), step = 2.5f)

        assertEquals(listOf(0f, 2.5f, 5f, 7.5f, 10f), dense.map { it.x })
        assertTrue(dense.all { it.y == 0f })
    }

    @Test
    fun `points closer than a step are kept as they are`() {
        val path = listOf(CanvasPoint(0f, 0f), CanvasPoint(1f, 0f))

        assertEquals(path, densified(path, step = 5f))
    }

    @Test
    fun `a single point or a step of nothing is not filled in`() {
        val one = listOf(CanvasPoint(3f, 4f))
        val two = listOf(CanvasPoint(0f, 0f), CanvasPoint(100f, 0f))

        assertEquals(one, densified(one, step = 1f))
        assertEquals(two, densified(two, step = 0f))
    }

    @Test
    fun `a layer row dragged past half of the row below goes one down the drawing order`() {
        assertEquals(-1 to 10f, layerStep(offset = 60f, above = 50, below = 50))
    }

    @Test
    fun `a layer row dragged past half of the row above goes one up the drawing order`() {
        assertEquals(1 to -5f, layerStep(offset = -45f, above = 40, below = 50))
    }

    @Test
    fun `a layer row moved less than half a row stays put`() {
        assertNull(layerStep(offset = 20f, above = 50, below = 50))
        assertNull(layerStep(offset = -20f, above = 50, below = 50))
    }

    @Test
    fun `the last row cannot go further down and the first cannot go further up`() {
        assertNull(layerStep(offset = 500f, above = 50, below = null))
        assertNull(layerStep(offset = -500f, above = null, below = 50))
    }
}
