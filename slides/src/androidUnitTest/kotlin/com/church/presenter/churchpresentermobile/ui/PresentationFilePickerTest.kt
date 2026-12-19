package com.church.presenter.churchpresentermobile.ui

import android.content.Context
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How long the picker's real Dispatchers.IO read may take before the test fails instead of hanging. */
private const val IO_BUDGET_MS = 5_000L

private const val MEGABYTE = 1024L * 1024

/** The deck picker, through a real composition: what it asks Android for, and what each answer hands over. */
class PresentationFilePickerTest {

    private val registry = FakeResultRegistry()
    private val picked = mutableListOf<PickedFile?>()
    private val errors = mutableListOf<String>()

    private fun contextFor(resolver: FakeResolver): Context =
        mockk { every { contentResolver } returns resolver.resolver }

    /** Composes the picker, opens it, and answers with [uri], whose provider says [doc]. */
    private suspend fun TestScope.pick(uri: Uri?, doc: FakeDocument = FakeDocument()): FakeResolver {
        val fake = FakeResolver(if (uri != null) mapOf(uri to doc) else emptyMap())
        val done = CompletableDeferred<Unit>()
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, contextFor(fake), registry) {
            PresentationFilePicker(
                onFilePicked = {
                    picked += it
                    done.complete(Unit)
                },
                onError = { errors += it },
            ) { launch = it }
        }
        launch()
        registry.answer(uri)
        // The read hops to the real Dispatchers.IO, which the test clock cannot advance.
        withContext(Dispatchers.Default) { withTimeout(IO_BUDGET_MS) { done.await() } }
        testScheduler.advanceUntilIdle()
        composition.dispose()
        return fake
    }

    @Test
    fun `the picker asks for the deck types and hands over the file`() = runTest {
        pick(fakeUri(), FakeDocument(name = "Sermon.pptx", size = 3, bytes = byteArrayOf(1, 2, 3)))

        val types = (registry.launches.single().second as Array<*>).toList()
        assertTrue("application/pdf" in types)
        assertTrue("application/vnd.ms-powerpoint" in types)
        assertEquals("Sermon.pptx", picked.single()?.fileName)
        assertContentEquals(byteArrayOf(1, 2, 3), picked.single()?.bytes)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `cancelling hands over nothing and reports nothing`() = runTest {
        pick(null)

        assertEquals(listOf<PickedFile?>(null), picked)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `a file that is not a deck is turned away without being read`() = runTest {
        val fake = pick(fakeUri(), FakeDocument(name = "notes.docx", bytes = byteArrayOf(1)))

        assertEquals(listOf<PickedFile?>(null), picked)
        assertEquals(0, fake.openCount)
    }

    @Test
    fun `the file type is read whatever its case`() = runTest {
        pick(fakeUri(), FakeDocument(name = "SERMON.KEY", bytes = byteArrayOf(1)))

        assertEquals("SERMON.KEY", picked.single()?.fileName)
    }

    @Test
    fun `a deck too large to hold is refused with its size and is not read`() = runTest {
        val fake = pick(
            fakeUri(),
            FakeDocument(name = "Big.pdf", size = 90 * MEGABYTE, bytes = byteArrayOf(1)),
        )

        assertEquals(listOf<PickedFile?>(null), picked)
        assertTrue(errors.single().contains("90 MB"), errors.single())
        assertEquals(0, fake.openCount)
    }

    @Test
    fun `a deck at the size limit is still accepted`() = runTest {
        pick(fakeUri(), FakeDocument(name = "Edge.pdf", size = 75 * MEGABYTE, bytes = byteArrayOf(1)))

        assertNotNull(picked.single())
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `a deck that cannot be opened hands over nothing`() = runTest {
        pick(fakeUri(), FakeDocument(name = "Gone.ppt"))

        assertEquals(listOf<PickedFile?>(null), picked)
    }

    @Test
    fun `a provider that gives no name still hands the deck over under a made-up one`() = runTest {
        val nameless = listOf(
            FakeDocument(bytes = byteArrayOf(1)),
            FakeDocument(hasRow = false, bytes = byteArrayOf(1)),
            FakeDocument(noCursor = true, bytes = byteArrayOf(1)),
        )
        nameless.forEach { pick(fakeUri(), it) }

        assertEquals(nameless.size, picked.size)
        picked.forEach { file ->
            val name = assertNotNull(file).fileName
            assertTrue(name.startsWith("presentation_") && name.endsWith(".pptx"), name)
        }
    }

    @Test
    fun `a caller that ignores errors is still told nothing was picked`() = runTest {
        val uri = fakeUri()
        val fake = FakeResolver(mapOf(uri to FakeDocument(name = "Big.pdf", size = 90 * MEGABYTE)))
        val done = CompletableDeferred<PickedFile?>()
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, contextFor(fake), registry) {
            PresentationFilePicker(onFilePicked = { done.complete(it) }) { launch = it }
        }

        launch()
        registry.answer(uri)

        assertNull(withContext(Dispatchers.Default) { withTimeout(IO_BUDGET_MS) { done.await() } })
        composition.dispose()
    }
}
