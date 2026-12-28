package com.church.presenter.churchpresentermobile.util

internal actual fun writeDebug(tag: String, message: String) {
    println("D/$tag: $message")
}

internal actual fun writeError(tag: String, message: String, throwable: Throwable?) {
    println("E/$tag: $message${throwable?.let { " | ${it.message}" } ?: ""}")
    throwable?.printStackTrace()
}
