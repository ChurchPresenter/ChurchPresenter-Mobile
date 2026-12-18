package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.library.FileStore
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A store whose disk refuses every write, the way a full phone does. */
private class RefusingFileStore(private val backing: InMemoryFileStorage = InMemoryFileStorage()) :
    FileStore by backing {
    override fun write(name: String, text: String): Unit = error("disk full")
}

/** The video library when its storage misbehaves, and the content types the server labels files with. */
class VideoLibraryEdgesTest {

    private var ids = 0

    private fun picked(name: String) = PickedMediaFile(name, 4L) { channel, _ ->
        channel.writeFully(ByteArray(4))
    }

    @Test
    fun `a video still imports and lists when the list cannot be saved`() = runTest {
        val lib = VideoLibrary(FakeVideoFiles(), RefusingFileStore(), newId = { "id${++ids}" }, now = { 1L })

        val result = lib.import(picked("Welcome.mp4"))

        assertTrue(result.isSuccess)
        assertEquals(listOf("Welcome"), lib.videos.value.map { it.title })
    }

    @Test
    fun `a saved list opened where videos cannot be kept lists nothing`() = runTest {
        val store = InMemoryFileStorage()
        VideoLibrary(FakeVideoFiles(), store, newId = { "id${++ids}" }, now = { 1L }).import(picked("a.mp4"))

        val elsewhere = VideoLibrary(null, store, newId = { "x" }, now = { 1L }).also { it.load() }

        assertTrue(elsewhere.videos.value.isEmpty())
        assertEquals("[]", store.read(VIDEO_INDEX_FILE))
    }

    @Test
    fun `the empty source serves nothing`() {
        assertNull(VideoSource.NONE.video("id1.mp4"))
    }

    @Test
    fun `m4v and jpeg files are labelled with their own types`() {
        assertEquals("video/x-m4v", VideoLibrary.contentTypeFor("clip.m4v"))
        assertEquals("image/jpeg", VideoLibrary.contentTypeFor("still.JPEG"))
    }
}
