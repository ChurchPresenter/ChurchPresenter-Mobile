package com.church.presenter.churchpresentermobile.ui.standalone

import android.media.MediaPlayer
import android.net.Uri
import android.view.SurfaceHolder
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.model.VIDEO_DRIFT_CHECK_MS
import com.church.presenter.churchpresentermobile.model.VideoCue
import com.church.presenter.churchpresentermobile.model.VideoEndAction
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The page and the video an output puts on the wall, from being composed to being taken off it. */
class OutputMediaViewTest {

    private val settings = mockk<WebSettings>(relaxed = true)
    private val completed = slot<MediaPlayer.OnCompletionListener>()
    private val opened = mutableListOf<String>()

    /** The view the frame holds: what the output adds is a stub, so calls on it are looked at here. */
    private val video = mockk<VideoView>(relaxed = true)

    @BeforeTest
    fun setUp() {
        mockkConstructor(WebView::class, VideoView::class, FrameLayout::class)
        every { anyConstructed<WebView>().settings } returns settings
        every { anyConstructed<VideoView>().holder } returns mockk<SurfaceHolder>(relaxed = true)
        every { anyConstructed<VideoView>().setOnCompletionListener(capture(completed)) } returns Unit
        every { anyConstructed<FrameLayout>().getChildAt(0) } returns video
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } answers {
            opened += firstArg<String>()
            mockk()
        }
    }

    @AfterTest
    fun tearDown() = unmockkAll()

    @Test
    fun `a page opens once and cannot read the phone`() = runTest {
        var url by mutableStateOf("https://church.example/a")
        var current = ""
        every { anyConstructed<WebView>().url } answers { current }
        every { anyConstructed<WebView>().loadUrl(any()) } answers { current = firstArg() }
        val output = ComposedOutput(this)
        output.show { OutputWebView(url, Modifier) }
        output.frame()

        verify(exactly = 1) { anyConstructed<WebView>().loadUrl("https://church.example/a") }
        verify { settings.allowFileAccess = false }
        verify { settings.allowContentAccess = false }

        url = "https://church.example/b"
        output.frame()
        assertEquals("https://church.example/b", current)

        url = " "
        output.frame()
        assertEquals("https://church.example/b", current, "a blank address leaves the page up")
    }

    @Test
    fun `a page taken off the wall stops running`() = runTest {
        val output = ComposedOutput(this)
        output.show { OutputWebView("https://church.example", Modifier) }

        output.leave()

        verify { anyConstructed<WebView>().stopLoading() }
        verify { anyConstructed<WebView>().loadUrl("about:blank") }
        verify { anyConstructed<WebView>().destroy() }
    }

    @Test
    fun `a video opens where it is served and stops when it is taken off the wall`() = runTest {
        val output = ComposedOutput(this)
        output.show { OutputVideoView(URL, VideoCue(playing = true), Modifier, muted = false, soundOnDevice = true) }
        advanceTimeBy(VIDEO_DRIFT_CHECK_MS * 2)
        runCurrent()
        assertEquals(listOf(URL), opened)

        output.leave()

        verify(exactly = 1) { video.stopPlayback() }
    }

    @Test
    fun `a clip that ends to black is covered until it plays again`() = runTest {
        var cue by mutableStateOf(VideoCue(playing = true, seq = 1, endAction = VideoEndAction.BLACK))
        val output = ComposedOutput(this)
        output.show { OutputVideoView(URL, cue, Modifier, muted = true, soundOnDevice = false) }
        val playing = output.nodeCount

        completed.captured.onCompletion(mockk(relaxed = true))
        output.frame()
        assertTrue(output.nodeCount > playing, "nothing covers the last picture")

        cue = cue.copy(seq = 2)
        output.frame()
        output.frame()
        assertEquals(playing, output.nodeCount)
    }

    @Test
    fun `a screen joining after the clip ended starts black`() = runTest {
        var cue by mutableStateOf<VideoCue?>(null)
        val output = ComposedOutput(this)
        output.show { OutputVideoView(URL, cue, Modifier, muted = true, soundOnDevice = false) }
        val playing = output.nodeCount

        cue = VideoCue(
            playing = false,
            positionMs = 30_000L,
            durationMs = 30_000L,
            endAction = VideoEndAction.BLACK,
        )
        output.frame()

        assertTrue(output.nodeCount > playing)
    }

    @Test
    fun `the player follows every change made on the phone`() = runTest {
        var url by mutableStateOf(URL)
        var cue by mutableStateOf<VideoCue?>(null)
        var muted by mutableStateOf(true)
        var onPhone by mutableStateOf(false)
        var modifier by mutableStateOf<Modifier>(Modifier)
        val output = ComposedOutput(this)
        output.show { OutputVideoView(url, cue, modifier, muted, onPhone) }
        val idle = output.nodeCount

        cue = VideoCue(playing = false, durationMs = 60_000L)
        output.frame()
        muted = false
        output.frame()
        onPhone = true
        output.frame()
        modifier = Modifier.fillMaxSize()
        output.frame()
        assertEquals(listOf(URL), opened, "the clip was reopened by something other than its address")
        assertEquals(idle, output.nodeCount)

        url = "http://192.168.1.20:8766/video/v2.mp4"
        output.frame()
        assertEquals(listOf(URL, url), opened)
    }

    @Test
    fun `a player that is already gone does not stop the screen closing`() = runTest {
        val output = ComposedOutput(this)
        output.show { OutputVideoView(URL, null, Modifier, muted = true, soundOnDevice = false) }
        every { anyConstructed<FrameLayout>().getChildAt(0) } returns null

        output.leave()

        verify(exactly = 0) { video.stopPlayback() }
    }

    private companion object {
        const val URL = "http://192.168.1.20:8766/video/v1.mp4"
    }
}
