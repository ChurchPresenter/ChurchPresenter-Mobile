package com.church.presenter.churchpresentermobile.ui

import io.mockk.every
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhotoPickerTest {

    @Test
    fun `displayName reads the provider's name column`() {
        val uri = fakeUri()
        val fake = FakeResolver(mapOf(uri to FakeDocument(name = "IMG_0042.jpg")))
        assertEquals("IMG_0042.jpg", displayName(fake.resolver, uri))
    }

    @Test
    fun `displayName — no name column an empty cursor or no cursor give null`() {
        val docs = listOf(FakeDocument(), FakeDocument(name = "x", hasRow = false), FakeDocument(noCursor = true))
        docs.forEach { doc ->
            val uri = fakeUri()
            assertNull(displayName(FakeResolver(mapOf(uri to doc)).resolver, uri))
        }
    }

    @Test
    fun `readPhoto returns the photo's bytes`() = runTest {
        val uri = fakeUri()
        val fake = FakeResolver(mapOf(uri to FakeDocument(bytes = byteArrayOf(5, 6))))
        assertContentEquals(byteArrayOf(5, 6), readPhoto(StandardTestDispatcher(testScheduler), fake.resolver, uri))
    }

    @Test
    fun `readPhoto — a photo that cannot be opened is null`() = runTest {
        val uri = fakeUri()
        val fake = FakeResolver(mapOf(uri to FakeDocument()))
        assertNull(readPhoto(StandardTestDispatcher(testScheduler), fake.resolver, uri))
    }

    @Test
    fun `readPhoto — an unreadable a revoked or a too-large photo is skipped not thrown`() = runTest {
        val io = StandardTestDispatcher(testScheduler)
        listOf(IOException("gone"), SecurityException("revoked"), OutOfMemoryError("too big")).forEach { failure ->
            val uri = fakeUri()
            assertNull(readPhoto(io, failingResolver(uri, failure), uri), "after ${failure::class.simpleName}")
        }
    }

    @Test
    fun `deliverPhotos names each photo and reads its bytes only when asked`() = runTest {
        val named = fakeUri()
        val nameless = fakeUri()
        val fake = FakeResolver(
            mapOf(
                named to FakeDocument(name = "IMG_1.jpg", bytes = byteArrayOf(1)),
                nameless to FakeDocument(bytes = byteArrayOf(2)),
            ),
        )
        val picked = mutableListOf<List<PickedPhoto>>()

        deliverPhotos(StandardTestDispatcher(testScheduler), fake.resolver, listOf(named, nameless)) { picked += it }
        advanceUntilIdle()

        val photos = picked.single()
        assertEquals("IMG_1.jpg", photos[0].fileName)
        assertTrue(photos[1].fileName.startsWith("photo_") && photos[1].fileName.endsWith(".jpg"), photos[1].fileName)
        assertEquals(0, fake.openCount)
        assertContentEquals(byteArrayOf(2), photos[1].readBytes())
        assertEquals(1, fake.openCount)
    }

    @Test
    fun `deliverPhotos — a photo whose access was revoked reads as null`() = runTest {
        val uri = fakeUri()
        val resolver = FakeResolver(mapOf(uri to FakeDocument(name = "IMG_2.jpg"))).resolver
        every { resolver.openInputStream(uri) } throws SecurityException("revoked")
        val picked = mutableListOf<List<PickedPhoto>>()

        deliverPhotos(StandardTestDispatcher(testScheduler), resolver, listOf(uri)) { picked += it }
        advanceUntilIdle()

        assertNull(picked.single().single().readBytes())
    }
}
