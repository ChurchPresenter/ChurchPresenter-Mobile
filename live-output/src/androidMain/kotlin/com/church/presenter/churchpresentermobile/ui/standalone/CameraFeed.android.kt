package com.church.presenter.churchpresentermobile.ui.standalone

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import com.church.presenter.churchpresentermobile.util.Logger

private const val TAG = "CameraFeed"

actual val cameraFeedSupported: Boolean = true

private fun mayUseCamera(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

/**
 * The one camera, shared between whatever wants to show it.
 *
 * A camera feeds a single preview, so the newest surface has it — the full-screen view
 * opened over the HDMI window, say — and the one underneath gets it back on closing.
 */
private object CameraFeed {

    private val surfaces = SurfaceStack<PreviewView>()
    private val preview by lazy { Preview.Builder().build() }

    fun add(context: Context, view: PreviewView) {
        surfaces.add(view)
        update(context)
    }

    fun remove(context: Context, view: PreviewView) {
        surfaces.remove(view)
        update(context)
    }

    private fun update(context: Context) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            runCatching {
                val provider = future.get()
                val top = surfaces.top
                if (top == null) {
                    provider.unbind(preview)
                    return@runCatching
                }
                preview.surfaceProvider = top.surfaceProvider
                // The activity's lifecycle, not the window's: the camera must stop with the app.
                val owner = ActivityHolder.current as? LifecycleOwner ?: return@runCatching
                if (!provider.isBound(preview)) {
                    val camera = listOf(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA)
                        .firstOrNull(provider::hasCamera) ?: return@runCatching
                    provider.bindToLifecycle(owner, camera, preview)
                }
            }.onFailure { Logger.e(TAG, "camera unavailable: ${it.message}", it) }
        }, ContextCompat.getMainExecutor(context))
    }
}

@Composable
actual fun CameraFeedView(modifier: Modifier) {
    val context = LocalContext.current
    val view = remember {
        PreviewView(context).apply {
            // A TextureView, so the words drawn over it composite correctly.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    if (mayUseCamera(context)) {
        DisposableEffect(view) {
            val app = context.applicationContext
            CameraFeed.add(app, view)
            onDispose { CameraFeed.remove(app, view) }
        }
    }
    AndroidView(factory = { view }, modifier = modifier)
}

@Composable
actual fun rememberCameraAccess(onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val current by rememberUpdatedState(onGranted)
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) current()
    }
    return { if (mayUseCamera(context)) current() else request.launch(Manifest.permission.CAMERA) }
}
