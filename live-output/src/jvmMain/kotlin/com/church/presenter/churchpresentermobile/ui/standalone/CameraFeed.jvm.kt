package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

actual val cameraFeedSupported: Boolean = false

@Composable
actual fun CameraFeedView(modifier: Modifier) {
    Box(modifier.background(Color.Black))
}

@Composable
actual fun rememberCameraAccess(onGranted: () -> Unit): () -> Unit = onGranted
