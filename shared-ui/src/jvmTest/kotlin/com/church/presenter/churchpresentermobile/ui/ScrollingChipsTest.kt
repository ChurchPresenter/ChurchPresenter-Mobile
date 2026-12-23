package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test

private const val ROW = "row"

/** A row of chips too long for its line: an arrow leads to the ones out of sight. */
@OptIn(ExperimentalTestApi::class)
class ScrollingChipsTest {

    private fun ComposeUiTest.showChips(count: Int, direction: LayoutDirection = LayoutDirection.Ltr) = showScreen {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            ScrollingChips(Modifier.width(200.dp).testTag(ROW)) {
                repeat(count) { Box(Modifier.width(80.dp).height(32.dp).testTag("chip$it")) { Text("Chip $it") } }
            }
        }
    }

    private fun ComposeUiTest.pressEdge(end: Boolean) {
        onNodeWithTag(ROW).performTouchInput { click(if (end) centerRight.copy(x = right - 4f) else centerLeft) }
        waitForIdle()
    }

    @Test
    fun theArrowsReachTheHiddenChipsAndComeBack() = runComposeUiTest {
        showChips(count = 4)
        onNodeWithTag("chip3").assertIsNotDisplayed()

        repeat(3) { pressEdge(end = true) }
        onNodeWithTag("chip3").assertIsDisplayed()
        onNodeWithTag("chip0").assertIsNotDisplayed()

        repeat(3) { pressEdge(end = false) }
        onNodeWithTag("chip0").assertIsDisplayed()
    }

    @Test
    fun rightToLeftTheHiddenChipsAreOnTheLeft() = runComposeUiTest {
        showChips(count = 4, direction = LayoutDirection.Rtl)
        onNodeWithTag("chip3").assertIsNotDisplayed()

        repeat(3) { pressEdge(end = false) }

        onNodeWithTag("chip3").assertIsDisplayed()
    }

    @Test
    fun aRowThatFitsStaysPut() = runComposeUiTest {
        showChips(count = 2)

        pressEdge(end = true)

        onNodeWithTag("chip0").assertIsDisplayed()
        onNodeWithTag("chip1").assertIsDisplayed()
    }

    @Test
    fun aRowThatGrowsStartsToScroll() = runComposeUiTest {
        var count by mutableStateOf(2)
        var gap by mutableStateOf(4.dp)
        showScreen {
            ScrollingChips(Modifier.width(200.dp).testTag(ROW), gap) {
                repeat(count) { Box(Modifier.width(80.dp).height(32.dp).testTag("chip$it")) { Text("Chip $it") } }
            }
        }

        count = 4
        gap = 8.dp
        waitForIdle()
        onNodeWithTag("chip3").assertIsNotDisplayed()
        repeat(3) { pressEdge(end = true) }

        onNodeWithTag("chip3").assertIsDisplayed()
    }
}
