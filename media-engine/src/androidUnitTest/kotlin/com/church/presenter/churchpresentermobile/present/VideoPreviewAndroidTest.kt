package com.church.presenter.churchpresentermobile.present

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** What the player shows of a picked video before it plays: its address, its length and a still. */
class VideoPreviewAndroidTest {

    private val context = mockk<Context>()
    private val uri = mockk<Uri> { every { this@mockk.toString() } returns "content://videos/7" }

    @AfterTest
    fun cleanUp() = unmockkAll()

    private fun frame(wide: Int, high: Int) = mockk<Bitmap>(relaxed = true) {
        every { width } returns wide
        every { height } returns high
    }

    private fun retriever(duration: String?, frame: Bitmap?) {
        mockkConstructor(MediaMetadataRetriever::class)
        every { anyConstructed<MediaMetadataRetriever>().setDataSource(any<Context>(), any()) } just runs
        every { anyConstructed<MediaMetadataRetriever>().release() } just runs
        every { anyConstructed<MediaMetadataRetriever>().extractMetadata(any()) } returns duration
        every { anyConstructed<MediaMetadataRetriever>().getFrameAtTime(any(), any()) } returns frame
    }

    @Test
    fun `a small video is shown as it is`() = runBlocking {
        retriever("30000", frame(640, 360))

        val preview = assertNotNull(videoPreviewOf(context, uri))

        assertEquals("content://videos/7", preview.url)
        assertEquals(30_000L, preview.durationMs)
        assertEquals(640, preview.still.width)
    }

    @Test
    fun `a large frame is shrunk to fit a phone`() = runBlocking {
        val large = frame(3840, 2160)
        mockkStatic(Bitmap::class)
        every { Bitmap.createScaledBitmap(large, 960, 540, true) } returns frame(960, 540)
        retriever(null, large)

        val preview = assertNotNull(videoPreviewOf(context, uri))

        assertEquals(960, preview.still.width)
        assertEquals(0L, preview.durationMs, "a length it cannot read is no reason to refuse it")
    }

    @Test
    fun `a file with no picture has no preview`() = runBlocking {
        retriever("30000", frame = null)

        assertNull(videoPreviewOf(context, uri))
    }

    @Test
    fun `a file that cannot be opened has no preview and is let go`() = runBlocking {
        retriever("30000", frame = null)
        every { anyConstructed<MediaMetadataRetriever>().setDataSource(any<Context>(), any()) } throws
            IllegalArgumentException("gone")

        assertNull(videoPreviewOf(context, uri))

        verify { anyConstructed<MediaMetadataRetriever>().release() }
    }
}
