package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * The device's QR scanner, which only the app can build: it needs the camera and its permission.
 *
 * @param hasCamera Whether there is anything to scan with. Offer typing the address when there is not.
 * @param launcher Opens the camera from a button of the caller's own, for a screen that draws it differently.
 * @param button A button that opens the camera and hands back the text of the code it read.
 */
class QrScanner(
    val hasCamera: Boolean,
    val launcher: @Composable (
        onScanned: (String) -> Unit,
        button: @Composable (launch: () -> Unit) -> Unit,
    ) -> Unit = { _, _ -> },
    val button: @Composable (onScanned: (String) -> Unit, modifier: Modifier) -> Unit,
)

/** The scanner the app provides at its root. Without one there is no camera and no button. */
val LocalQrScanner = staticCompositionLocalOf { QrScanner(hasCamera = false) { _, _ -> } }
