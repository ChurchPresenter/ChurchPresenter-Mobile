package com.church.presenter.churchpresentermobile.ui

import android.content.Intent
import io.mockk.every
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The two exporters composed for real: what a press writes, shares, and reports. */
class ExporterCompositionTest {

    private val share = ShareFixture()
    private val registry = FakeResultRegistry()

    @AfterTest
    fun tearDown() = share.close()

    @Test
    fun `TextDocumentExporter writes once per press while a write is under way`() = runTest {
        val errors = mutableListOf<String>()
        var shared = CompletableDeferred<Unit>()
        every { share.context.startActivity(any()) } answers { shared.complete(Unit) }
        var press: (TextDocumentWriter, String) -> Unit = { _, _ -> }
        val composition = composeOnce(backgroundScope.coroutineContext, share.context, registry) {
            TextDocumentExporter(onError = { errors += it }) { press = it }
        }

        press({ emit -> emit("first") }, "songs.json")
        press({ emit -> emit("second") }, "songs.json")
        awaitIo(shared)
        assertEquals("first", share.sharedFile.captured.readText())

        shared = CompletableDeferred()
        press({ emit -> emit("again") }, "songs.json")
        awaitIo(shared)

        assertEquals("again", share.sharedFile.captured.readText())
        verify(exactly = 2) { share.context.startActivity(share.chooser) }
        verify { anyConstructed<Intent>().setType("application/json") }
        assertTrue(errors.isEmpty())
        composition.dispose()
    }

    @Test
    fun `TextDocumentExporter — a failed write is reported and the next press still works`() = runTest {
        val reported = CompletableDeferred<Unit>()
        val errors = mutableListOf<String>()
        val shared = CompletableDeferred<Unit>()
        every { share.context.startActivity(any()) } answers { shared.complete(Unit) }
        var press: (TextDocumentWriter, String) -> Unit = { _, _ -> }
        val composition = composeOnce(backgroundScope.coroutineContext, share.context, registry) {
            TextDocumentExporter(onError = {
                errors += it
                reported.complete(Unit)
            }) { press = it }
        }

        press({ error("disk full") }, "songs.json")
        awaitIo(reported)
        press({ emit -> emit("[]") }, "songs.json")
        awaitIo(shared)

        assertEquals(listOf("disk full"), errors)
        assertEquals("[]", share.sharedFile.captured.readText())
        composition.dispose()
    }

    @Test
    fun `BinaryDocumentExporter shares the bytes under the given name and type`() = runTest {
        val errors = mutableListOf<String>()
        var press: (ByteArray, String, String) -> Unit = { _, _, _ -> }
        val composition = composeOnce(backgroundScope.coroutineContext, share.context, registry) {
            BinaryDocumentExporter(onError = { errors += it }) { press = it }
        }

        press(byteArrayOf(9, 8), "deck.pptx", "application/zip")

        assertEquals("deck.pptx", share.sharedFile.captured.name)
        assertEquals(listOf<Byte>(9, 8), share.sharedFile.captured.readBytes().toList())
        verify { anyConstructed<Intent>().setType("application/zip") }
        verify { share.context.startActivity(share.chooser) }
        assertTrue(errors.isEmpty())
        composition.dispose()
    }
}
