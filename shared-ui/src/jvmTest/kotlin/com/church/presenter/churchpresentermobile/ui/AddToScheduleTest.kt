package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    @Composable
    private fun Adder(toast: ToastHostState, add: ((Int) -> Unit)?, title: (Int) -> String, label: String) {
        pressed = addToScheduleWithToast(toast, add, title)
        Text(label)
        Box(Modifier.fillMaxSize()) { BottomToastHost(toast) }
    }

    private var pressed: ((Int) -> Unit)? = null

    @Test
    fun whatIsPressedFollowsTheScheduleItIsGiven() = runComposeUiTest {
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        val toasts = List(2) { ToastHostState() }
        var toast by mutableStateOf(toasts[0])
        var add by mutableStateOf<((Int) -> Unit)?>({ first += it })
        var title by mutableStateOf<(Int) -> String>({ "Clip $it" })
        var label by mutableStateOf("before")
        showScreen { Adder(toast, add, title, label) }

        label = "after"
        waitForIdle()
        runOnIdle { assertNotNull(pressed).invoke(1) }
        awaitThat { toasts[0].current != null }
        mainClock.advanceTimeBy(TOAST_GONE_AFTER_MS)
        awaitThat { toasts[0].current == null }

        add = { second += it }
        title = { "Photo $it" }
        toast = toasts[1]
        waitForIdle()
        runOnIdle { assertNotNull(pressed).invoke(2) }
        awaitThat { isShowing("Photo 2") }
        assertEquals(listOf(1), first)
        assertEquals(listOf(2), second)

        add = null
        waitForIdle()
        assertNull(pressed)
    }

    private companion object {
        const val TOAST_GONE_AFTER_MS = 4_000L
    }
}
