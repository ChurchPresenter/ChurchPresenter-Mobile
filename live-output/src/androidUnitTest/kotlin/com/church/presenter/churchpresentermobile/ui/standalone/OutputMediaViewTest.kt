package com.church.presenter.churchpresentermobile.ui.standalone

import android.media.MediaPlayer
import android.net.Uri
import android.view.SurfaceHolder
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.VideoView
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

    private companion object {
        const val URL = "http://192.168.1.20:8766/video/v1.mp4"
    }
}
