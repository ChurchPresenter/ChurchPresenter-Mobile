package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val ANSWERS_AFTER_MS = 1_000L

/** A desktop that takes a moment to answer: nothing is claimed until it has. */
class SlowDesktopTest {

    private class Slow : WsSender {
        val taken = mutableListOf<String>()
        var refusal: Throwable? = null

        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
            delay(ANSWERS_AFTER_MS)
            taken += payloadJson
            return refusal?.let { Result.failure(it) } ?: Result.success(Unit)
        }
    }

    private val sender = Slow()

    private fun vm(): MediaViewModel {
        val settings = AppSettings(InMemorySettingsStorage())
        return MediaViewModel(settings, ServerEventService(settings), sender)
    }

    @Test
    fun liveIsNotSaidBeforeTheDesktopAgrees() = runVmTest {
        val vm = vm()
        try {
            vm.setUrl("https://example.org/clip.mp4")
            vm.goLive()
            advanceTimeBy(ANSWERS_AFTER_MS / 2)
            assertNull(vm.liveUrl.value)

            advanceUntilIdle()
            assertEquals("https://example.org/clip.mp4", vm.liveUrl.value)

            vm.clearScreen()
            advanceTimeBy(ANSWERS_AFTER_MS / 2)
            assertEquals("https://example.org/clip.mp4", vm.liveUrl.value)

            advanceUntilIdle()
            assertNull(vm.liveUrl.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun everyControlReachesTheDesktopInTheEnd() = runVmTest {
        val vm = vm()
        try {
            vm.playPause()
            vm.stopPlayback()
            vm.seekForward()
            vm.seekBackward()
            vm.seekTo(5_000L)
            vm.setVolume(0.5f)
            vm.muteToggle()
            assertEquals(0, sender.taken.size)

            advanceUntilIdle()
            assertEquals(7, sender.taken.size)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun aLateRefusalIsStillReported() = runVmTest {
        val vm = vm()
        sender.refusal = IllegalStateException("Not allowed")
        try {
            vm.setUrl("https://example.org/clip.mp4")
            vm.goLive()
            advanceUntilIdle()

            assertEquals("Not allowed", vm.message.value)
            assertNull(vm.liveUrl.value)
        } finally {
            tearDown(vm)
        }
    }
}
