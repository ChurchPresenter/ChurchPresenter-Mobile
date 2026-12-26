package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataWithContentsOfURL
import platform.Foundation.stringWithContentsOfFile
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.darwin.NSObject
import platform.posix.memcpy

/**
 * The picker's delegate for files read as [T]. The reading is done off the main thread, since a large
 * file or a batch of them would freeze the screen; the callbacks run back on it.
 */
internal class PickerDelegate<T : Any>(
    private val scope: CoroutineScope,
    private val read: (NSURL) -> T?,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    /** The files that could be read, and how many were chosen. */
    var onRead: ((files: List<T>, chosen: Int) -> Unit)? = null

    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) {
        val urls = didPickDocumentsAtURLs.filterIsInstance<NSURL>()
        scope.launch {
            val files = withContext(Dispatchers.IO) { urls.mapNotNull { it.readClaimed(read) } }
            onRead?.invoke(files, didPickDocumentsAtURLs.size)
        }
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        onRead?.invoke(emptyList(), 0)
    }
}

/** A picked file lives outside the app sandbox until access is claimed. */
private fun <T : Any> NSURL.readClaimed(read: (NSURL) -> T?): T? {
    val claimed = startAccessingSecurityScopedResource()
    return try {
        read(this)
    } finally {
        if (claimed) stopAccessingSecurityScopedResource()
    }
}

@Composable
internal fun <T : Any> rememberPickerDelegate(
    read: (NSURL) -> T?,
    onRead: (files: List<T>, chosen: Int) -> Unit,
): PickerDelegate<T> {
    val scope = rememberCoroutineScope()
    val delegate = remember { PickerDelegate(scope, read) }
    delegate.onRead = onRead
    return delegate
}

/** [rememberPickerDelegate] for a picker of one file: null when none was chosen or it could not be read. */
@Composable
internal fun <T : Any> rememberSinglePickerDelegate(
    read: (NSURL) -> T?,
    onPicked: (T?) -> Unit,
    onError: (String) -> Unit,
): PickerDelegate<T> = rememberPickerDelegate(read) { files, chosen ->
    if (files.isEmpty() && chosen > 0) onError("Could not read that file")
    onPicked(files.firstOrNull())
}

@OptIn(ExperimentalForeignApi::class)
internal fun readText(url: NSURL): PickedTextFile? {
    val path = url.path ?: return null
    val text: String = NSString.stringWithContentsOfFile(path, encoding = NSUTF8StringEncoding, error = null)
        ?: return null
    return PickedTextFile(text = text, fileName = url.lastPathComponent ?: "import")
}

@OptIn(ExperimentalForeignApi::class)
internal fun readBinary(url: NSURL, fallbackName: String): PickedBinaryFile? {
    val data = NSData.dataWithContentsOfURL(url) ?: return null
    val bytes = ByteArray(data.length.toInt())
    if (bytes.isNotEmpty()) {
        bytes.usePinned { pinned -> memcpy(pinned.addressOf(0), data.bytes, data.length) }
    }
    return PickedBinaryFile(bytes = bytes, fileName = url.lastPathComponent ?: fallbackName)
}
