package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** An upright phone video replaced by a wide one that every TV plays the right way up. */
class VideoStandUpTest {

    private val stored = FakeVideoFiles()
    private var failConversion = false
    private var readsTheNewFile = true
    private var hasStills = true
    private var ids = 0
    private var whileConverting: () -> Unit = {}

    /** Files that can be converted: anything is upright until it has been. */
    private val files = object : VideoFiles by stored {
        override val canStandUp = true

        override suspend fun standUp(name: String, target: String, onProgress: (Float) -> Unit) {
            check(!failConversion) { "no encoder" }
            onProgress(0.5f)
            whileConverting()
            stored.files[target] = ByteArray(7)
        }

        override suspend fun probe(name: String, thumbName: String): VideoProbe? {
            val wide = "-wide" in name
            if (wide && !readsTheNewFile) return null
            if (hasStills) stored.files[thumbName] = byteArrayOf(1)
            return if (wide) VideoProbe(9_000L, 1920, 1080) else VideoProbe(9_000L, 1080, 1920)
        }
    }

    private val store = InMemoryFileStorage()
    private fun library(backing: VideoFiles? = files) = VideoLibrary(backing, store, newId = { "v1" }, now = { 1L })

    private suspend fun VideoLibrary.withVideo(): LocalVideo =
        import(PickedMediaFile("Baptism.mov", 10L) { channel, _ -> channel.writeFully(ByteArray(10)) }).getOrThrow()

    @Test
    fun `the wide video takes the place of the upright one`() = runTest {
        val lib = library()
        lib.withVideo()
        val progress = mutableListOf<Float>()

        val wide = lib.standUp("v1") { progress += it }.getOrThrow()

        assertEquals(listOf(wide), lib.videos.value)
        assertEquals("Baptism", wide.title)
        assertEquals("v1-wide.mp4", wide.fileName)
        assertEquals("v1-wide.jpg", wide.thumbName)
        assertEquals(7L, wide.sizeBytes)
        assertEquals(1920 to 1080, wide.width to wide.height)
        assertEquals(listOf(0.5f), progress)
        assertEquals(setOf("v1-wide.mp4", "v1-wide.jpg"), stored.files.keys, "the old file and still are gone")
    }

    @Test
    fun `the wide video is still there after a restart`() = runTest {
        val lib = library()
        lib.withVideo()
        lib.standUp("v1")

        val reopened = library().also { it.load() }

        assertEquals("v1-wide.mp4", reopened.videos.value.single().fileName)
    }

    @Test
    fun `a conversion that fails leaves the upright video as it was`() = runTest {
        failConversion = true
        val lib = library()
        val upright = lib.withVideo()

        assertTrue(lib.standUp("v1").isFailure)

        assertEquals(listOf(upright), lib.videos.value)
        assertEquals(setOf("v1.mov", "v1.jpg"), stored.files.keys)
    }

    @Test
    fun `a converted file that cannot be read is thrown away`() = runTest {
        readsTheNewFile = false
        val lib = library()
        val upright = lib.withVideo()

        assertTrue(lib.standUp("v1").isFailure)

        assertEquals(listOf(upright), lib.videos.value)
        assertEquals(setOf("v1.mov", "v1.jpg"), stored.files.keys)
    }

    @Test
    fun `a video deleted while it is converted does not come back`() = runTest {
        val lib = library()
        lib.withVideo()
        whileConverting = { lib.remove("v1") }

        assertTrue(lib.standUp("v1").isFailure)

        assertTrue(lib.videos.value.isEmpty())
        assertTrue(stored.files.isEmpty())
    }

    @Test
    fun `a video with no still is converted without one`() = runTest {
        hasStills = false
        val lib = library()
        lib.withVideo()

        val wide = lib.standUp("v1").getOrThrow()

        assertNull(wide.thumbName)
        assertEquals(setOf("v1-wide.mp4"), stored.files.keys)
    }

    @Test
    fun `another video in the list is left alone`() = runTest {
        val lib = VideoLibrary(files, store, newId = { "v${++ids}" }, now = { 1L })
        val first = lib.withVideo()
        lib.withVideo()

        lib.standUp("v2")

        assertEquals(listOf("v2-wide.mp4", first.fileName), lib.videos.value.map { it.fileName })
    }

    @Test
    fun `a name given while it is converted is kept`() = runTest {
        val lib = library()
        lib.withVideo()
        whileConverting = { lib.rename("v1", "Sunday baptism") }

        lib.standUp("v1")

        assertEquals("Sunday baptism", lib.videos.value.single().title)
    }

    @Test
    fun `a video that is not here cannot be converted`() = runTest {
        assertTrue(library().standUp("gone").isFailure)
        assertTrue(library(backing = null).standUp("v1").isFailure)
    }

    @Test
    fun `only an upright or turned video needs it and only where it can be done`() {
        val upright = LocalVideo("a", "A", "a.mp4", width = 1080, height = 1920)
        val wide = upright.copy(width = 1920, height = 1080)

        assertTrue(library().canStandUp(upright))
        assertFalse(library().canStandUp(wide))
        assertTrue(library().canStandUp(wide.copy(turned = true)), "filmed upside down")
        assertFalse(library().canStandUp(wide.copy(turned = false)))
        assertFalse(library(stored).canStandUp(upright), "a platform with no converter")
        assertFalse(library(backing = null).canStandUp(upright))
    }

    private fun turning(turned: Boolean?) = object : VideoFiles by files {
        override suspend fun probe(name: String, thumbName: String) =
            turned?.let { VideoProbe(9_000L, 1920, 1080, turned = it) }
    }

    @Test
    fun `an upside down video is known from the start and is put right once converted`() = runTest {
        val lib = library(turning(true))
        assertEquals(true, lib.withVideo().turned)

        val straight = library(turning(false)).also { it.load() }
        assertEquals(false, straight.standUp("v1").getOrThrow().turned)
    }

    @Test
    fun `videos added before turns were read are looked at once`() = runTest {
        library(turning(null)).withVideo()

        val reopened = library(turning(true)).also { it.load() }
        assertFalse(reopened.canStandUp(reopened.videos.value.single()))
        reopened.learnTurns()
        assertTrue(reopened.canStandUp(reopened.videos.value.single()))

        // Kept, so the next start does not look again.
        val again = library(turning(false)).also { it.load() }
        again.learnTurns()
        assertEquals(true, again.videos.value.single().turned)
    }

    @Test
    fun `turns that cannot be read or put right are left unknown`() = runTest {
        val lib = library(turning(null))
        lib.withVideo()
        lib.learnTurns()
        assertNull(lib.videos.value.single().turned)

        val noConverter = library(stored).also { it.load() }
        noConverter.learnTurns()
        assertNull(noConverter.videos.value.single().turned)
    }

    @Test
    fun `a platform with no converter says so`() = runTest {
        assertFailsWith<UnsupportedOperationException> { stored.standUp("a.mp4", "b.mp4") {} }
    }
}
