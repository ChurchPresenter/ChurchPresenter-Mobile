package com.church.presenter.churchpresentermobile.present

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.asImageBitmap
import com.church.presenter.churchpresentermobile.network.MediaPreview
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Enough for a player's picture across a phone, and far less than a 4K frame. */
private const val FRAME_WIDTH_PX = 960
private const val FRAME_HEIGHT_PX = 960

/** Past a fade-in from black. */
private const val STILL_AT_US = 1_000_000L

/** What plays the video at [uri] on this phone, or null when it has no picture. */
suspend fun videoPreviewOf(context: Context, uri: Uri): MediaPreview? = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        runCatching {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.scaledFrame(STILL_AT_US)?.let { MediaPreview(uri.toString(), duration, it.asImageBitmap()) }
        }.getOrNull()
    } finally {
        retriever.release()
    }
}

private fun MediaMetadataRetriever.scaledFrame(atUs: Long): Bitmap? {
    val nearest = MediaMetadataRetriever.OPTION_CLOSEST_SYNC
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        return getScaledFrameAtTime(atUs, nearest, FRAME_WIDTH_PX, FRAME_HEIGHT_PX)
    }
    val frame = getFrameAtTime(atUs, nearest)
    if (frame == null || frame.width <= FRAME_WIDTH_PX) return frame
    val height = (frame.height.toLong() * FRAME_WIDTH_PX / frame.width).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(frame, FRAME_WIDTH_PX, height, true)
}
