package com.church.presenter.churchpresentermobile.ui

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reads what a file picker hands back, [S], as [T]. The reading is done on [worker], since a large
 * file or a batch of them would freeze the screen; [onRead] is called on [scope]'s own thread, and not
 * at all once the scope is gone.
 */
internal class PickedFileReader<S, T : Any>(
    private val scope: CoroutineScope,
    private val worker: CoroutineDispatcher,
    private val read: (S) -> T?,
) {
    /** The files that could be read, and how many were chosen. */
    var onRead: ((files: List<T>, chosen: Int) -> Unit)? = null

    fun picked(sources: List<S>) {
        scope.launch {
            val files = withContext(worker) { sources.mapNotNull(read) }
            onRead?.invoke(files, sources.size)
        }
    }

    fun cancelled() {
        onRead?.invoke(emptyList(), 0)
    }
}

/** The result of a picker of one file: null when none was chosen or it could not be read. */
internal fun <T : Any> reportSingle(files: List<T>, chosen: Int, onPicked: (T?) -> Unit, onError: (String) -> Unit) {
    if (files.isEmpty() && chosen > 0) onError("Could not read that file")
    onPicked(files.firstOrNull())
}

/** The result of a picker of several files: those that could be read, and a word about any that could not. */
internal fun <T : Any> reportSeveral(
    files: List<T>,
    chosen: Int,
    onPicked: (List<T>) -> Unit,
    onError: (String) -> Unit,
) {
    if (files.size < chosen) onError("Some files could not be read and were skipped")
    onPicked(files)
}
