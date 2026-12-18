package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasInk
import com.church.presenter.churchpresentermobile.model.CanvasPage
import com.church.presenter.churchpresentermobile.model.CanvasShape
import com.church.presenter.churchpresentermobile.model.ShapeFill
import com.church.presenter.churchpresentermobile.model.TextOptions
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_type_here
import com.church.presenter.churchpresentermobile.strings.canvas_waiting_approval
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasUiState
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The words on the page: a bulleted list, a highlighted line, plain body text, a
 * shape's label, and an empty box being typed in.
 */
@OptIn(ExperimentalTestApi::class)
class CanvasTextBoxesTest {

    private fun words(resource: StringResource) = runBlocking { getString(resource) }

    private fun shape(id: String, y: Float, text: String, fill: ShapeFill = ShapeFill.NONE) =
        CanvasElement.Shape(id, 100f, y, 300f, 160f, CanvasShape.RECTANGLE, CanvasInk.RED, text = text, fill = fill)

    private fun page(vararg elements: CanvasElement) = CanvasDocument(pages = listOf(CanvasPage(elements.toList())))

    @Test
    fun aBulletedBoxPutsABulletBeforeEachLine() = runComposeUiTest {
        showCanvas(page(CanvasElement.Text("t", 100f, 100f, "Grace\nPeace", format = TextOptions(bulleted = true))))
        onNodeWithText("• Grace\n• Peace").assertExists()
    }

    @Test
    fun highlightedAndPlainTextShowTheirWordsAsTyped() = runComposeUiTest {
        showCanvas(
            page(
                CanvasElement.Text("h", 100f, 100f, "Marked", format = TextOptions(highlight = true)),
                CanvasElement.Text("b", 100f, 300f, "Body words"),
            ),
        )
        onNode(hasTestTag(CanvasTags.element("h")) and hasText("Marked"), useUnmergedTree = true).assertExists()
        onNodeWithText("Body words").assertExists()
    }

    @Test
    fun aShapeShowsItsWordsFilledOrNot() = runComposeUiTest {
        showCanvas(
            page(
                shape("f", y = 100f, text = "Filled", fill = ShapeFill.GREEN),
                shape("o", y = 400f, text = "Outline"),
            ),
        )
        onNodeWithText("Filled").assertExists()
        onNodeWithText("Outline").assertExists()
    }

    @Test
    fun anEmptyBoxAsksForWordsAndDoneFinishesIt() = runComposeUiTest {
        val vm = showCanvas(page(CanvasElement.Text("e", 100f, 100f, "")))
        vm.given(CanvasIntent.StartEditing("e"))
        waitForIdle()
        onNodeWithText(words(Res.string.canvas_type_here)).assertExists()

        onNode(hasSetTextAction()).performImeAction()

        assertNull(vm.state.value.editingId)
    }

    @Test
    fun goLiveSaysItIsWaitingWhileTheDesktopDecides() = runComposeUiTest {
        showScreen {
            CanvasEditor(CanvasUiState(awaitingApproval = true), onIntent = {}, onBack = {}, canProject = true)
        }
        onNode(hasTestTag(CanvasTags.GO_LIVE) and hasText(words(Res.string.canvas_waiting_approval)))
            .assertExists()
        assertEquals(1, onAllNodes(hasText(words(Res.string.canvas_waiting_approval))).fetchSemanticsNodes().size)
    }
}
