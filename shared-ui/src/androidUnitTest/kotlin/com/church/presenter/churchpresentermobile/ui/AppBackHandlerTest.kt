package com.church.presenter.churchpresentermobile.ui

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.mockk.mockk
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The system back gesture reaches the screen's handler only while the handler is enabled. */
class AppBackHandlerTest {

    /** A started screen with its own back-event dispatcher, as an activity provides one. */
    private class StartedScreen : OnBackPressedDispatcherOwner, NavigationEventDispatcherOwner {
        private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
        override val navigationEventDispatcher = NavigationEventDispatcher()
        override val onBackPressedDispatcher = OnBackPressedDispatcher()
        private val gesture = DirectNavigationEventInput().also { navigationEventDispatcher.addInput(it) }

        /** The operator completes a back gesture. */
        fun back() = gesture.backCompleted()
    }

    private suspend fun TestScope.backPresses(enabled: Boolean): Int {
        val screen = StartedScreen()
        var presses = 0
        val composition = composeOnce(
            backgroundScope.coroutineContext,
            mockk(),
            FakeResultRegistry(),
            arrayOf(
                LocalNavigationEventDispatcherOwner provides screen,
                LocalOnBackPressedDispatcherOwner provides screen,
                LocalLifecycleOwner provides screen,
            ),
        ) {
            AppBackHandler(enabled = enabled) { presses++ }
        }
        screen.back()
        composition.dispose()
        return presses
    }

    @Test
    fun `an enabled handler receives the back gesture`() = runTest {
        assertEquals(1, backPresses(enabled = true))
    }

    @Test
    fun `a disabled handler lets the back gesture through`() = runTest {
        assertEquals(0, backPresses(enabled = false))
    }
}
