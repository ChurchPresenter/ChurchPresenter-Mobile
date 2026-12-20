package com.church.presenter.churchpresentermobile.present

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** How big a picked picture is, which decides how it is laid out on the screen. */
class DecodedImageSizeTest {

    @Test
    fun `a picture reports its width and then its height`() {
        val png = ByteArrayOutputStream().also {
            ImageIO.write(BufferedImage(30, 20, BufferedImage.TYPE_INT_RGB), "png", it)
        }.toByteArray()

        assertEquals(30 to 20, decodedImageSize(png))
    }

    @Test
    fun `a file that is not a picture has no size rather than failing`() {
        assertNull(decodedImageSize("not a picture".encodeToByteArray()))
        assertNull(decodedImageSize(ByteArray(0)))
    }
}
