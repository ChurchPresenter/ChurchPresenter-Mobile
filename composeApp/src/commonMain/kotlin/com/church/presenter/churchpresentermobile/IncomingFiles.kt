package com.church.presenter.churchpresentermobile

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A file another app handed to this one, read into memory. */
class IncomingFile(val fileName: String, val bytes: ByteArray)

/**
 * Files shared or opened into the app, held until the Library can preview them.
 *
 * They wait here because the share can arrive before there is any screen to show
 * it, or while the app is in a mode with no Library.
 */
object IncomingFiles {

    private val _pending = MutableStateFlow<List<IncomingFile>>(emptyList())

    val pending: StateFlow<List<IncomingFile>> = _pending.asStateFlow()

    fun offer(files: List<IncomingFile>) {
        _pending.value = files
    }

    /** Takes what is waiting, so one share is previewed once. */
    fun take(): List<IncomingFile> = _pending.value.also { _pending.value = emptyList() }
}
