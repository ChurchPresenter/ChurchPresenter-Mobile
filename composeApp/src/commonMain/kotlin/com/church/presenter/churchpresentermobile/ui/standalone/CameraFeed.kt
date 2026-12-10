package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Whether this platform can put its camera behind the words. */
expect val cameraFeedSupported: Boolean

/** The live picture from the back camera, filling [modifier]. Black until access is granted. */
@Composable
expect fun CameraFeedView(modifier: Modifier)

/** Returns a call that runs [onGranted] once the camera may be used, asking first if need be. */
@Composable
expect fun rememberCameraAccess(onGranted: () -> Unit): () -> Unit
