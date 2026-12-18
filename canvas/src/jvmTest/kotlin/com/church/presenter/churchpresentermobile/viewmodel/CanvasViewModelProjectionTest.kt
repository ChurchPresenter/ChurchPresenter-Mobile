package com.church.presenter.churchpresentermobile.viewmodel

import androidx.compose.ui.graphics.ImageBitmap
import com.church.presenter.churchpresentermobile.model.CanvasDocument
import com.church.presenter.churchpresentermobile.present.CanvasShowResult
import com.church.presenter.churchpresentermobile.present.FakeCanvasProjection
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Projecting the canvas from the frames the board captures.
 *
 * On the JVM rather than in commonTest: a frame is an [ImageBitmap] encoded to PNG
 * by Skia, which the desktop JVM has and neither the js Karma runtime nor the
 * Android unit-test JVM (with its stubbed android.jar) can provide. What the app's
 * projectors do with the frame is tested against the engine in :composeApp.
 */
class CanvasViewModelProjectionTest {

    private class Fixture {
        val projector = FakeCanvasProjection()
        val vm = CanvasViewModel(
            document = CanvasDocument(title = "Sermon"),
            projector = projector,
            frameWork = EmptyCoroutineContext,
            saveWork = EmptyCoroutineContext,
        )
        val frame = ImageBitmap(8, 6)
    }

    @Test
    fun goLiveTakesTheScreenWithTheNextFrame() = runVmTest {
        val f = Fixture()
        try {
            runCurrent()
            f.vm.showFrame(f.frame, "#FFFFFF")
            advanceUntilIdle()
            assertTrue(f.projector.frames.isEmpty(), "a frame while not live goes nowhere")

            f.vm.dispatch(CanvasIntent.SetLive(true))
            f.vm.showFrame(f.frame, "#FFFFFF")
            advanceUntilIdle()
            val shown = assertNotNull(f.projector.onScreen)
            assertTrue(shown.takeOver, "the first frame after Go Live takes the screen")
            assertEquals("#FFFFFF", shown.paper)
            assertEquals("Sermon", shown.title)
            assertEquals(0x89.toByte(), shown.png[0], "the frame is sent as a PNG")
        } finally {
            tearDown(f.vm)
        }
    }

    @Test
    fun laterFramesRefreshTheScreen() = runVmTest {
        val f = Fixture()
        try {
            runCurrent()
            f.vm.dispatch(CanvasIntent.SetLive(true))
            f.vm.showFrame(f.frame, "#FFFFFF")
            advanceUntilIdle()
            f.vm.showFrame(f.frame, "#FFFFFF")
            advanceUntilIdle()
            assertEquals(listOf(true, false), f.projector.frames.map { it.takeOver }, "the second frame only refreshes")
            assertTrue(f.vm.state.value.live)
        } finally {
            tearDown(f.vm)
        }
    }

    @Test
    fun anotherSlideTakingTheScreenEndsLive() = runVmTest {
        val f = Fixture()
        try {
            runCurrent()
            f.vm.dispatch(CanvasIntent.SetLive(true))
            f.vm.showFrame(f.frame, "#FFFFFF")
            advanceUntilIdle()
            f.projector.takeAway()
            advanceUntilIdle()
            assertFalse(f.vm.state.value.live, "the canvas stepped aside")

            f.vm.showFrame(f.frame, "#FFFFFF")
            advanceUntilIdle()
            assertNull(f.projector.onScreen, "and a later stroke does not take the screen back")
        } finally {
            tearDown(f.vm)
        }
    }

    @Test
    fun goingLiveWithTheServerDownComesStraightBackOff() = runVmTest {
        val f = Fixture()
        try {
            runCurrent()
            f.projector.answer = CanvasShowResult.FAILED
            f.vm.dispatch(CanvasIntent.SetLive(true))
            f.vm.showFrame(f.frame, "#FFFFFF")
            advanceUntilIdle()
            assertFalse(f.vm.state.value.live)
            assertNull(f.projector.onScreen)
        } finally {
            tearDown(f.vm)
        }
    }
}
