package com.church.presenter.churchpresentermobile.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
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
import kotlin.test.assertTrue

/** How long a picker's real Dispatchers.IO hop may take before the test fails instead of hanging. */
private const val IO_BUDGET_MS = 5_000L

/**
 * The pickers read on the real Dispatchers.IO, which the test clock cannot advance: wait, bounded,
 * for [done] to be completed by the callback the read ends in.
 */
internal suspend fun awaitIo(done: CompletableDeferred<Unit>) {
    withContext(Dispatchers.Default) { withTimeout(IO_BUDGET_MS) { done.await() } }
}

/** A picker's content slot: it receives the function that opens the system picker. */
internal typealias LaunchSlot = @Composable (launch: () -> Unit) -> Unit

/** What a picker handed over and reported, and a signal for when it has finished. */
private class Picks<T> {
    val picked = mutableListOf<T>()
    val errors = mutableListOf<String>()
    val done = CompletableDeferred<Unit>()
    val onPicked: (T) -> Unit = {
        picked += it
        done.complete(Unit)
    }
    val onError: (String) -> Unit = { errors += it }
}

/**
 * Drives the four pickers through a real composition: what each asks the system picker for, and
 * what reaches the caller when the picker answers with a document, with nothing, or with one that
 * cannot be read.
 */
class DocumentPickerCompositionTest {

    private val registry = FakeResultRegistry()

    private fun contextFor(vararg docs: Pair<Uri, FakeDocument>): Context =
        mockk { every { contentResolver } returns FakeResolver(mapOf(*docs)).resolver }

    /**
     * Composes a picker, presses its launch, answers with [result] and waits for [picks] to be
     * handed something, before leaving the screen (which cancels the picker's work).
     */
    private suspend fun TestScope.pick(
        context: Context,
        result: Any?,
        picks: Picks<*>,
        picker: @Composable (LaunchSlot) -> Unit,
    ) {
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, context, registry) { picker { launch = it } }
        launch()
        registry.answer(result)
        awaitIo(picks.done)
        composition.dispose()
    }

    private fun launchedTypes(): List<Any?> = (registry.launches.single().second as Array<*>).toList()

    @Test
    fun `TextDocumentPicker asks for library types and hands over the picked file`() = runTest {
        val uri = fakeUri()
        val picks = Picks<PickedTextFile?>()
        val context = contextFor(uri to FakeDocument(name = "songs.json", bytes = "[]".encodeToByteArray()))
        pick(context, uri, picks) { content ->
            TextDocumentPicker(picks.onPicked, picks.onError, content)
        }

        assertEquals(listOf("application/json", "text/plain", "application/octet-stream", "*/*"), launchedTypes())
        assertEquals(listOf<PickedTextFile?>(PickedTextFile("[]", "songs.json")), picks.picked)
        assertTrue(picks.errors.isEmpty())
    }

    @Test
    fun `TextDocumentPicker — cancelling hands over null with no error`() = runTest {
        val picks = Picks<PickedTextFile?>()
        pick(contextFor(), null, picks) { content -> TextDocumentPicker(picks.onPicked, picks.onError, content) }

        assertEquals(listOf<PickedTextFile?>(null), picks.picked)
        assertTrue(picks.errors.isEmpty())
    }

    @Test
    fun `TextDocumentPicker — an unreadable file hands over null and says why`() = runTest {
        val uri = fakeUri()
        val picks = Picks<PickedTextFile?>()
        pick(contextFor(uri to FakeDocument(name = "gone.json")), uri, picks) { content ->
            TextDocumentPicker(picks.onPicked, picks.onError, content)
        }

        assertEquals(listOf<PickedTextFile?>(null), picks.picked)
        assertEquals(listOf("Could not read that file"), picks.errors)
    }

    @Test
    fun `BinaryDocumentPicker asks for XML types and hands over the picked file`() = runTest {
        val uri = fakeUri()
        val picks = Picks<PickedBinaryFile?>()
        pick(contextFor(uri to FakeDocument(name = "kjv.xml", bytes = byteArrayOf(1, 2))), uri, picks) { content ->
            BinaryDocumentPicker(picks.onPicked, picks.onError, content)
        }

        assertEquals(listOf("text/xml", "application/xml", "application/octet-stream", "*/*"), launchedTypes())
        assertEquals("kjv.xml", picks.picked.single()?.fileName)
        assertContentEquals(byteArrayOf(1, 2), picks.picked.single()?.bytes)
    }

    @Test
    fun `BinaryDocumentPicker — cancelling hands over null`() = runTest {
        val picks = Picks<PickedBinaryFile?>()
        pick(contextFor(), null, picks) { content -> BinaryDocumentPicker(picks.onPicked, picks.onError, content) }

        assertEquals(listOf<PickedBinaryFile?>(null), picks.picked)
        assertTrue(picks.errors.isEmpty())
    }

    @Test
    fun `MultiDocumentPicker hands over every readable file and owns up to the rest`() = runTest {
        val good = fakeUri()
        val gone = fakeUri()
        val picks = Picks<List<PickedBinaryFile>>()
        val context = contextFor(good to FakeDocument(name = "a.txt", bytes = byteArrayOf(1)), gone to FakeDocument())
        pick(context, listOf(good, gone), picks) { content ->
            MultiDocumentPicker(picks.onPicked, picks.onError, content)
        }

        assertEquals(listOf("application/json", "text/plain", "application/octet-stream", "*/*"), launchedTypes())
        assertEquals(listOf(listOf("a.txt")), picks.picked.map { files -> files.map { it.fileName } })
        assertEquals(listOf("Some files could not be read and were skipped"), picks.errors)
    }

    @Test
    fun `MultiDocumentPicker — cancelling hands over an empty list`() = runTest {
        val picks = Picks<List<PickedBinaryFile>>()
        pick(contextFor(), emptyList<Uri>(), picks) { content ->
            MultiDocumentPicker(picks.onPicked, picks.onError, content)
        }

        assertEquals(listOf(emptyList<PickedBinaryFile>()), picks.picked)
        assertTrue(picks.errors.isEmpty())
    }

    @Test
    fun `ImageFilePicker asks for images and hands over the picture`() = runTest {
        val uri = fakeUri(lastPathSegment = "IMG_7.png")
        val picks = Picks<PickedBinaryFile?>()
        pick(contextFor(uri to FakeDocument(bytes = byteArrayOf(3))), uri, picks) { content ->
            ImageFilePicker(picks.onPicked, picks.onError, content)
        }

        assertEquals(listOf("image/*"), launchedTypes())
        assertEquals("IMG_7.png", picks.picked.single()?.fileName)
    }

    @Test
    fun `ImageFilePicker — cancelling hands over null and an unreadable picture says why`() = runTest {
        val cancelled = Picks<PickedBinaryFile?>()
        pick(contextFor(), null, cancelled) { content ->
            ImageFilePicker(cancelled.onPicked, cancelled.onError, content)
        }
        assertEquals(listOf<PickedBinaryFile?>(null), cancelled.picked)

        val uri = fakeUri()
        val failed = Picks<PickedBinaryFile?>()
        pick(contextFor(uri to FakeDocument()), uri, failed) { content ->
            ImageFilePicker(failed.onPicked, failed.onError, content)
        }
        assertEquals(listOf<PickedBinaryFile?>(null), failed.picked)
        assertEquals(listOf("Could not read that picture"), failed.errors)
    }
}
