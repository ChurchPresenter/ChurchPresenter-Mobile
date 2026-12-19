package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test

/** A dialog body taller than its room must still let the reader reach the end of it. */
@OptIn(ExperimentalTestApi::class)
class ScrollingDialogBodyTest {

    private fun ComposeUiTest.showBody(lines: Int) = showScreen {
        Box(Modifier.size(200.dp)) {
            ScrollingDialogBody(Modifier, Arrangement.Center) {
                repeat(lines) { Text("Line $it", Modifier.height(50.dp).testTag("line:$it")) }
            }
        }
    }

    @Test
    fun theEndOfALongBodyCanBeScrolledTo() = runComposeUiTest {
        showBody(lines = 10)
        onNodeWithTag("line:9").assertIsNotDisplayed()

        onNodeWithTag("line:9").performScrollTo()

        onNodeWithTag("line:9").assertIsDisplayed()
    }

    @Test
    fun aBodyThatFitsShowsAllOfIt() = runComposeUiTest {
        showBody(lines = 2)

        onNodeWithTag("line:0").assertIsDisplayed()
        onNodeWithTag("line:1").assertIsDisplayed()
    }
}
