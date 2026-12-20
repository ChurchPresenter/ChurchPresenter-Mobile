package com.church.presenter.churchpresentermobile.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.dialog.FullScreenDialog
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_qr_code_scanner
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.cd_close
import com.church.presenter.churchpresentermobile.strings.qr_camera_denied_body
import com.church.presenter.churchpresentermobile.strings.qr_camera_denied_title
import com.church.presenter.churchpresentermobile.strings.qr_camera_open_settings
import com.church.presenter.churchpresentermobile.strings.qr_scan_button
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Android implementation: a full-screen camera overlay built into the app — CameraX for the
 * camera, ZXing to decode — so scanning works on any phone with a camera, with or without
 * Google Play Services. The same shape as the iOS scanner.
 *
 * Camera permission is requested on first tap. When it has been refused, the tap explains why
 * nothing can be scanned and offers the app's system settings, as iOS does.
 */
@Composable
actual fun QrScanButton(
    onScanned: (String) -> Unit,
    modifier: Modifier,
    button: (@Composable (onClick: () -> Unit) -> Unit)?,
) {
    val context = LocalContext.current
    var showScanner by remember { mutableStateOf(false) }
    var showDenied by remember { mutableStateOf(false) }
    val currentOnScanned by rememberUpdatedState(onScanned)
    val requestCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showScanner = true else showDenied = true
    }

    val launch: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        // Once refused for good, the system answers `false` at once without asking again,
        // which lands on the explanation below.
        if (granted) showScanner = true else requestCamera.launch(Manifest.permission.CAMERA)
    }
    if (button != null) {
        button(launch)
    } else {
        StandardButton(
            text = stringResource(Res.string.qr_scan_button),
            onClick = launch,
            modifier = modifier,
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
            icon = vectorResource(IconsRes.drawable.ic_qr_code_scanner),
        )
    }

    if (showDenied) {
        CameraDeniedDialog(context, onDismiss = { showDenied = false })
    }

    if (showScanner) {
        ScannerOverlay(
            onClose = { showScanner = false },
            onScanned = { value ->
                showScanner = false
                currentOnScanned(value)
            },
        )
    }
}

@Composable
actual fun hasCameraAvailable(): Boolean {
    val context = LocalContext.current
    return remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
}

@Composable
private fun CameraDeniedDialog(context: Context, onDismiss: () -> Unit) {
    AlertDialog(
        title = stringResource(Res.string.qr_camera_denied_title),
        onDismissRequest = onDismiss,
        confirm = {
            StandardButton(
                text = stringResource(Res.string.qr_camera_open_settings),
                onClick = {
                    onDismiss()
                    val appDetails = Uri.fromParts("package", context.packageName, null)
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appDetails)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
                hierarchy = ButtonHierarchy.Tertiary,
            )
        },
        text = stringResource(Res.string.qr_camera_denied_body),
        dismiss = {
            StandardButton(
                text = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}

/** The live camera, full screen, until a QR code is read or the overlay is closed. */
@Composable
private fun ScannerOverlay(onClose: () -> Unit, onScanned: (String) -> Unit) {
    FullScreenDialog(onDismissRequest = onClose) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val currentOnScanned by rememberUpdatedState(onScanned)
        val currentOnClose by rememberUpdatedState(onClose)
        val previewView = remember { PreviewView(context) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_close),
                contentDescription = stringResource(Res.string.cd_close),
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(AppTheme.spacing.spacing16),
                style = IconButtonStyle.Tile,
            )
        }

        DisposableEffect(lifecycleOwner) {
            val mainExecutor = ContextCompat.getMainExecutor(context)
            val analysisExecutor = Executors.newSingleThreadExecutor()
            val providerFuture = ProcessCameraProvider.getInstance(context)
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(
                        analysisExecutor,
                        QrAnalyzer { value ->
                            mainExecutor.execute { currentOnScanned(value) }
                        },
                    )
                }
            var disposed = false

            providerFuture.addListener({
                // The overlay can be closed before the provider is ready; binding then would
                // leave the camera running behind a dialog that is already gone.
                if (disposed) return@addListener
                val provider = providerFuture.get()
                val camera = listOf(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA)
                    .firstOrNull(provider::hasCamera)
                if (camera == null) {
                    currentOnClose()
                    return@addListener
                }
                provider.bindToLifecycle(lifecycleOwner, camera, preview, analysis)
            }, mainExecutor)

            onDispose {
                disposed = true
                if (providerFuture.isDone) providerFuture.get().unbind(preview, analysis)
                analysis.clearAnalyzer()
                analysisExecutor.shutdown()
            }
        }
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
