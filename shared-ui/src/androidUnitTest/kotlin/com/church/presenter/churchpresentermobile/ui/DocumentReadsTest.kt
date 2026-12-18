package com.church.presenter.churchpresentermobile.ui

import io.mockk.every
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val MB = 1024L * 1024

class DocumentReadsTest {

    private fun resolverFor(doc: FakeDocument) = fakeUri().let { uri -> uri to FakeResolver(mapOf(uri to doc)) }

    @Test
    fun `nameAndSize reads the provider's name and size columns`() {
        val (uri, fake) = resolverFor(FakeDocument(name = "hymns.cpset", size = 42))
        assertEquals("hymns.cpset" to 42L, nameAndSize(fake.resolver, uri))
    }

    @Test
    fun `nameAndSize — a provider without those columns gives no name and size zero`() {
        val (uri, fake) = resolverFor(FakeDocument())
        assertEquals(null to 0L, nameAndSize(fake.resolver, uri))
    }

    @Test
    fun `nameAndSize — an empty cursor or no cursor gives no name and size zero`() {
        val (empty, emptyFake) = resolverFor(FakeDocument(name = "x", size = 1, hasRow = false))
        val (none, noneFake) = resolverFor(FakeDocument(noCursor = true))
        assertEquals(null to 0L, nameAndSize(emptyFake.resolver, empty))
        assertEquals(null to 0L, nameAndSize(noneFake.resolver, none))
    }

    @Test
    fun `readTextDocument decodes the content and keeps the provider's name`() {
        val (uri, fake) = resolverFor(FakeDocument(name = "songs.json", size = 5, bytes = "héllo".encodeToByteArray()))
        val picked = readTextDocument(fake.resolver, uri)
        assertEquals(PickedTextFile(text = "héllo", fileName = "songs.json"), picked)
    }

    @Test
    fun `readTextDocument — a nameless document is called import`() {
        val (uri, fake) = resolverFor(FakeDocument(bytes = "{}".encodeToByteArray()))
        assertEquals("import", readTextDocument(fake.resolver, uri).fileName)
    }

    @Test
    fun `readTextDocument refuses a file over 25 MB without opening it`() {
        val (uri, fake) = resolverFor(FakeDocument(name = "video.mp4", size = 25 * MB + 1, bytes = ByteArray(1)))
        val failure = assertFailsWith<IllegalStateException> { readTextDocument(fake.resolver, uri) }
        assertEquals("That file is too large to be a song library", failure.message)
        assertEquals(0, fake.openCount)
    }

    @Test
    fun `readTextDocument — a document that cannot be opened says so`() {
        val (uri, fake) = resolverFor(FakeDocument(name = "gone.json", size = 1))
        val failure = assertFailsWith<IllegalStateException> { readTextDocument(fake.resolver, uri) }
        assertEquals("Could not read that file", failure.message)
    }

    @Test
    fun `readBinaryDocument returns the bytes and the provider's name`() {
        val (uri, fake) = resolverFor(FakeDocument(name = "kjv.xml", size = 3, bytes = byteArrayOf(1, 2, 3)))
        val picked = readBinaryDocument(fake.resolver, uri)
        assertContentEquals(byteArrayOf(1, 2, 3), picked.bytes)
        assertEquals("kjv.xml", picked.fileName)
    }

    @Test
    fun `readBinaryDocument — a nameless document is called import xml`() {
        val (uri, fake) = resolverFor(FakeDocument(bytes = byteArrayOf(9)))
        assertEquals("import.xml", readBinaryDocument(fake.resolver, uri).fileName)
    }

    @Test
    fun `readBinaryDocument refuses a file over 64 MB and one that cannot be opened`() {
        val (big, bigFake) = resolverFor(FakeDocument(size = 64 * MB + 1, bytes = ByteArray(1)))
        val (gone, goneFake) = resolverFor(FakeDocument(size = 1))
        assertEquals(
            "That file is too large to be a Bible",
            assertFailsWith<IllegalStateException> { readBinaryDocument(bigFake.resolver, big) }.message,
        )
        assertEquals(0, bigFake.openCount)
        assertEquals(
            "Could not read that file",
            assertFailsWith<IllegalStateException> { readBinaryDocument(goneFake.resolver, gone) }.message,
        )
    }

    @Test
    fun `readHymnFile returns the bytes under the provider's name`() {
        val (uri, fake) = resolverFor(FakeDocument(name = "hymnal.docx", bytes = byteArrayOf(7, 8)))
        val picked = readHymnFile(fake.resolver, uri)
        assertEquals("hymnal.docx", picked?.fileName)
        assertContentEquals(byteArrayOf(7, 8), picked?.bytes)
    }

