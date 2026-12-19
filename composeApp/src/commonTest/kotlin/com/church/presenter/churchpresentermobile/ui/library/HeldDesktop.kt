package com.church.presenter.churchpresentermobile.ui.library

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

/**
 * A desktop that keeps the phone waiting until the test says otherwise.
 *
 * Stopping a copy lets the request in flight finish, so a fake that answered after a second made
 * every test of Stop a second long. This one answers when [release] is called, and no test of a
 * copy in progress depends on how fast the machine is.
 */
internal class HeldDesktop {
    private val released = MutableStateFlow(false)

    /** Lets every waiting and later request through. */
    fun release() {
        released.value = true
    }

    /** Keeps later requests waiting again, for a second copy. */
    fun hold() {
        released.value = false
    }

    /** What the fake calls before answering. */
    suspend fun awaitRelease() {
        released.first { it }
    }
}
