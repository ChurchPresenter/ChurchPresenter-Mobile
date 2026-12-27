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

/**
 * Marks the file as Full HD at up to 60 pictures a second. Left alone, it claims the phone's highest
 * level, which a TV may refuse.
 */
private fun tvEncoder(context: Context): DefaultEncoderFactory = DefaultEncoderFactory.Builder(context)
    .setRequestedVideoEncoderSettings(
        VideoEncoderSettings.Builder()
            .setEncodingProfileLevel(CodecProfileLevel.AVCProfileHigh, CodecProfileLevel.AVCLevel42)
            .build(),
    )
    .build()

internal actual val canStandVideosUp: Boolean = true

internal actual suspend fun standVideoUp(from: String, to: String, onProgress: (Float) -> Unit): Unit =
    withContext(Dispatchers.Main) {
        val context = checkNotNull(appContext()) { "The app is not ready" }
        GoogleConversion(context, from, to).run(onProgress)
    }

/** One video being converted. Every call is made on one thread that has a looper; the work is on its own. */
internal interface Conversion {
    /** Starts it; [onEnd] is called once, with what went wrong or null when it finished. */
    fun start(onEnd: (Exception?) -> Unit)

    /** 0..100, or null when it cannot say yet. */
    fun percent(): Int?

    /** Stops it; harmless once it has ended. */
    fun cancel()
}

/** Starts the conversion and waits for it, reporting 0..1; stops it when the caller has gone. */
internal suspend fun Conversion.run(onProgress: (Float) -> Unit): Unit = coroutineScope {
    val finished = CompletableDeferred<Unit>()
    start { problem -> if (problem == null) finished.complete(Unit) else finished.completeExceptionally(problem) }
    val watcher = launch {
        while (true) {
            percent()?.let { onProgress(it / PERCENT) }
            delay(PROGRESS_TICK_MS)
        }
    }
    try {
        finished.await()
    } finally {
        watcher.cancel()
        cancel()
    }
}

/** Google's converter, which only loads on a real device: nothing is decided here. */
private class GoogleConversion(context: Context, private val from: String, private val to: String) : Conversion {
    private var onEnd: (Exception?) -> Unit = {}
    private val holder = ProgressHolder()
    private val transformer = Transformer.Builder(context)
        // H.264: the phone's own HEVC plays on fewer TVs.
        .setVideoMimeType(MimeTypes.VIDEO_H264)
        .setEncoderFactory(tvEncoder(context))
        .addListener(object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) = onEnd(null)

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException,
            ) = onEnd(exportException)
        })
        .build()

    override fun start(onEnd: (Exception?) -> Unit) {
        this.onEnd = onEnd
        // The frame is made wide here. Left upright, the encoder would lay it down and write the same note again.
        val wide: List<Effect> = listOf(
            Presentation.createForWidthAndHeight(WIDE_WIDTH, WIDE_HEIGHT, Presentation.LAYOUT_SCALE_TO_FIT),
        )
        val item = EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(File(from))))
            .setEffects(Effects(emptyList(), wide))
            .build()
        transformer.start(item, to)
    }

    override fun percent(): Int? =
        if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) holder.progress else null

    override fun cancel() = transformer.cancel()
}