    @Test
    fun `readHymnFile — no name column an empty cursor or no cursor all give hymn`() {
        val docs = listOf(
            FakeDocument(bytes = byteArrayOf(1)),
            FakeDocument(name = "x", hasRow = false, bytes = byteArrayOf(1)),
            FakeDocument(noCursor = true, bytes = byteArrayOf(1)),
        )
        docs.forEach { doc ->
            val (uri, fake) = resolverFor(doc)
            assertEquals("hymn", readHymnFile(fake.resolver, uri)?.fileName)
        }
    }

    @Test
    fun `readHymnFile skips a file that cannot be opened or is over 25 MB`() {
        val (gone, goneFake) = resolverFor(FakeDocument(name = "gone.txt"))
        val (big, bigFake) = resolverFor(FakeDocument(name = "big.txt", bytes = ByteArray((25 * MB + 1).toInt())))
        assertNull(readHymnFile(goneFake.resolver, gone))
        assertNull(readHymnFile(bigFake.resolver, big))
    }

    @Test
    fun `readImageFile names the picture after the uri's last segment`() {
        val uri = fakeUri(lastPathSegment = "IMG_0042.jpg")
        val fake = FakeResolver(mapOf(uri to FakeDocument(bytes = byteArrayOf(4))))
        val picked = readImageFile(fake.resolver, uri)
        assertEquals("IMG_0042.jpg", picked.fileName)
        assertContentEquals(byteArrayOf(4), picked.bytes)
    }

    @Test
    fun `readImageFile — a uri without a last segment is called picture`() {
        val (uri, fake) = resolverFor(FakeDocument(bytes = byteArrayOf(4)))
        assertEquals("picture", readImageFile(fake.resolver, uri).fileName)
    }

    @Test
    fun `readImageFile refuses a picture that cannot be opened or is over 64 MB`() {
        val (gone, goneFake) = resolverFor(FakeDocument())
        val (big, bigFake) = resolverFor(FakeDocument(bytes = ByteArray((64 * MB + 1).toInt())))
        assertEquals(
            "Could not read that picture",
            assertFailsWith<IllegalStateException> { readImageFile(goneFake.resolver, gone) }.message,
        )
        assertEquals(
            "That picture is too large",
            assertFailsWith<IllegalStateException> { readImageFile(bigFake.resolver, big) }.message,
        )
    }

    private class Outcome<T> {
        val picked = mutableListOf<T?>()
        val errors = mutableListOf<String>()
    }

    private fun <T : Any> TestScope.pick(read: () -> T): Outcome<T> {
        val outcome = Outcome<T>()
        val io = StandardTestDispatcher(testScheduler)
        deliverPick(io, "fallback", { outcome.picked += it }, { outcome.errors += it }, read)
        advanceUntilIdle()
        return outcome
    }

    @Test
    fun `deliverPick hands over what was read and reports no error`() = runTest {
        val outcome = pick { "the file" }
        assertEquals(listOf<String?>("the file"), outcome.picked)
        assertTrue(outcome.errors.isEmpty())
    }

    @Test
    fun `deliverPick — a failure hands over null and the failure's message`() = runTest {
        val outcome = pick<String> { error("That file is too large to be a Bible") }
        assertEquals(listOf<String?>(null), outcome.picked)
        assertEquals(listOf("That file is too large to be a Bible"), outcome.errors)
    }

    @Test
    fun `deliverPick — a failure without a message reports the fallback`() = runTest {
        val outcome = pick<String> { throw IllegalStateException() }
        assertEquals(listOf<String?>(null), outcome.picked)
        assertEquals(listOf("fallback"), outcome.errors)
    }

    @Test
    fun `deliverHymnFiles hands over every file it could read and owns up to the rest`() = runTest {
        val good = fakeUri()
        val gone = fakeUri()
        val throwing = fakeUri()
        val fake = FakeResolver(
            mapOf(good to FakeDocument(name = "a.txt", bytes = byteArrayOf(1)), gone to FakeDocument(name = "b.txt")),
        )
        val resolver = fake.resolver
        every { resolver.query(throwing, null, null, null, null) } throws SecurityException("revoked")
        val picked = mutableListOf<List<PickedBinaryFile>>()
        val errors = mutableListOf<String>()

        val io = StandardTestDispatcher(testScheduler)
        deliverHymnFiles(io, resolver, listOf(good, gone, throwing), { picked += it }, { errors += it })
        advanceUntilIdle()

        assertEquals(listOf(listOf("a.txt")), picked.map { files -> files.map { it.fileName } })
        assertEquals(listOf("Some files could not be read and were skipped"), errors)
    }

    @Test
    fun `deliverHymnFiles — when every file reads there is no error`() = runTest {
        val (uri, fake) = resolverFor(FakeDocument(name = "a.txt", bytes = byteArrayOf(1)))
        val picked = mutableListOf<List<PickedBinaryFile>>()
        val errors = mutableListOf<String>()

        val io = StandardTestDispatcher(testScheduler)
        deliverHymnFiles(io, fake.resolver, listOf(uri), { picked += it }, { errors += it })
        advanceUntilIdle()

        assertEquals(1, picked.single().size)
        assertTrue(errors.isEmpty())
    }
}
