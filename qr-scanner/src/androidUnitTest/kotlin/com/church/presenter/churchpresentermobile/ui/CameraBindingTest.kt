package com.church.presenter.churchpresentermobile.ui

import androidx.camera.core.CameraSelector
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner
import com.google.common.util.concurrent.ListenableFuture
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals

/** Which camera is opened, and that it is never left running behind a closed overlay. */
class CameraBindingTest {

    private val preview = mockk<UseCase>()
    private val analysis = mockk<UseCase>()
    private val owner = mockk<LifecycleOwner>()
    private val cameras = mockk<ProcessCameraProvider>(relaxed = true)
    private var whenReady = Runnable {}
    private var ready = false
    private var noCamera = 0

    private val provider = mockk<ListenableFuture<ProcessCameraProvider>> {
        every { addListener(any(), any()) } answers { whenReady = firstArg() }
        every { isDone } answers { ready }
        every { get() } returns cameras
    }
    private val binding = CameraBinding(provider, preview, analysis)

    private fun phoneWith(vararg selectors: CameraSelector) {
        every { cameras.hasCamera(any()) } answers { firstArg<CameraSelector>() in selectors }
    }

    private fun open() = binding.open(owner, Executor(Runnable::run)) { noCamera++ }

    private fun becomeReady() {
        ready = true
        whenReady.run()
    }

    private fun verifyOpened(times: Int, selector: CameraSelector) =
        verify(exactly = times) { cameras.bindToLifecycle(owner, selector, preview, analysis) }

    @Test
    fun `the back camera is opened once it is ready`() {
        phoneWith(CameraSelector.DEFAULT_BACK_CAMERA, CameraSelector.DEFAULT_FRONT_CAMERA)
        open()
        verifyOpened(0, CameraSelector.DEFAULT_BACK_CAMERA)

        becomeReady()

        verifyOpened(1, CameraSelector.DEFAULT_BACK_CAMERA)
        verifyOpened(0, CameraSelector.DEFAULT_FRONT_CAMERA)
        assertEquals(0, noCamera)
    }

    @Test
    fun `a tablet with only a front camera uses that`() {
        phoneWith(CameraSelector.DEFAULT_FRONT_CAMERA)
        open()
        becomeReady()

        verifyOpened(1, CameraSelector.DEFAULT_FRONT_CAMERA)
    }

    @Test
    fun `with no camera at all the overlay is told to close`() {
        phoneWith()
        open()
        becomeReady()

        assertEquals(1, noCamera)
    }

    @Test
    fun `a camera ready only after the overlay closed is never opened`() {
        phoneWith(CameraSelector.DEFAULT_BACK_CAMERA)
        open()
        binding.close()
        becomeReady()

        verifyOpened(0, CameraSelector.DEFAULT_BACK_CAMERA)
        verify(exactly = 0) { cameras.unbind(any(), any()) }
    }

    @Test
    fun `closing the overlay lets the camera go`() {
        phoneWith(CameraSelector.DEFAULT_BACK_CAMERA)
        open()
        becomeReady()

        binding.close()

        verify(exactly = 1) { cameras.unbind(preview, analysis) }
    }
}
