package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What the scan button has open over the screen: the camera, or why there is none. */
internal class ScanState {
    var scanning by mutableStateOf(false)
        private set
    var denied by mutableStateOf(false)
        private set

    /** The camera opens only once it is allowed; a refusal is explained instead. */
    fun onPermission(granted: Boolean) {
        scanning = granted
        denied = !granted
    }

    /** Puts away whichever is open. A value, so that handing it to a screen makes no new lambda each time. */
    val close: () -> Unit = {
        scanning = false
        denied = false
    }
}
