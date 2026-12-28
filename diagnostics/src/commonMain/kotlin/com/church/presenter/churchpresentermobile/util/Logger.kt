package com.church.presenter.churchpresentermobile.util

/**
 * Lightweight multiplatform logger, for debug builds only: a release build writes nothing, errors
 * included. A failure worth hearing about from the field goes to [CrashReporting].
 *
 * Never log a key, a password, a token, or an address that carries one, even here.
 */
object Logger {

    /**
     * Whether anything is written. Off until the app's entry point turns it on for a debug build, so
     * an entry point that forgets is silent rather than leaking.
     */
    var enabled: Boolean = false

    fun d(tag: String, message: String) {
        if (enabled) writeDebug(tag, message)
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (enabled) writeError(tag, message, throwable)
    }
}

internal expect fun writeDebug(tag: String, message: String)

internal expect fun writeError(tag: String, message: String, throwable: Throwable?)
