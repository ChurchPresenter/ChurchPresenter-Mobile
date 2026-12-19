package com.church.presenter.churchpresentermobile.pickers

import android.content.Context
import android.net.Uri
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.ui.MAX_MEDIA_UPLOAD_BYTES
import com.church.presenter.churchpresentermobile.ui.MEDIA_FILE_EXTENSIONS
import com.church.presenter.churchpresentermobile.ui.MediaFilePicker
import com.church.presenter.churchpresentermobile.ui.standalone.AudioPicker
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.readRemaining
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.io.readByteArray
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** How long a picker's real Dispatchers.IO read may take before the test fails instead of hanging. */
private const val IO_BUDGET_MS = 5_000L

private const val MEGABYTE = 1024L * 1024

/**
 * The media and music pickers, through a real composition: what they ask for, refuse and hand over.
 *
 * Outside the `ui` package because testDebugUnitTest leaves that one out: its tests need Skia, these do not.
 */
class MediaFilePickerTest {

    private val registry = FakeResultRegistry()
    private val picked = mutableListOf<PickedMediaFile?>()
    private val errors = mutableListOf<String>()

    private fun contextFor(resolver: FakeResolver): Context = mockk {
        every { applicationContext } returns this@mockk
        every { contentResolver } returns resolver.resolver
    }

    /** Composes the media picker, opens it, and answers with [uri], whose provider says [doc]. */
    private suspend fun TestScope.pick(
        uri: Uri?,
        doc: FakeDocument = FakeDocument(),
        maxBytes: Long = MAX_MEDIA_UPLOAD_BYTES,
        extensions: Set<String> = MEDIA_FILE_EXTENSIONS,
    ): FakeResolver {
        val fake = FakeResolver(if (uri != null) mapOf(uri to doc) else emptyMap())
        val done = CompletableDeferred<Unit>()
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, contextFor(fake), registry) {
            MediaFilePicker(
                onFilePicked = {
                    picked += it
                    done.complete(Unit)
                },
                onError = { errors += it },
                maxBytes = maxBytes,
                extensions = extensions,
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

    private fun launchedTypes(): List<Any?> = (registry.launches.last().second as Array<*>).toList()

    /** What [file] writes when it is sent, and the progress it reports on the way. */
    private suspend fun sent(file: PickedMediaFile): Pair<ByteArray, List<Long>> {
        val progress = mutableListOf<Long>()
        val channel = ByteChannel()
        file.streamTo(channel) { progress += it }
        channel.close()
        return channel.readRemaining().readByteArray() to progress
    }

    @Test
    fun `a picked video is handed over unread and streamed when sent`() = runTest {
        val fake = pick(fakeUri(), FakeDocument(name = "Clip.MP4", size = 3, bytes = byteArrayOf(1, 2, 3)))

        val file = assertNotNull(picked.single())
        assertEquals("Clip.MP4", file.fileName)
        assertEquals(3, file.sizeBytes)
        assertEquals(0, fake.openCount)
        val (bytes, progress) = sent(file)
        assertContentEquals(byteArrayOf(1, 2, 3), bytes)
        assertEquals(listOf(3L), progress)
    }

    @Test
    fun `sound is offered unless only video will do`() = runTest {
        pick(null)
        assertTrue("audio/*" in launchedTypes())

        pick(null, extensions = setOf("mp4"))
        assertFalse("audio/*" in launchedTypes())
        assertTrue("video/*" in launchedTypes())
    }

    @Test
    fun `cancelling hands over nothing and reports nothing`() = runTest {
        pick(null)

        assertEquals(listOf<PickedMediaFile?>(null), picked)
        assertTrue(errors.isEmpty())
    }

    @Test
    fun `a file of another type is refused by name`() = runTest {
        pick(fakeUri(), FakeDocument(name = "notes.docx", bytes = byteArrayOf(1)))

        assertEquals(listOf<PickedMediaFile?>(null), picked)
        assertTrue(errors.single().contains(".docx"), errors.single())
    }

    @Test
    fun `a file over the limit is refused with both sizes`() = runTest {
        pick(fakeUri(), FakeDocument(name = "Long.mp4", size = 9 * MEGABYTE), maxBytes = 5 * MEGABYTE)

        assertEquals(listOf<PickedMediaFile?>(null), picked)
        assertTrue("9 MB" in errors.single() && "5 MB" in errors.single(), errors.single())
    }

    @Test
    fun `a provider that gives no name or size still hands the file over`() = runTest {
        val nameless = listOf(FakeDocument(), FakeDocument(hasRow = false), FakeDocument(noCursor = true))
        nameless.forEach { pick(fakeUri(), it) }

        assertEquals(nameless.size, picked.size)
        picked.forEach { file ->
            assertTrue(assertNotNull(file).fileName.startsWith("media_"), file?.fileName)
            assertEquals(0, file?.sizeBytes)
        }
    }

    @Test
    fun `a file gone by the time it is sent fails the send`() = runTest {
        pick(fakeUri(), FakeDocument(name = "Gone.mp4", size = 3))

        val file = assertNotNull(picked.single())
        assertFailsWith<IllegalStateException> { sent(file) }
    }

    @Test
    fun `the music picker hands over every track by name`() = runTest {
        val first = fakeUri()
        val second = fakeUri()
        val fake = FakeResolver(
            mapOf(
                first to FakeDocument(name = "Prelude.mp3", bytes = byteArrayOf(7)),
                second to FakeDocument(noCursor = true),
            ),
        )
        val tracks = mutableListOf<PickedMediaFile>()
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, contextFor(fake), registry) {
            AudioPicker(onPicked = { tracks += it }) { launch = it }
        }

        launch()
        registry.answer(listOf(first, second))
        composition.dispose()

        assertEquals(listOf<Any?>("audio/*"), launchedTypes())
        assertEquals(listOf("Prelude.mp3", "music.mp3"), tracks.map { it.fileName })
        assertContentEquals(byteArrayOf(7), sent(tracks.first()).first)
    }
}
