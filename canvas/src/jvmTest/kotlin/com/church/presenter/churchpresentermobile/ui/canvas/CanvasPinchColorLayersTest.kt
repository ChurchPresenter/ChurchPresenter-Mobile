package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasInk
import com.church.presenter.churchpresentermobile.model.CanvasPage
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_color_custom
import com.church.presenter.churchpresentermobile.strings.canvas_layer_arrow
import com.church.presenter.churchpresentermobile.strings.canvas_layer_eraser
import com.church.presenter.churchpresentermobile.strings.settings_save
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.standalone.COLOR_PICKER
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Two-finger zoom on the board, mixing a color of one's own, and how the layers name strokes. */
@OptIn(ExperimentalTestApi::class)
class CanvasPinchColorLayersTest {

    private fun words(resource: StringResource) = runBlocking { getString(resource) }

    @Test
    fun spreadingTwoFingersZoomsIn() = runComposeUiTest {
        val vm = showCanvas()
        onBoard {
            val middle = center
            pinch(
                start0 = middle - Offset(40f, 0f),
                end0 = middle - Offset(160f, 0f),
                start1 = middle + Offset(40f, 0f),
                end1 = middle + Offset(160f, 0f),
            )
        }
        waitForIdle()
        assertTrue(vm.state.value.zoom > 100, "zoom went from 100 to ${vm.state.value.zoom}")
    }

    @Test
    fun savingAMixedColorMakesItThePensInk() = runComposeUiTest {
        val vm = showCanvas()
        pick(CanvasTool.PEN)
        val swatch = hasContentDescription(words(Res.string.canvas_color_custom))
        val inPanel = hasAnyAncestor(hasTestTag(CanvasTags.OPTIONS))
        onNode(swatch and inPanel).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertTrue(exists(COLOR_PICKER), "the custom swatch opens the picker")

        onNodeWithText(words(Res.string.settings_save)).performClick()
        waitForIdle()

        val mixed = assertNotNull(vm.state.value.options.pen.custom, "the picked color is the pen's now")
        assertFalse(exists(COLOR_PICKER), "and the picker has closed")
        assertTrue(exists(CanvasTags.mix(mixed)), "the mix is offered again in the row")
    }

    @Test
    fun theLayersNameAnArrowAndAnEraserStrokeForWhatTheyAre() = runComposeUiTest {
        val strokes = listOf(InkKind.ARROW, InkKind.ERASER).map { kind ->
            CanvasElement.Ink(
                id = kind.name,
                x = 0f,
                y = 0f,
                pathData = "M0 0 L40 0",
                ink = CanvasInk.RED,
                width = 4f,
                kind = kind,
            )
        }
        showCanvas(CanvasDocument(pages = listOf(CanvasPage(strokes))))
        click(CanvasTags.LAYERS)

        strokes.forEach { assertTrue(exists(CanvasTags.layer(it.id)), it.id) }
        onNodeWithText(words(Res.string.canvas_layer_arrow)).assertExists()
        onNodeWithText(words(Res.string.canvas_layer_eraser)).assertExists()
    }
}
