package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.model.SlideTransition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The output screen's background color from the operator's hex, and the animation between slides. */
class OutputLooksTest {

    private val fallback = Color.Black

    @Test
    fun aHexColorIsReadWithOrWithoutItsAlpha() {
        assertEquals(Color(0xFF2A1D5E), parseHexColor("#2A1D5E", fallback), "six digits are opaque")
        assertEquals(Color(0x802A1D5E), parseHexColor(" 802A1D5E ", fallback), "eight carry their own alpha")
    }

    @Test
    fun anythingElseFallsBack() {
        listOf("", "#abc", "#12345", "#GGGGGG", "#123456789").forEach {
            assertEquals(fallback, parseHexColor(it, fallback), "'$it'")
        }
    }

    @Test
    fun noTransitionCutsAndTheOthersAnimate() {
        val none = slideTransitionSpec(SlideTransition.NONE)
        assertEquals(EnterTransition.None, none.targetContentEnter)
        assertEquals(ExitTransition.None, none.initialContentExit)
        SlideTransition.entries.filter { it != SlideTransition.NONE }.forEach {
            assertNotEquals(EnterTransition.None, slideTransitionSpec(it).targetContentEnter, "$it")
        }
        assertNotEquals(
            slideTransitionSpec(SlideTransition.FADE).targetContentEnter,
            slideTransitionSpec(SlideTransition.SLIDE).targetContentEnter,
        )
    }
}
