package com.church.presenter.churchpresentermobile.present

import android.content.Context
import android.media.MediaCodecInfo.CodecProfileLevel
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.church.presenter.churchpresentermobile.util.appContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Full HD, which every Cast TV plays. */
private const val WIDE_WIDTH = 1920
private const val WIDE_HEIGHT = 1080
private const val PROGRESS_TICK_MS = 500L
private const val PERCENT = 100f

/** Marks the file as Full HD at up to 60 pictures a second. Left alone, it claims the phone's highest level, which a TV may refuse. */
private fun tvEncoder(context: Context): DefaultEncoderFactory = DefaultEncoderFactory.Builder(context)
    .setRequestedVideoEncoderSettings(
        VideoEncoderSettings.Builder()
            .setEncodingProfileLevel(CodecProfileLevel.AVCProfileHigh, CodecProfileLevel.AVCLevel42)
            .build(),
    )
    .build()

internal actual val canStandVideosUp: Boolean = true

// The transformer must be made, asked and cancelled on one thread that has a looper. The work itself is on its own.
internal actual suspend fun standVideoUp(from: String, to: String, onProgress: (Float) -> Unit): Unit =
    withContext(Dispatchers.Main) {
        val context = checkNotNull(appContext()) { "The app is not ready" }
        val finished = CompletableDeferred<Unit>()
        val transformer = Transformer.Builder(context)
            // H.264: the phone's own HEVC plays on fewer TVs.
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setEncoderFactory(tvEncoder(context))
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    finished.complete(Unit)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    finished.completeExceptionally(exportException)
                }
            })
            .build()
        // The frame is made wide here. Left upright, the encoder would lay it down and write the same note again.
        val wide: List<Effect> = listOf(
            Presentation.createForWidthAndHeight(WIDE_WIDTH, WIDE_HEIGHT, Presentation.LAYOUT_SCALE_TO_FIT),
        )
        val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(File(from))))
            .setEffects(Effects(emptyList(), wide))
            .build()
        coroutineScope {
            transformer.start(item, to)
            val watcher = launch {
                val holder = ProgressHolder()
                while (true) {
                    if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(holder.progress / PERCENT)
                    }
                    delay(PROGRESS_TICK_MS)
                }
            }
            try {
                finished.await()
            } finally {
                watcher.cancel()
                // Harmless once it has finished; stops the work when the caller has gone.
                transformer.cancel()
            }
        }
    }
