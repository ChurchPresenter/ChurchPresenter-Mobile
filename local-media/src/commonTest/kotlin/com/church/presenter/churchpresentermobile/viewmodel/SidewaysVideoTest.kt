package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.model.VideoSound
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.present.FakeVideoFiles
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoFiles
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoProbe
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.cueFor
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Videos filmed upright, which some TVs play lying down: fixed as they are added, or with the button. */
class SidewaysVideoTest {

    private class Harness {
        val stored = FakeVideoFiles()

        /** Completed to let a conversion finish; done from the start unless a test holds it. */
        var gate = CompletableDeferred(Unit)
        var conversions = 0
        val files = object : VideoFiles by stored {
            override val canStandUp = true
            override suspend fun standUp(name: String, target: String, onProgress: (Float) -> Unit) {
                conversions++
                onProgress(0.25f)
                gate.await()
                stored.files[target] = ByteArray(4)
            }

            override suspend fun probe(name: String, thumbName: String): VideoProbe =
                if ("wide" in name) VideoProbe(5_000L, 1920, 1080) else VideoProbe(5_000L, 1080, 1920)
        }
        val published = mutableListOf<SlideEnvelope>()
        val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry()) { published += it }
        var ids = 0
        val library = VideoLibrary(files, InMemoryFileStorage(), newId = { "v${++ids}" }, now = { 0L })
            .also { it.serveFrom("http://10.0.0.2:8766") }
        val transport = VideoTransport(clock = { 0L }).also {
            engine.videoCue = it::cueFor
            it.onChange = engine::refreshVideo
        }
        val viewModel = LocalMediaViewModel(library, transport, engine)
        val loadedFile: String? get() = transport.state.value.video?.fileName
    }

    private fun picked(name: String) =
        PickedMediaFile(name, 8L) { channel, _ -> channel.writeFully(ByteArray(8)) }

    private fun withHarness(block: suspend TestScope.(Harness) -> Unit) = runVmTest {
        val h = Harness()
        try {
            block(h)
        } finally {
            tearDown(h.viewModel)
        }
    }

    @Test
    fun `an upright video added where the phone can cast comes in already fixed`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"), readyForTv = true)
        runCurrent()

        assertEquals("v1-wide.mp4", h.loadedFile)
        assertNull(h.viewModel.importProgress.value)
        assertNull(h.viewModel.fixProgress.value)
    }

    @Test
    fun `an upright video is added as it came where the phone cannot cast`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()

        assertEquals("v1.mp4", h.loadedFile)
        assertEquals(0, h.conversions)
    }

    @Test
    fun `adding goes on until the fixing is done and says how far it is`() = withHarness { h ->
        h.gate = CompletableDeferred()
        h.viewModel.import(picked("a.mp4"), readyForTv = true)
        runCurrent()

        assertEquals(0.25f, h.viewModel.fixProgress.value)
        assertNotNull(h.viewModel.importProgress.value, "another cannot be added meanwhile")
        assertNull(h.loadedFile)

        h.gate.complete(Unit)
        runCurrent()
        assertEquals("v1-wide.mp4", h.loadedFile)
    }

    @Test
    fun `a video that cannot be fixed is added all the same and says why`() = withHarness { h ->
        h.gate = CompletableDeferred<Unit>().also { it.completeExceptionally(IllegalStateException("no encoder")) }
        h.viewModel.import(picked("a.mp4"), readyForTv = true)
        runCurrent()

        assertEquals("v1.mp4", h.loadedFile)
        assertTrue("no encoder" in assertNotNull(h.viewModel.message.value))
        assertNull(h.viewModel.fixProgress.value)
    }

    @Test
    fun `the button swaps the loaded video for the fixed one and takes the old one off the screen`() =
        withHarness { h ->
            h.viewModel.import(picked("a.mp4"))
            runCurrent()
            h.viewModel.onAction(VideoAction.ToggleLive)
            runCurrent()

            h.viewModel.onAction(VideoAction.FixSideways)
            runCurrent()

            assertEquals("v1-wide.mp4", h.loadedFile)
            assertEquals("http://10.0.0.2:8766/video/v1-wide.mp4", h.engine.deck.value.slideAt(0)?.mediaUrl)
            assertFalse(h.viewModel.isOnScreen.value, "the room is not shown the new one unasked")
        }

    @Test
    fun `a video opened meanwhile stays in the player`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.viewModel.import(picked("b.mp4"))
        runCurrent()
        h.viewModel.open("v1")
        h.gate = CompletableDeferred()
        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()

        h.viewModel.open("v2")
        h.gate.complete(Unit)
        runCurrent()

        assertEquals("v2.mp4", h.loadedFile)
        assertEquals("v1-wide.mp4", h.library.videos.value.single { it.id == "v1" }.fileName)
    }

    @Test
    fun `pressing it twice or with nothing to fix does nothing more`() = withHarness { h ->
        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()
        assertEquals(0, h.conversions, "nothing is loaded")

        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.gate = CompletableDeferred()
        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()
        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()
        h.gate.complete(Unit)
        runCurrent()
        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()

        assertEquals(1, h.conversions)
        assertEquals("v1-wide.mp4", h.loadedFile)
    }

    private fun TestScope.keepFixing(h: Harness) {
        backgroundScope.launch { h.viewModel.keepReadyForTv() }
        runCurrent()
    }

    private val Harness.fileNames get() = library.videos.value.map { it.fileName }

    @Test
    fun `videos already in the list are fixed one after another with nothing pressed`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.viewModel.import(picked("b.mp4"))
        runCurrent()

        keepFixing(h)

        assertEquals(listOf("v2-wide.mp4", "v1-wide.mp4"), h.fileNames)
        assertEquals("v2-wide.mp4", h.loadedFile, "the player has the new file too")
        assertEquals(2, h.conversions)
        assertNull(h.viewModel.fixProgress.value)
    }

    @Test
    fun `nothing is started while a video is on the hall screen`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.viewModel.onAction(VideoAction.ToggleLive)

        keepFixing(h)
        assertEquals(0, h.conversions)

        h.viewModel.onAction(VideoAction.Clear)
        runCurrent()
        assertEquals("v1-wide.mp4", h.loadedFile)
    }

    @Test
    fun `a video put up while it is fixed is not touched until it comes down`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.gate = CompletableDeferred()
        keepFixing(h)
        h.viewModel.onAction(VideoAction.ToggleLive)
        h.gate.complete(Unit)
        runCurrent()

        assertTrue(h.viewModel.isOnScreen.value)
        assertEquals("v1.mp4", h.loadedFile)
        assertNull(h.viewModel.fixProgress.value, "the button can be pressed")

        h.viewModel.onAction(VideoAction.Clear)
        runCurrent()
        assertEquals("v1-wide.mp4", h.loadedFile)
        assertEquals(1, h.conversions)
    }

    @Test
    fun `the button has the fixed one at once instead of waiting`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.gate = CompletableDeferred()
        keepFixing(h)
        h.viewModel.onAction(VideoAction.ToggleLive)
        h.gate.complete(Unit)
        runCurrent()

        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()

        assertEquals("v1-wide.mp4", h.loadedFile)
        assertFalse(h.viewModel.isOnScreen.value)
        assertEquals(1, h.conversions)
    }

    @Test
    fun `one that fails is tried once and left as it was`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.gate = CompletableDeferred<Unit>().also { it.completeExceptionally(IllegalStateException("no encoder")) }

        keepFixing(h)

        assertEquals(listOf("v1.mp4"), h.fileNames)
        assertEquals(1, h.conversions)
        assertNull(h.viewModel.message.value, "nobody asked for it")
    }

    @Test
    fun `leaving while a new file waits throws it away`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.gate = CompletableDeferred()
        val fixing = backgroundScope.launch { h.viewModel.keepReadyForTv() }
        runCurrent()
        h.viewModel.onAction(VideoAction.ToggleLive)
        h.gate.complete(Unit)
        runCurrent()

        fixing.cancel()
        runCurrent()

        assertEquals(listOf("v1.mp4"), h.fileNames)
        assertFalse("v1-wide.mp4" in h.stored.files)
    }

    @Test
    fun `a video being previewed is not swapped until it is paused`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.viewModel.onAction(VideoAction.TogglePlay)

        keepFixing(h)
        assertEquals("v1.mp4", h.loadedFile)

        h.viewModel.onAction(VideoAction.TogglePlay)
        runCurrent()
        assertEquals("v1-wide.mp4", h.loadedFile)
    }

    @Test
    fun `opening another video lets the waiting one be swapped`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.viewModel.import(picked("b.mp4"))
        runCurrent()
        h.viewModel.onAction(VideoAction.TogglePlay)
        keepFixing(h)
        assertEquals(listOf("v2.mp4", "v1.mp4"), h.fileNames)

        h.viewModel.open("v1")
        runCurrent()

        assertEquals(listOf("v2-wide.mp4", "v1-wide.mp4"), h.fileNames)
        assertEquals("v1-wide.mp4", h.loadedFile)
    }

    @Test
    fun `with no video there is nothing to put up or take down`() = withHarness { h ->
        h.viewModel.onAction(VideoAction.ToggleLive)
        h.viewModel.onAction(VideoAction.Clear)
        h.viewModel.open("gone")
        runCurrent()

        assertFalse(h.viewModel.isOnScreen.value)
        assertNull(h.loadedFile)
    }

    @Test
    fun `a video is fixed with nothing in the player and stays out of it`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.viewModel.import(picked("b.mp4"))
        runCurrent()
        h.viewModel.delete(h.library.videos.value.first())

        keepFixing(h)

        assertEquals(listOf("v1-wide.mp4"), h.fileNames)
        assertNull(h.loadedFile)
    }

    @Test
    fun `pressing the button for one while another is fixed starts nothing`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.viewModel.import(picked("b.mp4"))
        runCurrent()
        h.gate = CompletableDeferred()
        keepFixing(h)
        h.viewModel.open("v1")

        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()

        assertEquals(1, h.conversions)
        assertEquals("v1.mp4", h.loadedFile)
    }

    @Test
    fun `the sound goes where it is sent`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()

        h.viewModel.onAction(VideoAction.SetSound(VideoSound.OFF))

        assertEquals(VideoSound.OFF, h.transport.state.value.sound)
    }

    @Test
    fun `a video deleted while the button fixes it leaves the player empty`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.gate = CompletableDeferred()
        h.viewModel.onAction(VideoAction.FixSideways)
        runCurrent()

        h.viewModel.delete(h.library.videos.value.single())
        h.gate.complete(Unit)
        runCurrent()

        assertNull(h.loadedFile)
        assertTrue(h.stored.files.keys.none { it.endsWith(".mp4") })
    }

    @Test
    fun `a video deleted while it is fixed unasked does not come back`() = withHarness { h ->
        h.viewModel.import(picked("a.mp4"))
        runCurrent()
        h.gate = CompletableDeferred()
        keepFixing(h)

        h.viewModel.delete(h.library.videos.value.single())
        h.gate.complete(Unit)
        runCurrent()

        assertTrue(h.fileNames.isEmpty())
        assertNull(h.loadedFile)
        assertNull(h.viewModel.fixProgress.value)
    }
}
