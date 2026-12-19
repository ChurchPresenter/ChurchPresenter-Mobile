package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.showScreen
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The canvas on the audience screen: what is showing stays until the next picture is ready. */
@OptIn(ExperimentalTestApi::class)
class OutputCanvasFrameTest {

    private val made = mutableListOf<File>()

    @AfterTest
    fun removeThePictures() = made.forEach { it.delete() }

    private fun picture(rgb: Int): String {
        val image = BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB)
        for (x in 0 until SIDE) for (y in 0 until SIDE) image.setRGB(x, y, rgb)
        val file = File.createTempFile("canvas", ".png").also { made += it }
        ImageIO.write(image, "png", file)
        return "file://${file.absolutePath}"
    }

    private fun ComposeUiTest.middle(): Color {
        val pixels = onNodeWithTag(FRAME).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, pixels.height / 2]
    }

    @Test
    fun aPageStaysUntilTheNextHasLoaded() = runComposeUiTest {
        var url by mutableStateOf(picture(0xFF0000))
        showScreen { OutputCanvasFrame(url, DefaultCanvasPaper, Modifier.testTag(FRAME).size(40.dp)) }
        awaitThat { middle() == Color.Red }

        url = "file:///no/such/picture.png"
        waitForIdle()
        assertEquals(Color.Red, middle(), "the screen went blank while the next page loaded")

        url = picture(0x0000FF)
        awaitThat { middle() == Color.Blue }
    }

    @Test
    fun beforeTheFirstPageThereIsOnlyPaper() = runComposeUiTest {
        showScreen {
            OutputCanvasFrame("file:///no/such/picture.png", Color.White, Modifier.testTag(FRAME).size(40.dp))
        }

        assertEquals(Color.White, middle())
    }

    private companion object {
        const val FRAME = "frame"
        const val SIDE = 8
    }
}
