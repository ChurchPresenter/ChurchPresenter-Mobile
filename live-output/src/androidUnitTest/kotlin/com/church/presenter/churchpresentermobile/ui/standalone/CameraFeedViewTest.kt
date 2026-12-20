package com.church.presenter.churchpresentermobile.ui.standalone

import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import android.view.ViewConfiguration
import androidx.activity.ComponentActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.util.concurrent.Executor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/** The camera behind the words: which one is used, and that it is given back. */
class CameraFeedViewTest {

    private val activity = mockk<ComponentActivity>(relaxed = true)
    private val provider = mockk<ProcessCameraProvider>(relaxed = true)
    private var allowed = PackageManager.PERMISSION_GRANTED

    @BeforeTest
    fun setUp() {
        val main = mockk<Looper>(relaxed = true)
        every { main.thread } returns Thread.currentThread()
        mockkStatic(Looper::class, ViewConfiguration::class)
        every { ViewConfiguration.get(any()) } returns mockk(relaxed = true)
        mockkStatic(ContextCompat::class)
        every { ContextCompat.checkSelfPermission(any(), any()) } answers { allowed }
        every { ContextCompat.getMainExecutor(any()) } returns Executor { it.run() }
        every { ContextCompat.getColor(any(), any()) } returns 0
        mockkConstructor(PreviewView::class, Preview.Builder::class)
        every { anyConstructed<PreviewView>().implementationMode = any() } returns Unit
        every { anyConstructed<PreviewView>().scaleType = any() } returns Unit
        every { anyConstructed<PreviewView>().surfaceProvider } returns mockk()
        every { anyConstructed<Preview.Builder>().build() } returns mockk(relaxed = true)
        val ready = mockk<ListenableFuture<ProcessCameraProvider>> {
            every { addListener(any(), any()) } answers { secondArg<Executor>().execute(firstArg()) }
            every { get() } returns provider
        }
        mockkObject(ProcessCameraProvider.Companion)
        every { ProcessCameraProvider.getInstance(any<Context>()) } returns ready
        every { provider.isBound(any<Preview>()) } returns false
        // Last: recording the views above asks for the main looper too, and would replace this answer.
        every { Looper.getMainLooper() } returns main
        ActivityHolder.attach(activity)
    }

    @AfterTest
    fun tearDown() {
        ActivityHolder.detach(activity)
        unmockkAll()
    }

    private fun TestScope.shown() = ComposedOutput(this).apply { show { CameraFeedView(Modifier) } }

    private fun cameras(vararg present: CameraSelector) =
        every { provider.hasCamera(any()) } answers { firstArg<CameraSelector>() in present }

    @Test
    fun `the back camera is used and given back with the screen`() = runTest {
        cameras(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA)
        val output = shown()
        verify(exactly = 1) { provider.bindToLifecycle(activity, CameraSelector.DEFAULT_BACK_CAMERA, any<Preview>()) }

        output.leave()

        verify(exactly = 1) { provider.unbind(any<Preview>()) }
    }

    @Test
    fun `a device with only a front camera uses that`() = runTest {
        cameras(CameraSelector.DEFAULT_FRONT_CAMERA)

        shown().leave()

        verify(exactly = 1) { provider.bindToLifecycle(activity, CameraSelector.DEFAULT_FRONT_CAMERA, any<Preview>()) }
    }

    @Test
    fun `with no camera or one already running nothing is started`() = runTest {
        cameras()
        shown().leave()
        cameras(CameraSelector.DEFAULT_BACK_CAMERA)
        every { provider.isBound(any<Preview>()) } returns true
        shown().leave()

        verify(exactly = 0) { provider.bindToLifecycle(any(), any(), any<Preview>()) }
    }

    @Test
    fun `a camera that fails or an app that has gone leaves the screen up`() = runTest {
        every { provider.hasCamera(any()) } throws IllegalStateException("camera in use")
        shown().leave()
        ActivityHolder.detach(activity)
        shown().leave()

        verify(exactly = 0) { provider.bindToLifecycle(any(), any(), any<Preview>()) }
    }

    @Test
    fun `without permission the camera is not touched`() = runTest {
        allowed = PackageManager.PERMISSION_DENIED

        shown().leave()

        verify(exactly = 0) { ProcessCameraProvider.getInstance(any<Context>()) }
        assertTrue(cameraFeedSupported, "it is still offered, and asked for when chosen")
    }
}
