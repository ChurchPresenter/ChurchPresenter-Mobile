package com.church.presenter.churchpresentermobile.ui

import android.content.Context
import android.os.Looper
import android.view.ViewConfiguration
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.slot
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
    private val analysis = mockk<ImageAnalysis>(relaxed = true)
    private val analyzer = slot<ImageAnalysis.Analyzer>()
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
        mockkConstructor(PreviewView::class, Preview.Builder::class, ImageAnalysis.Builder::class)
        every { anyConstructed<PreviewView>().surfaceProvider } returns mockk()
        every { anyConstructed<Preview.Builder>().build() } returns mockk(relaxed = true)
        every { anyConstructed<ImageAnalysis.Builder>().build() } returns analysis
        every { analysis.setAnalyzer(any(), capture(analyzer)) } returns Unit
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

    @Test
    fun `a code in front of the camera is handed over and the camera is let go`() = runTest {
        every { cameras.hasCamera(any()) } returns true
        val screen = ComposedScreen(this)
        screen.show { CameraPreview(onFound = { found += it }, onNoCamera = { noCamera++ }) }
        verify(exactly = 1) {
            cameras.bindToLifecycle(any(), CameraSelector.DEFAULT_BACK_CAMERA, any<Preview>(), analysis)
        }

        analyzer.captured.analyze(frameShowing("a link"))
        assertEquals(listOf("a link"), found)
        assertEquals(0, noCamera)

        screen.leave()
        verify(exactly = 1) { cameras.unbind(any<Preview>(), analysis) }
        verify(exactly = 1) { analysis.clearAnalyzer() }
    }

    @Test
    fun `a device with no camera says so`() = runTest {
        every { cameras.hasCamera(any()) } returns false
        val screen = ComposedScreen(this)

        screen.show { CameraPreview(onFound = { found += it }, onNoCamera = { noCamera++ }) }

        assertEquals(1, noCamera)
        screen.leave()
    }
}
