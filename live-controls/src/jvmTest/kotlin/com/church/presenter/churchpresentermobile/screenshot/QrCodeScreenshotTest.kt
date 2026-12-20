package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.QrCodeImage
import kotlin.test.Test

/** The code a second phone is pointed at to become a screen. */
class QrCodeScreenshotTest {

    @Test
    fun qrCode() = screenshot("qr-code__display-url", width = null) {
        QrCodeImage(content = "http://192.168.1.10:8765/display", modifier = Modifier.padding(16.dp))
    }
}
