package com.church.presenter.churchpresentermobile.ui

import android.content.Context
import android.os.Looper
import android.view.ViewConfiguration
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import java.util.concurrent.Executor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The live camera from opening to closing: what it reads is handed over, and it is let go. */
class CameraPreviewTest {

    private val cameras = mockk<ProcessCameraProvider>(relaxed = true)
    private val frames = mockk<UseCase>()
    private var analyzer: QrAnalyzer? = null
    private var stopped = 0
    private val found = mutableListOf<String>()
    private var noCamera = 0

    @BeforeTest
    fun setUp() {
        val main = mockk<Looper>(relaxed = true)
        every { main.thread } returns Thread.currentThread()
        mockkStatic(Looper::class, ViewConfiguration::class, ContextCompat::class)
        every { ViewConfiguration.get(any()) } returns mockk(relaxed = true)
        every { ContextCompat.getMainExecutor(any()) } returns Executor { it.run() }
        every { ContextCompat.getColor(any(), any()) } returns 0
        mockkConstructor(PreviewView::class, Preview.Builder::class)
        every { anyConstructed<PreviewView>().surfaceProvider } returns mockk()
        every { anyConstructed<Preview.Builder>().build() } returns mockk(relaxed = true)
        val ready = mockk<ListenableFuture<ProcessCameraProvider>> {
            every { addListener(any(), any()) } answers { secondArg<Executor>().execute(firstArg()) }
            every { isDone } returns true
            every { get() } returns cameras
        }
        mockkObject(ProcessCameraProvider.Companion)
        every { ProcessCameraProvider.getInstance(any<Context>()) } returns ready
        // Last: recording the views above asks for the main looper too, and would replace this answer.
        every { Looper.getMainLooper() } returns main
    }

    @AfterTest
    fun tearDown() = unmockkAll()

    private fun read(onFound: (String) -> Unit): FrameReader {
        analyzer = QrAnalyzer(onFound)
        return FrameReader(frames) { stopped++ }
    }

    @Test
    fun `a code in front of the camera is handed over and the camera is let go`() = runTest {
        every { cameras.hasCamera(any()) } returns true
        val screen = ComposedScreen(this)
        screen.show { CameraPreview(onFound = { found += it }, onNoCamera = { noCamera++ }, read = ::read) }
        verify(exactly = 1) {
            cameras.bindToLifecycle(any(), CameraSelector.DEFAULT_BACK_CAMERA, any<Preview>(), frames)
        }

        analyzer?.analyze(frameShowing("a link"))
        assertEquals(listOf("a link"), found)
        assertEquals(0, noCamera)

        screen.leave()
        verify(exactly = 1) { cameras.unbind(any<Preview>(), frames) }
        assertEquals(1, stopped)
    }

    @Test
    fun `a code read after the screen changed goes to the screen as it is now`() = runTest {
        every { cameras.hasCamera(any()) } returns true
        var screenName by mutableStateOf("first")
        val screen = ComposedScreen(this)
        screen.show {
            val name = screenName
            CameraPreview(onFound = { found += "$name: $it" }, onNoCamera = { noCamera++ }, read = ::read)
        }

        screenName = "second"
        screen.frame()
        analyzer?.analyze(frameShowing("a link"))

        assertEquals(listOf("second: a link"), found)
        verify(exactly = 1) { cameras.bindToLifecycle(any(), any<CameraSelector>(), any<Preview>(), frames) }
        screen.leave()
    }

    @Test
    fun `a device with no camera says so`() = runTest {
        every { cameras.hasCamera(any()) } returns false
        val screen = ComposedScreen(this)

        screen.show { CameraPreview(onFound = { found += it }, onNoCamera = { noCamera++ }, read = ::read) }

        assertEquals(1, noCamera)
        screen.leave()
    }
}
