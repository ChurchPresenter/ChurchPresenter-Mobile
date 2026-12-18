package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.CanvasTool
import com.church.presenter.churchpresentermobile.model.CanvasToolOptions
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_color_custom
import com.church.presenter.churchpresentermobile.strings.canvas_width_medium
import com.church.presenter.churchpresentermobile.strings.canvas_width_thick
import com.church.presenter.churchpresentermobile.strings.canvas_width_thin
import com.church.presenter.churchpresentermobile.strings.settings_save
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.standalone.COLOR_PICKER
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.CanvasViewModel
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * A color mixed in the picker and saved becomes the tool's own, wherever the picker
 * was opened from; and each slider, in a panel or in the dock, moves its tool's setting.
 */
@OptIn(ExperimentalTestApi::class)
class CanvasMixesAndSlidersTest {

    private val custom = runBlocking { getString(Res.string.canvas_color_custom) }
    private val save = runBlocking { getString(Res.string.settings_save) }

    private fun within(tag: String) = hasAnyAncestor(hasTestTag(tag))
    private val slider = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)

    /** Opens the picker from the custom swatch [where], saves its color, and checks the picker closed. */
    private fun ComposeUiTest.mixIn(where: String) {
        onNode(hasContentDescription(custom) and within(where)).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertTrue(exists(COLOR_PICKER), "the custom swatch opens the picker")
        onNodeWithText(save).performClick()
        waitForIdle()
        assertFalse(exists(COLOR_PICKER), "and closes on Save")
    }

    private fun ComposeUiTest.moveEverySlider(where: String, to: Float = HALF_WAY): Int {
        val sliders = onAllNodes(slider and within(where))
        val count = sliders.fetchSemanticsNodes().size
        repeat(count) { i -> sliders[i].performSemanticsAction(SemanticsActions.SetProgress) { it(to) } }
        return count
    }

    private fun CanvasViewModel.out(tool: CanvasTool) = given(CanvasIntent.PickTool(tool), CanvasIntent.CloseOptions)

    @Test
    fun aSavedMixBecomesTheColorOfTheToolWhosePanelItWasMixedIn() = runComposeUiTest {
        val vm = showCanvas()
        MIXING.forEach { (tool, mixOf) ->
            pick(tool)
            mixIn(CanvasTags.OPTIONS)
            assertNotNull(mixOf(vm.state.value.options), "$tool keeps the mixed color")
            pick(tool)
        }
    }

    @Test
    fun aMixFromTheDockIsThePensOrTheHighlightersAndIsOfferedAgain() = runComposeUiTest {
        val vm = showCanvas()
        listOf(
            CanvasTool.PEN to { o: CanvasToolOptions -> o.pen.custom to o.mixedInks },
            CanvasTool.HIGHLIGHTER to { o: CanvasToolOptions -> o.highlighter.custom to o.mixedHighlights },
        ).forEach { (tool, read) ->
            vm.out(tool)
            waitForIdle()
            mixIn(CanvasTags.DOCK)
            val (mixed, mixes) = read(vm.state.value.options)
            assertNotNull(mixed, "$tool draws in the mix")
            assertEquals(mixed, mixes.firstOrNull(), "and the $tool's row offers it first")
        }
    }

    @Test
    fun theDockSetsTheHighlightersWidthAndOpacityAndLeavesThePenAlone() = runComposeUiTest {
        val vm = showCanvas()
        vm.out(CanvasTool.HIGHLIGHTER)
        waitForIdle()
        val before = vm.state.value.options.highlighter

        assertEquals(1, moveEverySlider(CanvasTags.DOCK, to = SOME_OPACITY), "opacity is the dock's slider")
        val widths = THICKNESSES.map { label ->
            onNode(hasContentDescription(runBlocking { getString(label) }) and within(CanvasTags.DOCK))
                .performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            vm.state.value.options.highlighter.width
        }

        val after = vm.state.value.options.highlighter
        assertEquals(SOME_OPACITY, after.opacity)
        assertEquals(widths.sorted(), widths, "thin, medium, thick")
        assertEquals(3, widths.toSet().size, "$widths")
        assertEquals(before.copy(width = after.width, opacity = after.opacity), after, "nothing else moved")
        assertEquals(CanvasToolOptions().pen, vm.state.value.options.pen, "the pen is untouched")
    }

    @Test
    fun everyPanelSliderMovesItsOwnToolsSetting() = runComposeUiTest {
        val vm = showCanvas()
        SLIDING.forEach { (tool, section) ->
            pick(tool)
            val sliders = onAllNodes(slider and within(CanvasTags.OPTIONS))
            val count = sliders.fetchSemanticsNodes().size
            assertTrue(count > 0, "$tool's panel has a slider")
            repeat(count) { i ->
                val before = section(vm.state.value.options)
                sliders[i].performSemanticsAction(SemanticsActions.SetProgress) { it(NEAR_THE_END) }
                waitForIdle()
                assertNotEquals(
                    before,
                    section(vm.state.value.options),
                    "$tool's slider ${i + 1} of $count changed nothing",
                )
            }
            pick(tool)
        }
    }

    private companion object {
        const val HALF_WAY = 0.5f

        /** Off every slider's default, which for a skew is the middle. */
        const val NEAR_THE_END = 0.9f
        const val SOME_OPACITY = 0.3f
        val THICKNESSES = listOf(
            Res.string.canvas_width_thin,
            Res.string.canvas_width_medium,
            Res.string.canvas_width_thick,
        )

        /** The tools whose panel mixes a color, and where each keeps it. */
        val MIXING: List<Pair<CanvasTool, (CanvasToolOptions) -> String?>> = listOf(
            CanvasTool.HIGHLIGHTER to { it.highlighter.custom },
            CanvasTool.SHAPES to { it.shapes.fillCustom },
            CanvasTool.LINE to { it.line.custom },
            CanvasTool.TEXT to { it.text.custom },
        )

        /** The tools whose panel has sliders the pen's test leaves out. */
        val SLIDING: List<Pair<CanvasTool, (CanvasToolOptions) -> Any>> = listOf(
            CanvasTool.HIGHLIGHTER to { it.highlighter },
            CanvasTool.ERASER to { it.eraser },
            CanvasTool.SHAPES to { it.shapes },
            CanvasTool.LINE to { it.line },
            CanvasTool.IMAGE to { it.image },
        )
    }
}
