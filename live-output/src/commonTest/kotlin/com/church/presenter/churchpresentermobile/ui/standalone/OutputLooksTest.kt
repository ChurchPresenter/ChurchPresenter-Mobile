package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.church.presenter.churchpresentermobile.model.SlideTransition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The animation between slides. */
class OutputLooksTest {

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
