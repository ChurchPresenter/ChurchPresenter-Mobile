package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.EraserMode
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The touches the other gesture tests leave out: a tap with the tools that are
 * usually dragged, the pixel and area erasers, and dragging a row of the Layers
 * panel by its handle to change the drawing order.
 */
@OptIn(ExperimentalTestApi::class)
class CanvasGestureEdgesTest {

    private fun CanvasViewModel.ids() = state.value.page.elements.map { it.id }

    private fun CanvasViewModel.eraseWith(mode: EraserMode) {
        given(CanvasIntent.PickTool(CanvasTool.ERASER), CanvasIntent.CloseOptions)
        val options = state.value.options
        given(CanvasIntent.SetOptions(options.copy(eraser = options.eraser.copy(mode = mode))))
    }

    @Test
    fun aTapWithTheShapeToolPlacesADefaultShapeCentredOnIt() = runComposeUiTest {
        val vm = showCanvas()
        vm.given(CanvasIntent.PickTool(CanvasTool.SHAPES), CanvasIntent.CloseOptions)

        onBoard { click(page(650f, 560f)) }

        val shape = vm.state.value.page.elements.last() as CanvasElement.Shape
        assertEquals(650f, shape.x + shape.width / 2)
        assertEquals(560f, shape.y + shape.height / 2)
    }

    @Test
    fun aTapWithTheLineToolPlacesALineFromIt() = runComposeUiTest {
        val vm = showCanvas()
        vm.given(CanvasIntent.PickTool(CanvasTool.LINE), CanvasIntent.CloseOptions)
        val before = vm.state.value.page.elements.size

        onBoard { click(page(600f, 600f)) }

        assertEquals(before + 1, vm.state.value.page.elements.size)
        val line = vm.state.value.page.elements.last()
        assertTrue(line is CanvasElement.Ink && line.kind == InkKind.ARROW)
    }

    @Test
    fun aTapWithThePenLeavesADot() = runComposeUiTest {
        val vm = showCanvas()
        val before = vm.state.value.page.elements.size

        onBoard { click(page(600f, 600f)) }

        assertEquals(before + 1, vm.state.value.page.elements.size)
        val dot = vm.state.value.page.elements.last()
        assertTrue(dot is CanvasElement.Ink && dot.kind == InkKind.PEN)
    }

    @Test
    fun aTapWithTheTextToolOnATextBoxTypesIntoIt() = runComposeUiTest {
        val vm = showCanvas()
        vm.given(CanvasIntent.PickTool(CanvasTool.TEXT), CanvasIntent.CloseOptions)
        val before = vm.ids()

        onBoard { click(page(170f, 55f)) }

        assertEquals(before, vm.ids(), "no new box")
        assertEquals(Sample.TITLE, vm.state.value.editingId)
    }

    @Test
    fun aDragWithTheImageToolPlacesThePictureWhereItStarted() = runComposeUiTest {
        val vm = showCanvas()
        vm.given(CanvasIntent.PickTool(CanvasTool.IMAGE), CanvasIntent.CloseOptions)

        onBoard { dragOnPage(500f, 600f, 560f, 640f) }

        val image = vm.state.value.page.elements.last() as CanvasElement.Image
        assertEquals(500f, image.x + image.width / 2)
    }

    @Test
    fun aTapWithTheLassoClearsTheSelection() = runComposeUiTest {
        val vm = showCanvas()
        vm.given(CanvasIntent.Select(Sample.IMAGE), CanvasIntent.PickTool(CanvasTool.LASSO), CanvasIntent.CloseOptions)

        onBoard { click(page(650f, 600f)) }

        assertEquals(emptyList(), vm.state.value.selectedIds)
    }

    @Test
    fun aTapWithTheStrokeEraserTakesAwayTheStrokeUnderIt() = runComposeUiTest {
        val vm = showCanvas()
        vm.eraseWith(EraserMode.STROKE)

        onBoard { click(page(650f, 600f)) }
        assertEquals(sampleCanvas().pages[0].elements.map { it.id }, vm.ids(), "a tap on empty board takes nothing")

        onBoard { click(page(630f, 200f)) }
        assertTrue(Sample.INK !in vm.ids())
        assertTrue(Sample.HIGHLIGHT in vm.ids())
    }

    @Test
    fun aTapWithTheAreaEraserTakesAwayTheStrokeUnderIt() = runComposeUiTest {
        val vm = showCanvas()
        vm.eraseWith(EraserMode.AREA)

        onBoard { click(page(630f, 200f)) }

        assertTrue(Sample.INK !in vm.ids())
        assertTrue(Sample.SHAPE in vm.ids())
    }

    @Test
    fun thePixelEraserPaintsAnEraserMarkAndTakesNothingAway() = runComposeUiTest {
        val vm = showCanvas()
        vm.eraseWith(EraserMode.PIXEL)
        val before = vm.ids()

        onBoard { dragOnPage(560f, 200f, 700f, 200f) }
        onBoard { click(page(600f, 600f)) }

        val added = vm.state.value.page.elements.drop(before.size)
        assertEquals(before, vm.ids().take(before.size), "everything is still there")
        assertEquals(2, added.size, "the drag and the tap each leave a mark")
        assertTrue(added.all { it is CanvasElement.Ink && it.kind == InkKind.ERASER })
    }

    /** Drags the Layers row of [id] by its handle, [rows] rows down (negative for up). */
    private fun ComposeUiTest.dragLayer(id: String, rows: Float, onHandle: Boolean = true) =
        onNodeWithTag(CanvasTags.layer(id)).performTouchInput {
            val x = if (onHandle) HANDLE_X.dp.toPx() else centerX
            swipe(Offset(x, centerY), Offset(x, centerY + height * rows), durationMillis = DRAG_MS)
        }

    @Test
    fun draggingTheBottomLayerUpOneRowRaisesItOneStep() = runComposeUiTest {
        val vm = showCanvas()
        click(CanvasTags.LAYERS)

        dragLayer(Sample.TITLE, rows = -1f)

        assertEquals(
            listOf(Sample.INK, Sample.TITLE, Sample.HIGHLIGHT, Sample.IMAGE, Sample.SHAPE, Sample.NOTE),
            vm.ids(),
        )
    }

    @Test
    fun draggingTheTopLayerDownOneRowLowersItOneStep() = runComposeUiTest {
        val vm = showCanvas()
        click(CanvasTags.LAYERS)

        dragLayer(Sample.NOTE, rows = 1f)

        assertEquals(
            listOf(Sample.TITLE, Sample.INK, Sample.HIGHLIGHT, Sample.IMAGE, Sample.NOTE, Sample.SHAPE),
            vm.ids(),
        )
    }

    @Test
    fun draggingALayerRowAwayFromItsHandleKeepsTheOrder() = runComposeUiTest {
        val vm = showCanvas()
        click(CanvasTags.LAYERS)

        dragLayer(Sample.NOTE, rows = 1f, onHandle = false)

        assertEquals(sampleCanvas().pages[0].elements.map { it.id }, vm.ids())
    }

    private companion object {
        /** Inside the strip down a layer row's leading edge that drags it. */
        const val HANDLE_X = 12f
        const val DRAG_MS = 300L
    }
}
