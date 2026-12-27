package com.church.presenter.churchpresentermobile.present

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.church.presenter.churchpresentermobile.util.clearAppContext
import com.church.presenter.churchpresentermobile.util.initAppContext
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What Android reads out of a video at import: its length, its shape and a still. */
class VideoFilesAndroidTest {

    private val dir: File = Files.createTempDirectory("probe").toFile()

    @AfterTest
    fun cleanUp() {
        unmockkAll()
        dir.deleteRecursively()
    }

    /** An app whose private files are in [files], or that has nowhere for them yet. */
    private fun contextKeeping(files: File?): Context = mockk {
        every { applicationContext } returns this@mockk
        every { filesDir } returns files
    }

    private fun retrieverReturns(
        duration: String?,
        width: String?,
        height: String?,
        rotation: String?,
        frame: Bitmap?,
    ) {
        mockkConstructor(MediaMetadataRetriever::class)
        every { anyConstructed<MediaMetadataRetriever>().setDataSource(any<String>()) } just runs
        every { anyConstructed<MediaMetadataRetriever>().release() } just runs
        every {
            anyConstructed<MediaMetadataRetriever>().extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        } returns duration
        every {
            anyConstructed<MediaMetadataRetriever>().extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        } returns width
        every {
            anyConstructed<MediaMetadataRetriever>().extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        } returns height
        every {
            anyConstructed<MediaMetadataRetriever>().extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
        } returns rotation
        every { anyConstructed<MediaMetadataRetriever>().getFrameAtTime(any(), any()) } returns frame
    }

    @Test
    fun `a landscape clip reports its length and size`() = runBlocking {
        retrieverReturns("180000", "1920", "1080", "0", frame = null)

        val probe = probeVideoFile("/v.mp4", File(dir, "v.jpg").path)

        assertEquals(VideoProbe(180_000L, 1920, 1080), probe)
    }

    @Test
    fun `a clip shot upright reports the shape the room will see`() = runBlocking {
        // Stored as landscape pixels plus a quarter turn.
        retrieverReturns("30000", "1920", "1080", "90", frame = null)

        assertEquals(VideoProbe(30_000L, 1080, 1920, turned = true), probeVideoFile("/v.mp4", File(dir, "v.jpg").path))
    }

    @Test
    fun `a clip shot upside down keeps its shape and one shot upright the other way does not`() = runBlocking {
        retrieverReturns("30000", "1920", "1080", "180", frame = null)
        assertEquals(VideoProbe(30_000L, 1920, 1080, turned = true), probeVideoFile("/v.mp4", File(dir, "v.jpg").path))

        retrieverReturns("30000", "1920", "1080", "270", frame = null)
        assertEquals(VideoProbe(30_000L, 1080, 1920, turned = true), probeVideoFile("/v.mp4", File(dir, "v.jpg").path))
    }

    @Test
    fun `missing details read as zero rather than failing the import`() = runBlocking {
        retrieverReturns(null, null, "abc", null, frame = null)

        assertEquals(VideoProbe(0L, 0, 0), probeVideoFile("/v.mp4", File(dir, "v.jpg").path))
    }

    @Test
    fun `a large frame is shrunk before it is saved as the still`() = runBlocking {
        val frame = mockk<Bitmap>(relaxed = true) {
            every { width } returns 1920
            every { height } returns 1080
        }
        val scaled = mockk<Bitmap>(relaxed = true)
        mockkStatic(Bitmap::class)
        every { Bitmap.createScaledBitmap(frame, 480, 270, true) } returns scaled
        retrieverReturns("1000", "1920", "1080", "0", frame = frame)
        val thumb = File(dir, "v.jpg")

        probeVideoFile("/v.mp4", thumb.path)

        verify { scaled.compress(Bitmap.CompressFormat.JPEG, any(), any()) }
        verify { scaled.recycle() }
        verify { frame.recycle() }
    }

    @Test
    fun `a small frame is saved as it is`() = runBlocking {
        val frame = mockk<Bitmap>(relaxed = true) {
            every { width } returns 320
            every { height } returns 180
        }
        retrieverReturns("1000", "320", "180", "0", frame = frame)

        probeVideoFile("/v.mp4", File(dir, "v.jpg").path)

        verify { frame.compress(Bitmap.CompressFormat.JPEG, any(), any()) }
    }

    @Test
    fun `a probe that throws is a video with no details, not a failed import`() = runBlocking {
        mockkConstructor(MediaMetadataRetriever::class)
        every {
            anyConstructed<MediaMetadataRetriever>().setDataSource(any<String>())
        } throws IllegalArgumentException("bad")
        every { anyConstructed<MediaMetadataRetriever>().release() } just runs
        val root = Files.createTempDirectory("v").toFile()
        File(root, "v.mp4").writeBytes(ByteArray(4))

        assertNull(MobileVideoFiles(root.absolutePath).probe("v.mp4", "v.jpg"))
        root.deleteRecursively()
        Unit
    }

    @Test
    fun `a range is read from where it is asked`() {
        val file = File(dir, "clip.mp4").apply { writeBytes(ByteArray(100) { it.toByte() }) }

        assertEquals((40 until 50).map { it.toByte() }, readFileRange(file.path, 40L, 10)?.toList())
        assertEquals(0, readFileRange(file.path, 100L, 10)?.size)
        assertNull(readFileRange(File(dir, "missing").path, 0L, 10))
    }

    @Test
    fun `with no app context there is nowhere to keep videos`() {
        // The context is process-wide: clear whatever an earlier test in this JVM set.
        clearAppContext()

        assertNull(videoStorageDirectory())
        assertNull(createVideoFiles())
        assertNull(createPhotoFiles())
    }

    @Test
    fun `pictures and videos are kept in the app's own storage and found again`() {
        initAppContext(contextKeeping(dir))
        try {
            val photo = byteArrayOf(1, 2, 3)
            assertNotNull(createPhotoFiles()).write("p1", photo)

            assertContentEquals(photo, assertNotNull(createPhotoFiles()).read("p1"))
            val kept = File(assertNotNull(createVideoFiles()).pathOf("v1.mp4"))
            assertTrue(kept.path.startsWith(dir.path), "kept outside the app's storage: $kept")
        } finally {
            clearAppContext()
        }
    }

    @Test
    fun `an app whose storage is not ready keeps nothing rather than crashing`() {
        initAppContext(contextKeeping(null))
        try {
            assertNull(createVideoFiles())
            assertNull(createPhotoFiles())
        } finally {
            clearAppContext()
        }
    }
}
