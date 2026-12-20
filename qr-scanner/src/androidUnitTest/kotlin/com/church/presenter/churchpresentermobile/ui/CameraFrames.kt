package com.church.presenter.churchpresentermobile.ui

import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import io.mockk.every
import io.mockk.mockk
import java.nio.ByteBuffer

private const val SIZE = 240

/** One camera frame: the brightness of each pixel, dark where [dark] says. */
internal fun frame(dark: (Int, Int) -> Boolean): ImageProxy {
    val luma = ByteArray(SIZE * SIZE) { if (dark(it % SIZE, it / SIZE)) 0 else -1 }
    return mockk(relaxUnitFun = true) {
        every { width } returns SIZE
        every { height } returns SIZE
        every { planes } returns arrayOf(
            mockk {
                every { buffer } returns ByteBuffer.wrap(luma)
                every { rowStride } returns SIZE
            },
        )
    }
}

/** A frame with [text] drawn as a QR code. */
internal fun frameShowing(text: String): ImageProxy {
    val code = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, SIZE, SIZE)
    return frame { x, y -> code[x, y] }
}
