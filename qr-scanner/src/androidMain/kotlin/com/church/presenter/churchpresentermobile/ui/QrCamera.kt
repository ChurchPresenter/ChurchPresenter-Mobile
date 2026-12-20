package com.church.presenter.churchpresentermobile.ui

import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * What the camera sees, reading each frame for a code. [onNoCamera] is told when there is none to open.
 *
 * @param read Starts reading frames: [readFrames], except in a test, where CameraX cannot build one.
 */
@Composable
internal fun CameraPreview(
    onFound: (String) -> Unit,
    onNoCamera: () -> Unit,
    read: (onFound: (String) -> Unit) -> FrameReader,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFound by rememberUpdatedState(onFound)
    val currentOnNoCamera by rememberUpdatedState(onNoCamera)
    val previewView = remember { PreviewView(context) }

    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

    DisposableEffect(lifecycleOwner) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
        val reader = read { value -> mainExecutor.execute { currentOnFound(value) } }
        val camera = CameraBinding(ProcessCameraProvider.getInstance(context), preview, reader.useCase)
        camera.open(lifecycleOwner, mainExecutor) { currentOnNoCamera() }

        onDispose {
            camera.close()
            reader.stop()
        }
    }
}

/** The part of the camera that reads frames, and what stops it. */
internal class FrameReader(val useCase: UseCase, val stop: () -> Unit)

/** Reads the newest frame each time, on a thread of its own, until a code is found. */
internal fun readFrames(onFound: (String) -> Unit): FrameReader {
    val executor = Executors.newSingleThreadExecutor()
    val analysis = ImageAnalysis.Builder()
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .build()
    analysis.setAnalyzer(executor, QrAnalyzer(onFound))
    return FrameReader(analysis) {
        analysis.clearAnalyzer()
        executor.shutdown()
    }
}

/**
 * The camera, held from when it is ready until the overlay closes.
 *
 * Its own class so a test can decide when the camera is ready, and which cameras there are.
 */
internal class CameraBinding(
    private val provider: ListenableFuture<ProcessCameraProvider>,
    private val preview: UseCase,
    private val analysis: UseCase,
) {
    private var closed = false

    /** Opens the back camera, or the front one on a device with no other, once it is ready. */
    fun open(owner: LifecycleOwner, mainExecutor: Executor, onNoCamera: () -> Unit) {
        provider.addListener({ bind(owner, onNoCamera) }, mainExecutor)
    }

    private fun bind(owner: LifecycleOwner, onNoCamera: () -> Unit) {
        // The overlay can be closed before the provider is ready; binding then would
        // leave the camera running behind a dialog that is already gone.
        if (closed) return
        val cameras = provider.get()
        val camera = listOf(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA)
            .firstOrNull(cameras::hasCamera)
        if (camera == null) onNoCamera() else cameras.bindToLifecycle(owner, camera, preview, analysis)
    }

    fun close() {
        closed = true
        if (provider.isDone) provider.get().unbind(preview, analysis)
    }
}

/**
 * Decodes each camera frame's brightness plane with ZXing and hands over the first QR code
 * found, once. A QR code reads the same at any rotation, so frames are decoded as they come.
 *
 * `internal` so it can be tested on a drawn code, without a camera.
 */
internal class QrAnalyzer(private val onFound: (String) -> Unit) : ImageAnalysis.Analyzer {
    private val reader = QRCodeReader()
    private val hints = mapOf(DecodeHintType.TRY_HARDER to true)
    private val found = AtomicBoolean(false)

    override fun analyze(image: ImageProxy) {
        image.use { frame ->
            if (found.get()) return
            val luma = frame.planes[0]
            val bytes = ByteArray(luma.buffer.remaining()).also { luma.buffer.get(it) }
            val source = PlanarYUVLuminanceSource(
                bytes,
                luma.rowStride,
                frame.height,
                0,
                0,
                frame.width,
                frame.height,
                false,
            )
            val text = try {
                reader.decode(BinaryBitmap(HybridBinarizer(source)), hints).text
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
            if (text != null && found.compareAndSet(false, true)) onFound(text)
        }
    }
}
