package com.church.presenter.churchpresentermobile.present

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.church.presenter.churchpresentermobile.network.MediaPreview
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** What a picked file offers a player on this phone, before it is copied anywhere. */
class PickedPreviewTest {

    /** A picture with nothing in it: these tests have no graphics to make a real one with. */
    private object Still : ImageBitmap {
        override val width = 4
        override val height = 3
        override val colorSpace: ColorSpace = ColorSpaces.Srgb
        override val hasAlpha = false
        override val config = ImageBitmapConfig.Argb8888
        override fun prepareToDraw() = Unit
        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) = Unit
    }

    @Test
    fun `a picked video is only opened for its preview when that is asked for`() = runTest {
        var opened = 0
        val file = PickedMediaFile(
            fileName = "a.mp4",
            sizeBytes = 8L,
            preview = {
                opened++
                MediaPreview("content://a", 5_000L, Still)
            },
        ) { _, _ -> }
        assertEquals(0, opened)

        val preview = file.preview?.invoke()

        assertEquals("content://a", preview?.url)
        assertEquals(5_000L, preview?.durationMs)
        assertSame(Still, preview?.still)
        assertNull(PickedMediaFile("a.mp3", 8L) { _, _ -> }.preview)
    }
}
