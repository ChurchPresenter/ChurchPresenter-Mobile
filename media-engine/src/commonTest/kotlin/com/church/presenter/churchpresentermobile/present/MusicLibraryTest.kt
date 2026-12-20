package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The slideshow's playlist: what is copied in, what it is called and what is left after a restart. */
class MusicLibraryTest {

    private val files = FakeVideoFiles(probe = null)
    private val store = InMemoryFileStorage()
    private var ids = 0

    private fun library() = MusicLibrary(files, store) { "t${ids++}" }

    private fun picked(name: String) = PickedMediaFile(name, 1L) { _, _ -> }

    @Test
    fun `a song is listed by its name and kept under its own`() = runTest {
        val library = library()

        library.add(picked("Quiet Prelude.MP3"))
        library.add(picked("no extension"))

        assertEquals(
            listOf(Track("t0.mp3", "Quiet Prelude"), Track("t1.mp3", "no extension")),
            library.tracks.value,
        )
        assertEquals("/data/videos/t0.mp3", library.pathOf(library.tracks.value.first()))
    }

    @Test
    fun `a song that cannot be copied is left out`() = runTest {
        val library = library()
        files.failImport = true

        library.add(picked("a.mp3"))

        assertTrue(library.tracks.value.isEmpty())
    }

    @Test
    fun `the playlist survives a restart without the songs whose files are gone`() = runTest {
        val library = library()
        listOf("a.mp3", "b.mp3").forEach { library.add(picked(it)) }
        files.delete("t0.mp3")

        assertEquals(listOf("b"), library().tracks.value.map { it.title })
    }

    @Test
    fun `a song taken off the list is deleted and stays off`() = runTest {
        val library = library()
        library.add(picked("a.mp3"))

        library.remove(library.tracks.value.single())

        assertTrue(files.files.isEmpty())
        assertTrue(library().tracks.value.isEmpty())
    }

    @Test
    fun `a playlist that cannot be read starts empty`() {
        store.write("music.json", "{not json")

        assertTrue(library().tracks.value.isEmpty())
    }
}
