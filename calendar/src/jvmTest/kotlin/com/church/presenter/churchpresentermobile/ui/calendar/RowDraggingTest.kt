package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Dragging a row by its handle, or by a long press anywhere on it, moves it once, when it is let go. */
@OptIn(ExperimentalTestApi::class)
class RowDraggingTest {

    private val moves = mutableListOf<Pair<Int, Int>>()

    private fun ComposeUiTest.show() = showScreen {
        val actions = RunOfShowActions(
            rows = RowListActions({ _, _, _ -> }, {}, {}, { from, to -> moves += from to to }),
            onArmed = {},
            onCopy = {},
            onUpdateService = {},
            onDelete = {},
        )
        RunOfShowScreen(CalendarFixtures.service, CalendarFixtures.sources(), { "new" }, actions)
    }

    private fun ComposeUiTest.onRow(id: String, gesture: TouchInjectionScope.() -> Unit) {
        onNodeWithTag(CalendarTags.row(id)).performTouchInput(gesture)
        waitForIdle()
    }

    private fun TouchInjectionScope.dragBy(rows: Float) = repeat(DRAG_STEPS) {
        moveBy(Offset(0f, height * rows / DRAG_STEPS))
    }

    /** Over the handle, at the row's leading edge. */
    private val TouchInjectionScope.handle get() = Offset(HANDLE_X, centerY)

    @Test
    fun draggingTheHandleDownMovesTheRowPastTheNext() = runComposeUiTest {
        show()
        onRow("r2") {
            down(handle)
            dragBy(1.5f)
            up()
        }
        assertEquals(listOf(1 to 2), moves)
    }

    @Test
    fun draggingTheHandleUpMovesTheRowBeforeTheLast() = runComposeUiTest {
        show()
        onRow("r3") {
            down(handle)
            dragBy(-1.3f)
            up()
        }
        assertEquals(listOf(2 to 1), moves)
    }

    @Test
    fun aLongPressAnywhereOnTheRowDragsItToo() = runComposeUiTest {
        show()
        onRow("r2") { down(center) }
        mainClock.advanceTimeBy(LONG_PRESS_MS)
        onRow("r2") {
            dragBy(1.2f)
            up()
        }
        assertEquals(listOf(1 to 2), moves)
    }

    @Test
    fun aSmallDragPutsTheRowBackWhereItWas() = runComposeUiTest {
        show()
        onRow("r2") {
            down(handle)
            dragBy(0.4f)
            up()
        }
        assertTrue(moves.isEmpty())
    }

    @Test
    fun aCancelledDragMovesNothing() = runComposeUiTest {
        show()
        onRow("r2") {
            down(handle)
            dragBy(1.5f)
            cancel()
        }
        assertTrue(moves.isEmpty())
    }

    private companion object {
        const val DRAG_STEPS = 12
        const val HANDLE_X = 16f
        const val LONG_PRESS_MS = 800L
    }
}
