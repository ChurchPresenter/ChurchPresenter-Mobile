package com.church.presenter.churchpresentermobile

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.church.presenter.churchpresentermobile.util.Logger
import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val TAG = "SharedFiles"

/** A hymnal is far smaller than this; anything larger is not one, and would not fit in memory. */
internal const val MAX_SHARED_BYTES = 20 * 1024 * 1024

private const val DEFAULT_NAME = "Shared hymn"

/** Whether [action] on a URI of [scheme] is another app handing this one files. */
internal fun carriesFiles(action: String?, scheme: String?): Boolean = when (action) {
    Intent.ACTION_SEND, Intent.ACTION_SEND_MULTIPLE -> true
    // VIEW is also how the churchpresenter:// links arrive; only files count here.
    Intent.ACTION_VIEW -> scheme == ContentResolver.SCHEME_CONTENT || scheme == ContentResolver.SCHEME_FILE
    else -> false
}

/**
 * Reads what [intent] handed over: attached files, or failing that the shared
 * text itself. Unreadable and oversized files are left out.
 */
internal fun readSharedFiles(intent: Intent, resolver: ContentResolver): List<IncomingFile> {
    val files = sharedUris(intent).mapNotNull { readFile(it, resolver) }
    if (files.isNotEmpty()) return files
    val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
    if (text.isNullOrBlank()) return emptyList()
    val name = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.takeIf { it.isNotBlank() } ?: DEFAULT_NAME
    return listOf(IncomingFile(name, text.encodeToByteArray()))
}

@Suppress("DEPRECATION")
private fun sharedUris(intent: Intent): List<Uri> = when (intent.action) {
    Intent.ACTION_VIEW -> listOfNotNull(intent.data)
    Intent.ACTION_SEND_MULTIPLE ->
        intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
    else -> listOfNotNull(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        },
    )
}

private fun readFile(uri: Uri, resolver: ContentResolver): IncomingFile? = runCatching {
    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: uri.lastPathSegment ?: DEFAULT_NAME
    val bytes = resolver.openInputStream(uri)?.use { it.readNBytesCapped(MAX_SHARED_BYTES) }
    bytes?.let { IncomingFile(name, it) }
}.onFailure { Logger.e(TAG, "could not read a shared file: ${it.message}") }.getOrNull()

/** The whole stream, or null when it runs past [limit]. */
internal fun InputStream.readNBytesCapped(limit: Int): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val read = read(buffer)
        if (read < 0) return out.toByteArray()
        if (out.size() + read > limit) return null
        out.write(buffer, 0, read)
    }
}
