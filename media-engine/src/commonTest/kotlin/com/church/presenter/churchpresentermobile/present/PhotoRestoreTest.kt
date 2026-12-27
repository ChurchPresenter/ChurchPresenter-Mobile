package com.church.presenter.churchpresentermobile.present

import kotlinx.coroutines.test.runTest
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Photos kept between launches. */
class PhotoRestoreTest {

    private class FakeFiles : PhotoFiles {
        val saved = mutableMapOf<String, ByteArray>()
        override fun read(name: String) = saved[name]
        override fun write(name: String, bytes: ByteArray) { saved[name] = bytes }
        override fun delete(name: String) { saved.remove(name) }
    }

    private var next = 0

    private fun library(files: PhotoFiles?) =
        PhotoLibrary(newId = { "p${next++}" }, downscale = { it }, files = files)

    @Test
    fun picturesComeBackInOrderWithTheirNames() = runTest {
        val files = FakeFiles()
        library(files).apply {
            add("one.jpg", byteArrayOf(1))
            add("two.png", byteArrayOf(2), EmptyCoroutineContext)
        }

        val again = library(files).also { it.restore(EmptyCoroutineContext) }

        assertEquals(listOf("one.jpg", "two.png"), again.photos.value.map { it.fileName })
        assertContentEquals(byteArrayOf(2), again.bytes("p1"))
    }

    @Test
    fun removedAndClearedPicturesStayGone() = runTest {
        val files = FakeFiles()
        val first = library(files)
        val gone = first.add("one.jpg", byteArrayOf(1))
        first.add("two.jpg", byteArrayOf(2))

        first.remove(gone.id)
        val afterRemove = library(files).also { it.restore(EmptyCoroutineContext) }
        assertEquals(listOf("two.jpg"), afterRemove.photos.value.map { it.fileName })

        first.clear()
        val afterClear = library(files).also { it.restore(EmptyCoroutineContext) }
        assertEquals(emptyList(), afterClear.photos.value)
        assertNull(files.read("p1"))
    }

    @Test
    fun aMissingFileIsSkippedAndRestoringTwiceAddsNothing() = runTest {
        val files = FakeFiles()
        library(files).apply {
            add("one.jpg", byteArrayOf(1))
            add("two.jpg", byteArrayOf(2))
        }
        files.delete("p0")

        val again = library(files)
        again.restore(EmptyCoroutineContext)
        again.restore(EmptyCoroutineContext)

        assertEquals(listOf("two.jpg"), again.photos.value.map { it.fileName })
    }

    @Test
    fun aPictureThatWasRemovedIsNoLongerServed() {
        val library = library(FakeFiles())
        library.serveFrom("http://10.0.0.2:8766")
        val photo = library.add("one.png", byteArrayOf(1))
        assertEquals("http://10.0.0.2:8766", library.baseUrl.value)
        assertEquals("image/png", library.source.photo(photo.id)?.contentType)

        library.remove(photo.id)

        assertNull(library.source.photo(photo.id))
        assertNull(library.urlFor(photo.id))
    }

    @Test
    fun withNowhereToSaveNothingIsRestored() = runTest {
        val library = library(null)
        library.restore(EmptyCoroutineContext)

        assertEquals(emptyList(), library.photos.value)
    }
}
