package com.church.presenter.churchpresentermobile.ui.canvas

import com.church.presenter.churchpresentermobile.model.CanvasBounds
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasInk
import com.church.presenter.churchpresentermobile.model.CanvasPage
import com.church.presenter.churchpresentermobile.model.CanvasPoint
import com.church.presenter.churchpresentermobile.model.CanvasShape
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.CanvasToolOptions
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.model.SelectOptions
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * What the select tool decides about a touch: what it landed on, what a tap does
 * with that, and what a drag moves, resizes or turns.
 */
class CanvasSelectDecisionsTest {

    private val picture =
        CanvasElement.Image("pic", x = 100f, y = 100f, width = 200f, height = 100f, fileName = "a.jpg")
    private val shape = CanvasElement.Shape(
        "shape",
        x = 400f,
        y = 100f,
        width = 100f,
        height = 100f,
        shape = CanvasShape.ROUNDED,
        ink = CanvasInk.SKY,
        group = "g",
    )
    private val label = CanvasElement.Text("label", x = 400f, y = 250f, text = "Psalm 23", group = "g")
    private val stroke = CanvasElement.Ink(
        "stroke",
        x = 0f,
        y = 0f,
        pathData = "M100 300 L300 300",
        ink = CanvasInk.RED,
        width = 4f,
    )
    private val rub = CanvasElement.Ink(
        "rub",
        x = 0f,
        y = 0f,
        pathData = "M150 125 L170 125",
        ink = CanvasInk.RED,
        width = 10f,
        kind = InkKind.ERASER,
    )
    private val note = CanvasElement.Sticky("note", x = 600f, y = 100f, width = 100f, height = 100f, text = "Hi")
    private val ghost = CanvasElement.Image(
        "ghost",
        x = 800f,
        y = 100f,
        width = 100f,
        height = 100f,
        fileName = "b.jpg",
        hidden = true,
    )
    private val fixed = CanvasElement.Image(
        "fixed",
        x = 100f,
        y = 400f,
        width = 100f,
        height = 100f,
        fileName = "c.jpg",
        locked = true,
    )

    private val boxes = mapOf(
        "pic" to CanvasBounds(100f, 100f, 300f, 200f),
        "shape" to CanvasBounds(400f, 100f, 500f, 200f),
        "label" to CanvasBounds(400f, 250f, 500f, 290f),
        "stroke" to CanvasBounds(100f, 280f, 300f, 320f),
        "rub" to CanvasBounds(145f, 120f, 175f, 130f),
        "note" to CanvasBounds(600f, 100f, 700f, 200f),
        "ghost" to CanvasBounds(800f, 100f, 900f, 200f),
        "fixed" to CanvasBounds(100f, 400f, 200f, 500f),
    )
    private val measure: (CanvasElement) -> CanvasBounds = { boxes.getValue(it.id) }
    private val paths = InkPaths()

    private fun state(
        vararg selected: String,
        elements: List<CanvasElement> = listOf(picture, shape, label, stroke, rub, note, ghost, fixed),
        select: SelectOptions = SelectOptions(snapToGrid = false, smartGuides = false),
        editing: String? = null,
    ) = CanvasUiState(
        document = CanvasDocument(pages = listOf(CanvasPage(elements))),
        tool = CanvasTool.SELECT,
        selectedIds = selected.toList(),
        editingId = editing,
        options = CanvasToolOptions(select = select),
    )

    private fun grabAt(state: CanvasUiState, x: Float, y: Float) = grab(state, CanvasPoint(x, y), measure, paths)

    // What a touch lands on.

    @Test
    fun `a touch on a corner of the selected picture grabs that handle`() {
        assertEquals(Grab.Handle(0, "pic", boxes.getValue("pic"), 0f), grabAt(state("pic"), 100f, 100f))
        assertEquals(Grab.Handle(3, "pic", boxes.getValue("pic"), 0f), grabAt(state("pic"), 305f, 150f))
    }

    @Test
    fun `a touch above the selected picture grabs the knob that turns it`() {
        val knob = grabAt(state("pic"), 200f, 100f - KNOB_CENTRE)

        assertEquals(Grab.Knob("pic", CanvasPoint(200f, 150f), 0f), knob)
    }

    @Test
    fun `the handles of a turned picture are found where they are drawn`() {
        val turned = picture.copy(angle = 90f)
        val scene = state("pic", elements = listOf(turned))

        // The top-left corner, turned a quarter clockwise about the middle, is drawn at (250, 50).
        assertEquals(Grab.Handle(0, "pic", boxes.getValue("pic"), 90f), grabAt(scene, 250f, 50f))
    }

    @Test
    fun `a text box has a knob but no handles`() {
        val scene = state("label")

        assertEquals(Grab.Element("label"), grabAt(scene, 400f, 250f), "its corner is just the box")
        assertEquals(Grab.Knob("label", CanvasPoint(450f, 270f), 0f), grabAt(scene, 450f, 250f - KNOB_CENTRE))
    }

    @Test
    fun `a locked selection offers no handles`() {
        val scene = state("fixed", select = SelectOptions(selectLocked = true, snapToGrid = false, smartGuides = false))

        assertEquals(Grab.Element("fixed"), grabAt(scene, 100f, 400f))
    }

