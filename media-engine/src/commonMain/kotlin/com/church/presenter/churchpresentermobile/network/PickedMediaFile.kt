package com.church.presenter.churchpresentermobile.network

import androidx.compose.ui.graphics.ImageBitmap
import io.ktor.utils.io.ByteWriteChannel

/**
 * What this phone needs to play a picked video itself.
 *
 * @property url   where a player on this phone reads it from
 * @property still a picture from near its start, to show before it plays
 */
class MediaPreview(val url: String, val durationMs: Long, val still: ImageBitmap)

/**
 * A picked media file that streams its bytes on demand rather than holding the whole
 * file in memory — essential for large videos (Android's heap can't fit a 100 MB+ array).
 *
 * @property fileName   original file name (used for the server-side name + extension)
 * @property sizeBytes  total size in bytes (0 if unknown) — used for the Content-Length + progress
 * @property streamTo   writes the file to [channel] in chunks, reporting cumulative bytes sent
 * @property preview    reads what is needed to play it here, or null for sound and for a file that cannot be read.
 *   Null itself where the platform cannot play one.
 */
class PickedMediaFile(
    val fileName: String,
    val sizeBytes: Long,
    val preview: (suspend () -> MediaPreview?)? = null,
    val streamTo: suspend (channel: ByteWriteChannel, onProgress: (Long) -> Unit) -> Unit,
)
