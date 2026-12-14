package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.church.presenter.churchpresentermobile.composables.assertColorNear
import kotlin.test.Test
import kotlin.test.assertEquals

class InteractionStateTest {

    @Test
    fun theRippleUsesTheStatesBoardsStrengthsAndDrawsNoFocusLayer() {
        val ripple = rippleFor(Color.Black)
        assertEquals(Color.Black, ripple.color)
        val alpha = requireNotNull(ripple.rippleAlpha)
        assertEquals(StateAlpha.HOVER, alpha.hoveredAlpha)
        assertEquals(StateAlpha.PRESSED, alpha.pressedAlpha)
        assertEquals(StateAlpha.DRAGGED, alpha.draggedAlpha)
        assertEquals(0f, alpha.focusedAlpha)
    }

    @Test
    fun hoverAndPressLayTheContentAtEightAndTwelvePercent() {
        val white = Color.White
        val ink = Color(0xFF18181B)
        assertColorNear(Color(0xFFEDEDED), ink.copy(alpha = StateAlpha.HOVER).compositeOver(white))
        assertColorNear(Color(0xFFE3E3E4), ink.copy(alpha = StateAlpha.PRESSED).compositeOver(white))
    }
}
