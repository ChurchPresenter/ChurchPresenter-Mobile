package com.church.presenter.churchpresentermobile.signage

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.Base64
import android.view.PixelCopy
import android.view.Window
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.churchpresenter.signage.core.MediaKind
import org.churchpresenter.signage.core.PlaylistItem
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The picture of the TV the desktop's Signage tab shows: a copy of the window, or a frame of the video. */
class ScreenPreviewsTest {

    private val video = SignageScreen.Playing(PlaylistItem(kind = MediaKind.VIDEO), File("clip.mp4"))

    private fun window(width: Int = 1920, height: Int = 1080): Window = mockk {
        every { decorView } returns mockk {
            every { this@mockk.width } returns width
            every { this@mockk.height } returns height
        }
    }

    private fun picture(width: Int, height: Int): Bitmap = mockk(relaxed = true) {
        every { this@mockk.width } returns width
        every { this@mockk.height } returns height
    }

    @BeforeTest
    fun answerForAndroid() {
        mockkStatic(Bitmap::class, PixelCopy::class, Base64::class)
        every { Base64.encodeToString(any(), any()) } returns "jpeg"
        every { Bitmap.createBitmap(any<Int>(), any<Int>(), any()) } answers { picture(firstArg(), secondArg()) }
        every { Bitmap.createScaledBitmap(any(), any(), any(), any()) } answers { picture(secondArg(), thirdArg()) }
    }

    @AfterTest
    fun tidy() = unmockkAll()

    private fun copying(result: Int) = every {
        PixelCopy.request(any<Window>(), any(), any(), any())
    } answers { thirdArg<PixelCopy.OnPixelCopyFinishedListener>().onPixelCopyFinished(result) }

    @Test
    fun `a preview is scaled down to fit and never enlarged`() {
        assertEquals(480 to 270, previewSize(1920, 1080, maxWidth = 480))
        assertEquals(320 to 180, previewSize(320, 180, maxWidth = 480))
        assertEquals(1 to 1, previewSize(0, 0, maxWidth = 480))
    }

    @Test
    fun `anything but a video is a copy of the window`() = runTest {
        copying(PixelCopy.SUCCESS)
        val stream = SignageScreen.Playing(PlaylistItem(kind = MediaKind.STREAM, url = "rtsp://a"), null)

        val picture = SignageScreen.Playing(PlaylistItem(kind = MediaKind.IMAGE), File("slide.png"))
        val videoNotHere = SignageScreen.Playing(PlaylistItem(kind = MediaKind.VIDEO), null)

        listOf(SignageScreen.Blank, stream, picture, videoNotHere).forEach { screen ->
            val preview = ScreenPreviews(window(), Build.VERSION_CODES.O).take(480, screen)

            assertEquals(480 to 270, preview?.let { it.width to it.height })
            assertEquals("jpeg", preview?.jpegBase64)
        }
    }

    @Test
    fun `there is no preview when the window cannot be copied`() = runTest {
        copying(PixelCopy.ERROR_UNKNOWN)
        assertNull(ScreenPreviews(window(), Build.VERSION_CODES.O).take(480, SignageScreen.Blank))
        assertNull(ScreenPreviews(window(width = 0), Build.VERSION_CODES.O).take(480, SignageScreen.Blank))
        assertNull(ScreenPreviews(window(), Build.VERSION_CODES.N).take(480, SignageScreen.Blank))

        every { PixelCopy.request(any<Window>(), any(), any(), any()) } throws IllegalArgumentException("no surface")
        assertNull(ScreenPreviews(window(), Build.VERSION_CODES.O).take(480, SignageScreen.Blank))
    }

    @Test
    fun `a video is a frame of its file and one that cannot be read has no preview`() = runTest {
        mockkConstructor(MediaMetadataRetriever::class)
        every { anyConstructed<MediaMetadataRetriever>().setDataSource(any<String>()) } returns Unit
        every { anyConstructed<MediaMetadataRetriever>().release() } returns Unit
        every { anyConstructed<MediaMetadataRetriever>().frameAtTime } returns picture(1280, 720)
        val previews = ScreenPreviews(window(), Build.VERSION_CODES.O)

        assertEquals(480 to 270, previews.take(480, video)?.let { it.width to it.height })

        every { anyConstructed<MediaMetadataRetriever>().frameAtTime } returns null
        assertNull(previews.take(480, video))
        every { anyConstructed<MediaMetadataRetriever>().setDataSource(any<String>()) } throws
            IllegalArgumentException("not a video")
        assertNull(previews.take(480, video))
        verify(exactly = 3) { anyConstructed<MediaMetadataRetriever>().release() }
    }
}
