package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshotFlow
import com.church.presenter.churchpresentermobile.composables.defaults.MessageDefaults
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The toast on screen, if any: Material3's [SnackbarHostState], held for the board's three
 * seconds. One at a time: [show] waits for the one before it.
 * Hold one per screen and pass it to a [ToastHost].
 */
@Stable
class ToastHostState {
    internal val snackbars = SnackbarHostState()

    /** The text showing now; null when none is. */
    val current: String?
        get() = snackbars.currentSnackbarData?.visuals?.message

    /** Shows [text] for three seconds, after any toast already showing. */
    suspend fun show(text: String) {
        coroutineScope {
            val shown = launch { snackbars.showSnackbar(text, duration = SnackbarDuration.Indefinite) }
            // Material's own durations are 4s and 10s; the board's toast is 3s from when it appears.
            snapshotFlow { current }.first { it == text }
            delay(MessageDefaults.TOAST_MILLIS)
            snackbars.currentSnackbarData?.dismiss()
            shown.join()
        }
    }
}
