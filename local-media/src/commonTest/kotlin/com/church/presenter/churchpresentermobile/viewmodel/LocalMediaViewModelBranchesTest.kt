package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.present.FakeVideoFiles
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoFiles
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.cueFor
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Media tab when the screen, the server address or the player have moved on from what the tap expects. */
class LocalMediaViewModelBranchesTest {

    private class Harness {
        val published = mutableListOf<SlideEnvelope>()
        val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry()) { published += it }
        var ids = 0
        val library = VideoLibrary(FakeVideoFiles(), InMemoryFileStorage(), newId = { "v${++ids}" }, now = { 0L })
            .also { it.serveFrom("http://10.0.0.2:8766") }
        val transport = VideoTransport(clock = { 0L }).also {
            engine.videoCue = it::cueFor
            it.onChange = engine::refreshVideo
        }
        val viewModel = LocalMediaViewModel(library, transport, engine)
    }

    private fun picked(name: String, size: Long = 8L) =
        PickedMediaFile(name, size) { channel, _ -> channel.writeFully(ByteArray(size.toInt())) }

    private suspend fun TestScope.withHarness(block: suspend TestScope.(Harness) -> Unit) {
        val h = Harness()
        try {
            block(h)
        } finally {
            tearDown(h.viewModel)
        }
    }

    @Test
    fun `selecting the loaded video after the server moved reloads it from the new address`() = runVmTest {
        withHarness { h ->
            h.viewModel.import(picked("a.mp4"))
            runCurrent()
            val seq = h.transport.state.value.seq

            h.library.serveFrom("http://10.0.0.9:8766")
            h.viewModel.select(h.library.videos.value.single())

            assertTrue(h.transport.state.value.seq > seq)
            assertEquals("http://10.0.0.9:8766/video/v1.mp4", h.transport.state.value.url)
            assertEquals("http://10.0.0.9:8766/video/v1.mp4", h.engine.deck.value.slideAt(0)?.mediaUrl)
        }
    }

    @Test
    fun `live replaces a different video deck with the loaded one`() = runVmTest {
        withHarness { h ->
            h.viewModel.import(picked("a.mp4"))
            runCurrent()
            h.engine.loadDeck(SlideDeckBuilder.fromVideo("http://elsewhere/clip.mp4", "Clip"))

            h.viewModel.onAction(VideoAction.ToggleLive)
            runCurrent()

            assertEquals(h.transport.state.value.url, h.published.last().slide?.mediaUrl)
            assertTrue(h.viewModel.isOnScreen.value)
        }
    }

    @Test
    fun `live puts the video back after a notice was opened`() = runVmTest {
        withHarness { h ->
            h.viewModel.import(picked("a.mp4"))
            runCurrent()
            h.engine.loadDeck(SlideDeckBuilder.fromAnnouncement("Coffee after the service", null, "n"))

            h.viewModel.onAction(VideoAction.ToggleLive)
            runCurrent()

            assertEquals(h.transport.state.value.url, h.published.last().slide?.mediaUrl)
        }
    }

    @Test
    fun `clear unloads a video that was loaded but never put up`() = runVmTest {
        withHarness { h ->
            h.viewModel.import(picked("a.mp4"))
            runCurrent()

            h.viewModel.onAction(VideoAction.Clear)
            runCurrent()

            assertTrue(h.engine.deck.value.isEmpty)
        }
    }

    @Test
    fun `clear after the screen was already emptied sends nothing more`() = runVmTest {
        withHarness { h ->
            h.viewModel.import(picked("a.mp4"))
            runCurrent()
            h.engine.clear()
            val sent = h.published.size

            h.viewModel.onAction(VideoAction.Clear)
            runCurrent()

            assertEquals(sent, h.published.size)
        }
    }

    @Test
    fun `a file of unknown size still imports and loads`() = runVmTest {
        withHarness { h ->
            h.viewModel.import(picked("a.mp4", size = 0L))
            assertEquals(0f, h.viewModel.importProgress.value)
            runCurrent()

            assertNull(h.viewModel.importProgress.value)
            assertEquals("a", h.viewModel.transportState.value.video?.title)
        }
    }

    @Test
    fun `deleting with nothing loaded only removes the video`() = runVmTest {
        withHarness { h ->
            h.viewModel.import(picked("a.mp4"))
            runCurrent()
            h.transport.unload()

            h.viewModel.delete(h.library.videos.value.single())

            assertTrue(h.library.videos.value.isEmpty())
            assertTrue(h.published.isEmpty())
        }
    }

    @Test
    fun `progress is shown while a slow video copies and never past the end`() = runVmTest {
        val stored = FakeVideoFiles()
        val finish = CompletableDeferred<Unit>()
        val slow = object : VideoFiles by stored {
            override suspend fun importFrom(file: PickedMediaFile, name: String, onProgress: (Long) -> Unit): Long {
                onProgress(file.sizeBytes / 2)
                finish.await()
                return stored.importFrom(file, name, onProgress)
            }
        }
        val library = VideoLibrary(slow, InMemoryFileStorage(), newId = { "a" }, now = { 0L })
        library.serveFrom("http://phone")
        val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry())
        val vm = LocalMediaViewModel(library, VideoTransport(clock = { 0L }), engine)
        try {
            vm.import(picked("a.mp4", size = 100L))
            runCurrent()
            assertEquals(0.5f, vm.importProgress.value)
            assertTrue(vm.videos.value.isEmpty())

            finish.complete(Unit)
            runCurrent()

            assertNull(vm.importProgress.value)
            assertEquals("a", vm.transportState.value.video?.id)
        } finally {
            tearDown(vm)
        }
    }
}
