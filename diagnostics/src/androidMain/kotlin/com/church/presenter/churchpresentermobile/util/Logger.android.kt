package com.church.presenter.churchpresentermobile.util

import android.util.Log

internal actual fun writeDebug(tag: String, message: String) {
    Log.d(tag, message)
}

internal actual fun writeError(tag: String, message: String, throwable: Throwable?) {
    Log.e(tag, message, throwable)
}