    @Test
    fun `a touch picks the element under it and never an eraser mark above it`() {
        assertEquals(Grab.Element("pic"), grabAt(state(), 160f, 125f))
    }

    @Test
    fun `a stroke is picked along its line and not elsewhere in its box`() {
        assertEquals(Grab.Element("stroke"), grabAt(state(), 200f, 305f))
        assertEquals(Grab.Nothing, grabAt(state(), 200f, 318f))
    }

    @Test
    fun `hidden and locked elements are not picked`() {
        assertEquals(Grab.Nothing, grabAt(state(), 850f, 150f))
        assertEquals(Grab.Nothing, grabAt(state(), 150f, 450f))
    }

    @Test
    fun `a locked element is picked when select is allowed locked elements`() {
        val scene = state(select = SelectOptions(selectLocked = true))

        assertEquals(Grab.Element("fixed"), grabAt(scene, 150f, 450f))
    }

    @Test
    fun `select can pick everything shown except eraser marks and locked elements`() {
        assertEquals(listOf("pic", "shape", "label", "stroke", "note"), pickable(state()).map { it.id })
    }

    // What a tap does.

    private class Recorder {
        val intents = mutableListOf<CanvasIntent>()
        val onIntent: (CanvasIntent) -> Unit = { intents += it }
    }

    @Test
    fun `a tap on the knob turns the element a quarter`() {
        val recorder = Recorder()

        val knob = Grab.Knob("pic", CanvasPoint(0f, 0f), 30f)

        val remembered = tapped(state("pic"), knob, Tap(false, 1L), null, recorder.onIntent)

        assertEquals(listOf<CanvasIntent>(CanvasIntent.Rotate("pic", 120f)), recorder.intents)
        assertNull(remembered)
    }

    @Test
    fun `a tap on a handle does nothing`() {
        val recorder = Recorder()

        tapped(state("pic"), Grab.Handle(0, "pic", boxes.getValue("pic"), 0f), Tap(false, 1L), null, recorder.onIntent)

        assertTrue(recorder.intents.isEmpty())
    }

    @Test
    fun `a tap on empty board stops typing and clears the selection`() {
        val recorder = Recorder()

        tapped(state("pic"), Grab.Nothing, Tap(false, 1L), null, recorder.onIntent)

        assertEquals(listOf(CanvasIntent.FinishEditing, CanvasIntent.Select(null)), recorder.intents)
    }

    @Test
    fun `a long press adds to the selection and is not remembered as a tap`() {
        val recorder = Recorder()

        val remembered = tapped(state("pic"), Grab.Element("note"), Tap(true, 1L), null, recorder.onIntent)

        assertEquals(listOf<CanvasIntent>(CanvasIntent.ToggleSelect("note")), recorder.intents)
        assertNull(remembered)
    }

    @Test
    fun `a tap selects the element and is remembered for a double tap`() {
        val recorder = Recorder()

        val remembered = tapped(state(), Grab.Element("pic"), Tap(false, 500L), null, recorder.onIntent)

        assertEquals(listOf(CanvasIntent.FinishEditing, CanvasIntent.Select("pic")), recorder.intents)
        assertEquals("pic" to 500L, remembered)
    }

    @Test
    fun `a tap on the box being typed in keeps typing`() {
        val recorder = Recorder()

        tapped(state(editing = "pic"), Grab.Element("pic"), Tap(false, 1L), null, recorder.onIntent)

        assertEquals(listOf<CanvasIntent>(CanvasIntent.Select("pic")), recorder.intents)
    }

    @Test
    fun `a quick second tap on a note starts typing into it`() {
        val recorder = Recorder()

        tapped(state(), Grab.Element("note"), Tap(false, 1_200L), "note" to 1_000L, recorder.onIntent)

        assertEquals(listOf<CanvasIntent>(CanvasIntent.StartEditing("note")), recorder.intents)
    }

    @Test
    fun `a slow second tap on an unselected note only selects it`() {
        val recorder = Recorder()

        tapped(state(), Grab.Element("note"), Tap(false, 2_000L), "note" to 1_000L, recorder.onIntent)

        assertEquals(listOf(CanvasIntent.FinishEditing, CanvasIntent.Select("note")), recorder.intents)
    }

    @Test
    fun `a tap on the note already selected starts typing however slow`() {
        val recorder = Recorder()

        tapped(state("note"), Grab.Element("note"), Tap(false, 9_000L), null, recorder.onIntent)

        assertEquals(listOf<CanvasIntent>(CanvasIntent.StartEditing("note")), recorder.intents)
    }

    @Test
    fun `a quick second tap on a picture does not type into it`() {
        val recorder = Recorder()

        tapped(state("pic"), Grab.Element("pic"), Tap(false, 1_100L), "pic" to 1_000L, recorder.onIntent)

        assertEquals(listOf(CanvasIntent.FinishEditing, CanvasIntent.Select("pic")), recorder.intents)
    }

