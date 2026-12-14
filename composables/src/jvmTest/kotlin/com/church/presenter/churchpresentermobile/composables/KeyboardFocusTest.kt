package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import com.church.presenter.churchpresentermobile.composables.foundation.KeyboardFocusTracker
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The focus ring shows for keyboard focus, and not for the focus a tap brings with it. */
class KeyboardFocusTest {

    private object Frames : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R = onFrame(0L)
    }

    @Test
    fun focusAloneShowsTheRing() = runTest {
        withContext(Frames) {
            val tracker = KeyboardFocusTracker()
            val focus = FocusInteraction.Focus()
            tracker.on(focus, this)
            assertTrue(tracker.visible.value)
            tracker.on(FocusInteraction.Unfocus(focus), this)
            assertFalse(tracker.visible.value)
        }
    }

    @Test
    fun aTapThatFocusesHidesTheRing() = runTest {
        withContext(Frames) {
            val tracker = KeyboardFocusTracker()
            tracker.on(PressInteraction.Press(Offset.Zero), this)
            tracker.on(FocusInteraction.Focus(), this)
            assertFalse(tracker.visible.value)
        }
    }

    @Test
    fun focusThenAPressInTheSameFrameHidesTheRing() = runTest {
        withContext(Frames) {
            val tracker = KeyboardFocusTracker()
            val tracker2 = KeyboardFocusTracker()
            tracker.on(FocusInteraction.Focus(), this)
            tracker.on(PressInteraction.Press(Offset.Zero), this)
            assertFalse(tracker.visible.value)
            tracker2.on(FocusInteraction.Focus(), this)
            testScheduler.advanceUntilIdle()
            tracker2.on(PressInteraction.Press(Offset.Zero), this)
            assertTrue(tracker2.visible.value)
        }
    }
}
