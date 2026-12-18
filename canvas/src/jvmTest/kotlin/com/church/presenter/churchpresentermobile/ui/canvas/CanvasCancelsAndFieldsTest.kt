package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_cancel
import com.church.presenter.churchpresentermobile.strings.canvas_color_custom
import com.church.presenter.churchpresentermobile.strings.qa_admin_cancel
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.standalone.COLOR_PICKER
import com.church.presenter.churchpresentermobile.ui.textField
import com.church.presenter.churchpresentermobile.viewmodel.CanvasChrome
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasViewModel
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Changing one's mind: Cancel in each of the canvas's dialogs leaves everything as it
 * was. And the Transform numbers the other tests leave out: Y, height and vertical skew.
 */
@OptIn(ExperimentalTestApi::class)
class CanvasCancelsAndFieldsTest {

    private fun words(resource: StringResource) = runBlocking { getString(resource) }

    private fun ComposeUiTest.type(tag: String, value: String) {
        textField(tag).performTextReplacement(value)
        textField(tag).performImeAction()
        waitForIdle()
    }

    private fun CanvasViewModel.shape() =
        state.value.page.elements.first { it.id == Sample.SHAPE } as CanvasElement.Shape

    @Test
    fun cancellingARenameKeepsTheTitle() = runComposeUiTest {
        val vm = showCanvas()
        val before = vm.state.value.document
        click(CanvasTags.MORE)
        click(CanvasTags.MENU_RENAME)
        textField(CanvasTags.RENAME_FIELD).performTextReplacement("Never kept")

        onNode(hasText(words(Res.string.canvas_cancel))).performClick()
        waitForIdle()

        assertFalse(exists(CanvasTags.RENAME_FIELD), "the dialog has gone")
        assertEquals(before, vm.state.value.document)
    }

    @Test
    fun cancellingClearCanvasClearsNothing() = runComposeUiTest {
        val vm = showCanvas()
        click(CanvasTags.MORE)
        click(CanvasTags.MENU_CLEAR_CANVAS)

        onNode(hasText(words(Res.string.canvas_cancel))).performClick()
        waitForIdle()

        assertFalse(exists(CanvasTags.CLEAR_CANVAS_CONFIRM))
        assertEquals(sampleCanvas(), vm.state.value.document)
    }

    @Test
    fun cancellingThePickerMixesNothing() = runComposeUiTest {
        val vm = showCanvas()
        pick(CanvasTool.PEN)
        val swatch = hasContentDescription(words(Res.string.canvas_color_custom))
        val inPanel = hasAnyAncestor(hasTestTag(CanvasTags.OPTIONS))
        onNode(swatch and inPanel).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()

        onNode(hasText(words(Res.string.qa_admin_cancel)) and hasAnyAncestor(hasTestTag(COLOR_PICKER)))
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()

        assertFalse(exists(COLOR_PICKER))
        assertNull(vm.state.value.options.pen.custom)
        assertEquals(emptyList(), vm.state.value.options.mixedInks)
    }

    @Test
    fun typingYAndHeightMoveAndResizeTheShape() = runComposeUiTest {
        val vm = showCanvas()
        vm.given(CanvasIntent.Select(Sample.SHAPE))
        pick(CanvasTool.SELECT)

        type(CanvasTags.TRANSFORM_Y, "420")
        type(CanvasTags.TRANSFORM_HEIGHT, "90")
        type(CanvasTags.TRANSFORM_SKEW_Y, "15")

        assertEquals(420f, vm.shape().y)
        assertEquals(90f, vm.shape().height)
        assertEquals(15f, vm.state.value.options.shapes.skewY)
    }

    @Test
    fun theToolLeftOnATuckedRailStillOpensItsOptions() = runComposeUiTest {
        val vm = showCanvas()
        vm.given(CanvasIntent.PickTool(CanvasTool.PEN), CanvasIntent.CloseOptions)
        click(CanvasTags.chrome(CanvasChrome.RAIL, minimized = false))
        assertFalse(vm.state.value.optionsOpen)

        onNode(hasTestTag(CanvasTags.tool(CanvasTool.PEN)) and hasAnyAncestor(hasTestTag(CanvasTags.MINIMIZED_RAIL)))
            .performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()

        assertTrue(vm.state.value.optionsOpen, "pressing the tool in hand opens its options, tucked or not")
        assertEquals(CanvasTool.PEN, vm.state.value.tool)
    }
}
