package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.assertColorNear
import kotlin.test.Test
import kotlin.test.assertEquals

class InteractionStateTest {

    @Test
    fun disabledOutranksEverything() {
        assertEquals(ControlState.Disabled, controlState(false, true, true, true, true))
    }

    @Test
    fun loadingOutranksTheInteractions() {
        assertEquals(ControlState.Loading, controlState(true, true, true, true, true))
    }

    @Test
    fun pressedOutranksFocusAndHover() {
        assertEquals(ControlState.Pressed, controlState(true, false, true, true, true))
    }

    @Test
    fun focusOutranksHover() {
        assertEquals(ControlState.Focused, controlState(true, false, true, false, true))
    }

    @Test
    fun hoverShowsOnlyWithNothingElse() {
        assertEquals(ControlState.Hovered, controlState(true, false, true, false, false))
        assertEquals(ControlState.Rest, controlState(true, false, false, false, false))
    }

    @Test
    fun hoverAndPressLayTheContentAtEightAndTwelvePercent() {
        val white = Color.White
        val ink = Color(0xFF18181B)
        assertColorNear(Color(0xFFEDEDED), stateFill(white, ink, ControlState.Hovered))
        assertColorNear(Color(0xFFE3E3E4), stateFill(white, ink, ControlState.Pressed))
    }

    @Test
    fun theOtherStatesLeaveTheFillAlone() {
        val fill = Color(0xFF107636)
        listOf(ControlState.Rest, ControlState.Focused, ControlState.Loading, ControlState.Disabled).forEach {
            assertEquals(fill, stateFill(fill, Color.White, it), "$it")
        }
    }
}
