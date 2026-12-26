package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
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

/** The picker's delegate, handing what was chosen to [reader]. */
internal class PickerDelegate<T : Any>(
    val reader: PickedFileReader<Any?, T>,
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>,
    ) = reader.picked(didPickDocumentsAtURLs)

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = reader.cancelled()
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
    val delegate = remember {
        PickerDelegate(PickedFileReader(scope, Dispatchers.IO) { url: Any? -> (url as? NSURL)?.readClaimed(read) })
    }
    delegate.reader.onRead = onRead
    return delegate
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
