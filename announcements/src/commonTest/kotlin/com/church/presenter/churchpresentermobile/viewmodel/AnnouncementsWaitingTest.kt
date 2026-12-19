package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** While the desktop has not answered yet, the operator is not told that it has. */
class AnnouncementsWaitingTest {

    private val approval = CompletableDeferred<Result<Unit>>()
    private val slowDesktop = object : WsSender {
        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean) = approval.await()
    }

    private fun saysOnlyOnceApproved(words: String, action: AnnouncementsViewModel.() -> Unit) = runVmTestUnconfined {
        val vm = AnnouncementsViewModel(AppSettings(InMemorySettingsStorage()), slowDesktop)
        try {
            vm.action()
            assertNull(vm.message.value)

            approval.complete(Result.success(Unit))

            assertEquals(words, vm.message.first { it != null })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun goingLiveIsNotConfirmedEarly() = saysOnlyOnceApproved("Sent to screen") { showOnScreen() }

    @Test
    fun addingIsNotConfirmedEarly() = saysOnlyOnceApproved("Added to schedule") { addToSchedule() }

    @Test
    fun clearingIsNotConfirmedEarly() = saysOnlyOnceApproved("Cleared") { clearScreen() }
}
