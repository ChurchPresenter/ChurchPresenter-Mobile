package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Adding to the schedule kept on this phone, from any screen. */
@OptIn(ExperimentalTestApi::class)
class AddToScheduleTest {

    @Test
    fun theItemIsAddedAndNamedInAToast() = runComposeUiTest {
        val toast = ToastHostState()
        val added = mutableListOf<Int>()
        var add: ((Int) -> Unit)? = null
        showScreen {
            add = addToScheduleWithToast(toast, { added += it }) { "Clip $it" }
            Box(Modifier.fillMaxSize()) { BottomToastHost(toast) }
        }

        runOnIdle { assertNotNull(add).invoke(7) }

        assertEquals(listOf(7), added)
        awaitThat { isShowing("Clip 7") }
    }

    @Test
    fun withNoScheduleThereIsNothingToPress() = runComposeUiTest {
        var add: ((Int) -> Unit)? = {}
        showScreen { add = addToScheduleWithToast<Int>(ToastHostState(), null) { "" } }

        runOnIdle { assertNull(add) }
    }
}
