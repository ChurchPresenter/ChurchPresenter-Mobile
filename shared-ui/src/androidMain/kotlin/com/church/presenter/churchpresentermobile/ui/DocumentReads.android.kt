package com.church.presenter.churchpresentermobile.ui

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

// What the Android document pickers and exporters decide, apart from the composables that host
// them: each takes the ContentResolver, the Uri and the I/O dispatcher as plain values, so the
// Android unit tests can drive it with a mocked resolver. Internal for those tests.

/** A library export is text; anything this size is not one. */
private const val MAX_DOCUMENT_BYTES = 25L * 1024 * 1024

/** The largest Bible XML in any of the archives is 21 MB; this leaves room and refuses a video. */
private const val MAX_BINARY_DOCUMENT_BYTES = 64L * 1024 * 1024

/** A hymnal is text or Word; this stops a video or a disk image being read whole into memory. */
private const val MAX_HYMN_FILE_BYTES = 25L * 1024 * 1024

/** The picked document's display name and size as its provider reports them; `(null, 0)` for neither. */
internal fun nameAndSize(resolver: ContentResolver, uri: Uri): Pair<String?, Long> =
    resolver.query(uri, null, null, null, null)
        ?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            val fileName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
            val bytes = if (sizeIndex >= 0) cursor.getLong(sizeIndex) else 0L
            fileName to bytes
        } ?: (null to 0L)

/** Reads a picked song library as text; throws with the operator's message when it cannot. */
internal fun readTextDocument(resolver: ContentResolver, uri: Uri): PickedTextFile {
    val (name, size) = nameAndSize(resolver, uri)
    if (size > MAX_DOCUMENT_BYTES) error("That file is too large to be a song library")
    val text = resolver.openInputStream(uri)
        ?.use { it.readBytes().decodeToString() }
        ?: error("Could not read that file")
    return PickedTextFile(text = text, fileName = name ?: "import")
}

/** Reads a picked Bible file whole; throws with the operator's message when it cannot. */
internal fun readBinaryDocument(resolver: ContentResolver, uri: Uri): PickedBinaryFile {
    val (name, size) = nameAndSize(resolver, uri)
    if (size > MAX_BINARY_DOCUMENT_BYTES) error("That file is too large to be a Bible")
    val bytes = resolver.openInputStream(uri)
        ?.use { it.readBytes() }
        ?: error("Could not read that file")
    return PickedBinaryFile(bytes = bytes, fileName = name ?: "import.xml")
}

/** Reads one picked hymn file, or null when it cannot be read or is too large to be a hymnal. */
internal fun readHymnFile(resolver: ContentResolver, uri: Uri): PickedBinaryFile? {
    val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
    }
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
    return if (bytes == null || bytes.size > MAX_HYMN_FILE_BYTES) null else PickedBinaryFile(bytes, name ?: "hymn")
}

/** Reads a picked picture whole; throws with the operator's message when it cannot. */
internal fun readImageFile(resolver: ContentResolver, uri: Uri): PickedBinaryFile {
    val bytes = resolver.openInputStream(uri)
        ?.use { it.readBytes() }
        ?: error("Could not read that picture")
    if (bytes.size > MAX_BINARY_DOCUMENT_BYTES) error("That picture is too large")
    return PickedBinaryFile(bytes = bytes, fileName = uri.lastPathSegment ?: "picture")
}

/**
 * Runs [read] on [io] and reports the outcome: the file, or null and why not ([fallback] when the
 * failure has no message of its own).
 */
internal fun <T : Any> CoroutineScope.deliverPick(
    io: CoroutineContext,
    fallback: String,
    onPicked: (T?) -> Unit,
    onError: (String) -> Unit,
    read: () -> T,
) {
    launch {
        withContext(io) { runCatching(read) }
            .onSuccess(onPicked)
            .onFailure {
                onPicked(null)
                onError(it.message ?: fallback)
            }
    }
}

/** Reads every picked hymn file on [io], skipping (and owning up to) the ones it cannot read. */
internal fun CoroutineScope.deliverHymnFiles(
    io: CoroutineContext,
    resolver: ContentResolver,
    uris: List<Uri>,
    onPicked: (List<PickedBinaryFile>) -> Unit,
    onError: (String) -> Unit,
) {
    launch {
        val files = withContext(io) {
            uris.mapNotNull { uri -> runCatching { readHymnFile(resolver, uri) }.getOrNull() }
        }
        if (files.size < uris.size) onError("Some files could not be read and were skipped")
        onPicked(files)
    }
}

/** Writes [writer]'s document on [io] and raises the share sheet for it, reporting a failure to [onError]. */
internal suspend fun exportText(
    io: CoroutineContext,
    context: Context,
    writer: TextDocumentWriter,
    suggestedName: String,
    onError: (String) -> Unit,
) {
    withContext(io) { writeExportFile(context, suggestedName, writer) }
        .mapCatching { startShare(context, it, suggestedName, "application/json") }
        .onFailure { onError(it.message ?: "Could not share that file") }
}
