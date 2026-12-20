package com.church.presenter.churchpresentermobile.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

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
    val state = remember { ScanState() }
    val requestCamera = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
        state::onPermission,
    )
    ScanControls(
        state = state,
        onLaunch = {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            // Once refused for good, the system answers `false` at once without asking again,
            // which lands on the explanation.
            if (granted) state.onPermission(true) else requestCamera.launch(Manifest.permission.CAMERA)
        },
        onOpenSettings = { openAppSettings(context) },
        onScanned = onScanned,
        modifier = modifier,
        button = button,
        camera = { onFound -> CameraPreview(onFound, onNoCamera = state.close, read = ::readFrames) },
    )
}

@Composable
actual fun hasCameraAvailable(): Boolean {
    val context = LocalContext.current
    return remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
}

internal fun openAppSettings(context: Context) {
    val appDetails = Uri.fromParts("package", context.packageName, null)
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, appDetails).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