    @Test
    fun `a quick tap on another element is not a double tap`() {
        val recorder = Recorder()

        tapped(state(), Grab.Element("label"), Tap(false, 1_100L), "note" to 1_000L, recorder.onIntent)

        assertEquals(listOf(CanvasIntent.FinishEditing, CanvasIntent.Select("label")), recorder.intents)
    }

    // What a drag does.

    private fun drag(
        state: CanvasUiState,
        grab: Grab,
        recorder: Recorder,
        origin: CanvasPoint = CanvasPoint(150f, 150f),
    ) = SelectDrag(state, grab, origin, measure, recorder.onIntent, SESSION)

    @Test
    fun `dragging part of the selection moves the whole selection`() {
        val recorder = Recorder()
        val drag = drag(state("pic", "note"), Grab.Element("pic"), recorder)

        drag.begin()
        drag.to(CanvasPoint(160f, 155f))
        drag.to(CanvasPoint(160f, 155f))
        drag.to(CanvasPoint(165f, 155f))

        assertEquals(
            listOf<CanvasIntent>(
                CanvasIntent.Move(listOf("pic", "note"), 10f, 5f, SESSION),
                CanvasIntent.Move(listOf("pic", "note"), 5f, 0f, SESSION),
            ),
            recorder.intents,
            "a move to where it already is sends nothing",
        )
    }

    @Test
    fun `dragging an unselected element selects it and moves it with its group`() {
        val recorder = Recorder()
        val drag = drag(state("pic"), Grab.Element("shape"), recorder)

        drag.begin()
        drag.to(CanvasPoint(170f, 150f))

        assertEquals(
            listOf(CanvasIntent.Select("shape"), CanvasIntent.Move(listOf("shape", "label"), 20f, 0f, SESSION)),
            recorder.intents,
        )
    }

    @Test
    fun `a locked element in the selection stays where it is`() {
        val recorder = Recorder()
        val drag = drag(state("pic", "fixed"), Grab.Element("pic"), recorder)

        drag.begin()
        drag.to(CanvasPoint(170f, 150f))

        assertEquals(listOf<CanvasIntent>(CanvasIntent.Move(listOf("pic"), 20f, 0f, SESSION)), recorder.intents)
    }

    @Test
    fun `smart guides line a dragged picture up with another element`() {
        val recorder = Recorder()
        val guided = SelectOptions(snapToGrid = false, smartGuides = true)
        val drag = drag(state("pic", select = guided), Grab.Element("pic"), recorder)

        drag.begin()
        drag.to(CanvasPoint(200f, 153f))

        // Its top lands 3 dp under the shape's and the note's, and is pulled level with them.
        assertEquals(listOf<CanvasIntent>(CanvasIntent.Move(listOf("pic"), 50f, 0f, SESSION)), recorder.intents)
    }

    @Test
    fun `a move before the drag has begun does nothing`() {
        val recorder = Recorder()

        drag(state("pic"), Grab.Element("pic"), recorder).to(CanvasPoint(200f, 200f))

        assertTrue(recorder.intents.isEmpty())
    }

    @Test
    fun `dragging a handle resizes from the box the drag started with`() {
        val recorder = Recorder()
        val corner = Grab.Handle(4, "pic", boxes.getValue("pic"), 0f)
        val drag = drag(state("pic"), corner, recorder, CanvasPoint(300f, 200f))

        drag.begin()
        drag.to(CanvasPoint(320f, 210f))

        assertEquals(
            listOf<CanvasIntent>(CanvasIntent.Resize("pic", CanvasBounds(100f, 100f, 320f, 210f), SESSION)),
            recorder.intents,
        )
    }

    @Test
    fun `dragging the knob turns the element only when the snapped angle changes`() {
        val recorder = Recorder()
        val centre = CanvasPoint(200f, 150f)
        val drag = drag(state("pic"), Grab.Knob("pic", centre, 0f), recorder, CanvasPoint(200f, 113f))

        drag.to(CanvasPoint(202f, 50f))
        drag.to(CanvasPoint(300f, 150f))
        drag.to(CanvasPoint(300f, 152f))
        drag.to(CanvasPoint(200f, 50f))

        assertEquals(
            listOf<CanvasIntent>(CanvasIntent.Rotate("pic", 90f, SESSION), CanvasIntent.Rotate("pic", 0f, SESSION)),
            recorder.intents,
        )
    }

    @Test
    fun `a drag that grabbed nothing moves nothing`() {
        val recorder = Recorder()
        val drag = drag(state("pic"), Grab.Nothing, recorder)

        drag.begin()
        drag.to(CanvasPoint(400f, 400f))

        assertTrue(recorder.intents.isEmpty())
    }

    @Test
    fun `a box dragged on empty board selects only what it wholly encloses`() {
        val recorder = Recorder()

        drag(state(), Grab.Nothing, recorder).finishMarquee(listOf(CanvasPoint(90f, 90f), CanvasPoint(450f, 210f)))

        // The picture is inside, the eraser mark over it is never picked, and the shape sticks out.
        assertEquals(listOf<CanvasIntent>(CanvasIntent.SelectMany(listOf("pic"))), recorder.intents)
    }

    private companion object {
        const val SESSION = 7
    }
}
