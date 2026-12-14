package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.church.presenter.churchpresentermobile.composables.defaults.MessageDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The toast on screen, if any. One at a time: [show] waits for the one before it.
 * Hold one per screen and pass it to a [ToastHost].
 */
@Stable
class ToastHostState {
    private val queue = Mutex()

    /** The text showing now; null when none is. */
    var current: String? by mutableStateOf(null)
        private set

    /** Shows [text] for three seconds, after any toast already showing. */
    suspend fun show(text: String) = queue.withLock {
        current = text
        try {
            delay(MessageDefaults.TOAST_MILLIS)
        } finally {
            current = null
        }
    }
}
