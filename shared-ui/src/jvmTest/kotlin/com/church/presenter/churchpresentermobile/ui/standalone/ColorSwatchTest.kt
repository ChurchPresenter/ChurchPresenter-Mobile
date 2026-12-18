package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The swatch beside a color setting: tapping it opens the picker, whether a color
 * is set yet or not. An unset color must not leave a swatch that cannot be pressed.
 */
@OptIn(ExperimentalTestApi::class)
class ColorSwatchTest {

    private fun pressesFor(color: Color?): Int {
        var opened = 0
        runComposeUiTest {
            showScreen { ColorSwatch(color, onClick = { opened++ }, modifier = Modifier.testTag(SWATCH)) }
            onNodeWithTag(SWATCH).performClick()
        }
        return opened
    }

    @Test
    fun aSwatchWithAColorOpensThePicker() {
        assertEquals(1, pressesFor(Color(0xFF2A1D5E)))
    }

    @Test
    fun aSwatchWithNoColorYetStillOpensThePicker() {
        assertEquals(1, pressesFor(null))
    }

    private companion object {
        const val SWATCH = "swatch"
    }
}
