package com.church.presenter.churchpresentermobile.viewmodel

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import com.church.presenter.churchpresentermobile.present.CanvasProjection
import com.church.presenter.churchpresentermobile.present.CanvasShowResult
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Frames the board hands over that cannot go anywhere: no screen to project to, a
 * frame that will not encode, and Go Live pressed again while the first take-over is
 * still waiting. On the JVM for the reason [CanvasViewModelApprovalTest] gives.
 */
class CanvasViewModelFramesTest {

    /** Records what reached the screen; a take-over waits on [answer]. */
    private class Desk(override val asksFirst: Boolean = false) : CanvasProjection {
        val live = MutableStateFlow(false)
        override val showing = live
        val sent = mutableListOf<Boolean>()
        var answer = CompletableDeferred(CanvasShowResult.SHOWN)

        override suspend fun show(png: ByteArray, paper: String, title: String, takeOver: Boolean): CanvasShowResult {
            sent += takeOver
            return if (takeOver) answer.await() else CanvasShowResult.SHOWN
        }

        override suspend fun stop() = Unit
    }

    /** A frame Skia cannot read, as a capture that came back broken would be. */
    private object Unreadable : ImageBitmap {
        override val width = 4
        override val height = 3
        override val colorSpace: ColorSpace = ColorSpaces.Srgb
        override val hasAlpha = true
        override val config = ImageBitmapConfig.Argb8888

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) = error("no pixels")

        override fun prepareToDraw() = Unit
    }

    private val frame = ImageBitmap(4, 3)

    private fun vm(desk: CanvasProjection?) = CanvasViewModel(
        projector = desk,
        frameWork = EmptyCoroutineContext,
        saveWork = EmptyCoroutineContext,
    )

    @Test
    fun `a frame with nowhere to project to goes nowhere`() = runVmTest {
        val vm = vm(null)
        try {
            vm.dispatch(CanvasIntent.SetLive(true))
            vm.showFrame(frame, "#FFFFFF")
            advanceUntilIdle()

            assertFalse(vm.state.value.live)
            assertFalse(vm.state.value.awaitingApproval)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a take over frame that will not encode leaves the next frame to take over`() = runVmTest {
        val desk = Desk()
        val vm = vm(desk)
        try {
            runCurrent()
            vm.dispatch(CanvasIntent.SetLive(true))
            vm.showFrame(Unreadable, "#FFFFFF")
            advanceUntilIdle()
            assertTrue(desk.sent.isEmpty(), "nothing could be sent")
            assertTrue(vm.state.value.live, "still going live")

            vm.showFrame(frame, "#FFFFFF")
            advanceUntilIdle()

            assertEquals(listOf(true), desk.sent, "the next good frame is the take-over")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a refresh that will not encode is skipped`() = runVmTest {
        val desk = Desk()
        val vm = vm(desk)
        try {
            runCurrent()
            vm.dispatch(CanvasIntent.SetLive(true))
            vm.showFrame(frame, "#FFFFFF")
            advanceUntilIdle()

            vm.showFrame(Unreadable, "#FFFFFF")
            advanceUntilIdle()

            assertEquals(listOf(true), desk.sent, "only the take-over went")
            assertTrue(vm.state.value.live)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `pressing go live again while the operator decides sends no second take over`() = runVmTest {
        val desk = Desk(asksFirst = true)
        desk.answer = CompletableDeferred()
        val vm = vm(desk)
        try {
            runCurrent()
            vm.dispatch(CanvasIntent.SetLive(true))
            vm.showFrame(frame, "#FFFFFF")
            runCurrent()
            assertTrue(vm.state.value.awaitingApproval)

            vm.dispatch(CanvasIntent.SetLive(true))
            vm.showFrame(frame, "#FFFFFF")
            runCurrent()

            assertEquals(1, desk.sent.count { it }, "the take-over waiting on the operator is not repeated")
            desk.answer.complete(CanvasShowResult.SHOWN)
            advanceUntilIdle()
            assertTrue(vm.state.value.live)
            assertFalse(vm.state.value.awaitingApproval)
        } finally {
            tearDown(vm)
        }
    }
}
