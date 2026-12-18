package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The scroll thumb drawn by each [verticalScrollbar] overload, composed for real.
 *
 * Where the thumb goes is worked out by the pure functions `ScrollbarThumbTest`
 * covers; this checks the part they cannot — that each modifier hands them the
 * scroll state and actually draws the result. The thumb is the modifier's only
 * output, so the check is the one thing an operator would see: a mark on the
 * trailing edge while there is more to scroll to, and none while it all fits.
 * It compares the edge with the middle of the same row, so no colour or size is
 * written into it.
 */
@OptIn(ExperimentalTestApi::class)
class ScrollbarModifierTest {

    /** Whether anything is drawn on the [leading] and trailing edges that the middle of the row lacks. */
    private fun ComposeUiTest.markedEdges(): Pair<Boolean, Boolean> {
        val pixels = onNodeWithTag(SCROLLER).captureToImage().toPixelMap()
        val middle = pixels.width / 2
        fun marked(x: Int) = (0 until pixels.height).any { y -> pixels[x, y] != pixels[middle, y] }
        return marked(1) to marked(pixels.width - 2)
    }

    private fun ComposeUiTest.showScroller(
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = showScreen {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Box(Modifier.size(200.dp, 400.dp)) { content() }
        }
    }

    @Composable
    private fun Rows(count: Int) {
        repeat(count) { Spacer(Modifier.fillMaxWidth().height(ROW_HEIGHT)) }
    }

    // ── A plain scrolling column ─────────────────────────────────────────

    @Test
    fun `a column that overflows shows a thumb on its trailing edge`() = runComposeUiTest {
        val state = ScrollState(0)
        showScroller {
            Column(Modifier.fillMaxSize().testTag(SCROLLER).verticalScrollWithScrollbar(state)) { Rows(20) }
        }

        assertEquals(false to true, markedEdges())
    }

    @Test
    fun `a column that fits shows no thumb`() = runComposeUiTest {
        val state = ScrollState(0)
        showScroller {
            Column(Modifier.fillMaxSize().testTag(SCROLLER).verticalScrollWithScrollbar(state)) { Rows(2) }
        }

        assertEquals(0, state.maxValue)
        assertEquals(false to false, markedEdges())
    }

    @Test
    fun `the column's thumb stays in view as the content scrolls`() = runComposeUiTest {
        val state = ScrollState(0)
        showScroller {
            Column(
                Modifier.fillMaxSize().testTag(SCROLLER).verticalScrollbar(state).verticalScroll(state),
            ) { Rows(20) }
        }

        onNodeWithTag(SCROLLER).performTouchInput { swipeUp() }
        awaitThat { state.value > 0 }

        assertEquals(false to true, markedEdges())
    }

    @Test
    fun `in a right to left layout the column's thumb is on the left`() = runComposeUiTest {
        val state = ScrollState(0)
        showScroller(LayoutDirection.Rtl) {
            Column(Modifier.fillMaxSize().testTag(SCROLLER).verticalScrollWithScrollbar(state)) { Rows(20) }
        }

        assertEquals(true to false, markedEdges())
    }

    // ── A lazy list ──────────────────────────────────────────────────────

    @Composable
    private fun List(state: LazyListState, count: Int) {
        LazyColumn(state = state, modifier = Modifier.fillMaxSize().testTag(SCROLLER).verticalScrollbar(state)) {
            items(count) { Spacer(Modifier.fillMaxWidth().height(ROW_HEIGHT)) }
        }
    }

    @Test
    fun `a list longer than the screen shows a thumb`() = runComposeUiTest {
        val state = LazyListState()
        showScroller { List(state, 100) }

        assertEquals(false to true, markedEdges())
    }

    @Test
    fun `a list that fits shows no thumb`() = runComposeUiTest {
        val state = LazyListState()
        showScroller { List(state, 3) }

        assertEquals(false to false, markedEdges())
    }

    @Test
    fun `scrolled to the end the list still shows its thumb`() = runComposeUiTest {
        val state = LazyListState()
        showScroller { List(state, 100) }

        onNodeWithTag(SCROLLER).performScrollToIndex(99)
        awaitThat { state.firstVisibleItemIndex > 0 }

        assertTrue(state.layoutInfo.visibleItemsInfo.any { it.index == 99 }, "the last row is on screen")
        assertEquals(false to true, markedEdges())
    }

    @Test
    fun `a list squeezed to no height draws nothing and does not fail`() = runComposeUiTest {
        val state = LazyListState()
        showScreen {
            LazyColumn(state = state, modifier = Modifier.fillMaxWidth().height(0.dp).verticalScrollbar(state)) {
                items(100) { Spacer(Modifier.fillMaxWidth().height(ROW_HEIGHT)) }
            }
        }

        waitForIdle()
        assertEquals(100, state.layoutInfo.totalItemsCount)
        assertEquals(0, state.layoutInfo.viewportSize.height)
    }

    @Test
    fun `in a right to left layout the list's thumb is on the left`() = runComposeUiTest {
        val state = LazyListState()
        showScroller(LayoutDirection.Rtl) { List(state, 100) }

        assertEquals(true to false, markedEdges())
    }

    // ── A lazy grid ──────────────────────────────────────────────────────

    @Composable
    private fun Grid(state: LazyGridState, count: Int) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            state = state,
            modifier = Modifier.fillMaxSize().testTag(SCROLLER).verticalScrollbar(state),
        ) {
            items(count) { Spacer(Modifier.fillMaxWidth().height(ROW_HEIGHT)) }
        }
    }

    @Test
    fun `a grid longer than the screen shows a thumb`() = runComposeUiTest {
        val state = LazyGridState()
        showScroller { Grid(state, 300) }

        assertEquals(false to true, markedEdges())
    }

    @Test
    fun `a grid that fits shows no thumb`() = runComposeUiTest {
        val state = LazyGridState()
        showScroller { Grid(state, 6) }

        assertEquals(false to false, markedEdges())
    }

    @Test
    fun `scrolled to the end the grid still shows its thumb`() = runComposeUiTest {
        val state = LazyGridState()
        showScroller { Grid(state, 300) }

        onNodeWithTag(SCROLLER).performScrollToIndex(299)
        awaitThat { state.firstVisibleItemIndex > 0 }

        assertTrue(state.layoutInfo.visibleItemsInfo.any { it.index == 299 }, "the last cell is on screen")
        assertEquals(false to true, markedEdges())
    }

    @Test
    fun `a grid squeezed to no height draws nothing and does not fail`() = runComposeUiTest {
        val state = LazyGridState()
        showScreen {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                state = state,
                modifier = Modifier.fillMaxWidth().height(0.dp).verticalScrollbar(state),
            ) {
                items(300) { Spacer(Modifier.fillMaxWidth().height(ROW_HEIGHT)) }
            }
        }

        waitForIdle()
        assertEquals(300, state.layoutInfo.totalItemsCount)
        assertEquals(0, state.layoutInfo.viewportSize.height)
    }

    @Test
    fun `in a right to left layout the grid's thumb is on the left`() = runComposeUiTest {
        val state = LazyGridState()
        showScroller(LayoutDirection.Rtl) { Grid(state, 300) }

        assertEquals(true to false, markedEdges())
    }

    private companion object {
        const val SCROLLER = "scroller"
        val ROW_HEIGHT = 100.dp
    }
}
