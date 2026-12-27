package com.church.presenter.churchpresentermobile.present

import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.AVFoundation.AVAssetExportPreset1920x1080
import platform.AVFoundation.AVAssetExportSession
import platform.AVFoundation.AVAssetExportSessionStatusCompleted
import platform.AVFoundation.AVAssetTrack
import platform.AVFoundation.AVFileTypeMPEG4
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMutableVideoComposition
import platform.AVFoundation.AVMutableVideoCompositionInstruction
import platform.AVFoundation.AVMutableVideoCompositionLayerInstruction
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.AVVideoColorPrimaries_ITU_R_709_2
import platform.AVFoundation.AVVideoTransferFunction_ITU_R_709_2
import platform.AVFoundation.AVVideoYCbCrMatrix_ITU_R_709_2
import platform.AVFoundation.duration
import platform.AVFoundation.naturalSize
import platform.AVFoundation.preferredTransform
import platform.AVFoundation.setColorPrimaries
import platform.AVFoundation.setColorTransferFunction
import platform.AVFoundation.setColorYCbCrMatrix
import platform.AVFoundation.setTimeRange
import platform.AVFoundation.setTransform
import platform.AVFoundation.setVideoComposition
import platform.AVFoundation.tracksWithMediaType
import platform.CoreGraphics.CGAffineTransform
import platform.CoreGraphics.CGAffineTransformConcat
import platform.CoreGraphics.CGAffineTransformMakeScale
import platform.CoreGraphics.CGAffineTransformMakeTranslation
import platform.CoreGraphics.CGRectApplyAffineTransform
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.CoreMedia.CMTimeMake
import platform.CoreMedia.CMTimeRangeMake
import platform.Foundation.NSURL
import kotlin.math.min

private const val WIDE_WIDTH = 1920.0
private const val WIDE_HEIGHT = 1080.0
private const val FRAMES_PER_SECOND = 30
private const val PROGRESS_TICK_MS = 500L

internal actual val canStandVideosUp: Boolean = true

/** Draws the video upright in the middle of a wide black frame, as H.264: fewer TVs play the HEVC an iPhone records. */
@OptIn(ExperimentalForeignApi::class)
internal actual suspend fun standVideoUp(from: String, to: String, onProgress: (Float) -> Unit): Unit = coroutineScope {
    val asset = AVURLAsset(uRL = NSURL.fileURLWithPath(from), options = null)
    val track = checkNotNull(asset.tracksWithMediaType(AVMediaTypeVideo).firstOrNull() as? AVAssetTrack) {
        "There is no picture in this video"
    }
    val export = checkNotNull(AVAssetExportSession(asset = asset, presetName = AVAssetExportPreset1920x1080)) {
        "This device cannot convert the video"
    }
    export.outputURL = NSURL.fileURLWithPath(to)
    export.outputFileType = AVFileTypeMPEG4
    // Its index first, so a TV can start before it has the whole file.
    export.shouldOptimizeForNetworkUse = true
    export.setVideoComposition(wideFrame(asset, track))

    val finished = CompletableDeferred<Unit>()
    export.exportAsynchronouslyWithCompletionHandler {
        if (export.status == AVAssetExportSessionStatusCompleted) {
            finished.complete(Unit)
        } else {
            val reason = export.error?.localizedDescription ?: "The video could not be converted"
            finished.completeExceptionally(IllegalStateException(reason))
        }
    }
    val watcher = launch {
        while (true) {
            onProgress(export.progress)
            delay(PROGRESS_TICK_MS)
        }
    }
    try {
        finished.await()
    } finally {
        watcher.cancel()
        if (!finished.isCompleted) export.cancelExport()
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun wideFrame(asset: AVURLAsset, track: AVAssetTrack): AVMutableVideoComposition {
    val start = CMTimeMake(value = 0, timescale = 1)
    val layer = AVMutableVideoCompositionLayerInstruction.videoCompositionLayerInstructionWithAssetTrack(track)
    layer.setTransform(uprightInTheMiddle(track), atTime = start)
    val whole = AVMutableVideoCompositionInstruction()
    whole.setTimeRange(CMTimeRangeMake(start = start, duration = asset.duration))
    whole.setLayerInstructions(listOf(layer))
    return AVMutableVideoComposition().apply {
        setRenderSize(CGSizeMake(WIDE_WIDTH, WIDE_HEIGHT))
        setFrameDuration(CMTimeMake(value = 1, timescale = FRAMES_PER_SECOND))
        setInstructions(listOf(whole))
        // An iPhone's HDR, brought down to what every TV shows.
        setColorPrimaries(AVVideoColorPrimaries_ITU_R_709_2)
        setColorTransferFunction(AVVideoTransferFunction_ITU_R_709_2)
        setColorYCbCrMatrix(AVVideoYCbCrMatrix_ITU_R_709_2)
    }
}

/** The turn the camera noted, then moved and scaled to fit the wide frame. */
@OptIn(ExperimentalForeignApi::class)
private fun uprightInTheMiddle(track: AVAssetTrack): CValue<CGAffineTransform> {
    val turn = track.preferredTransform
    val stored = track.naturalSize.useContents { CGRectMake(0.0, 0.0, width, height) }
    return CGRectApplyAffineTransform(stored, turn).useContents {
        val scale = min(WIDE_WIDTH / size.width, WIDE_HEIGHT / size.height)
        val toCorner = CGAffineTransformConcat(turn, CGAffineTransformMakeTranslation(-origin.x, -origin.y))
        val toMiddle = CGAffineTransformMakeTranslation(
            (WIDE_WIDTH - size.width * scale) / 2,
            (WIDE_HEIGHT - size.height * scale) / 2,
        )
        CGAffineTransformConcat(CGAffineTransformConcat(toCorner, CGAffineTransformMakeScale(scale, scale)), toMiddle)
    }
}
