package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.QAService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** What the host reads when a failure brings no words of its own, and when there is no desktop to ask. */
class QAFailureWordsTest {

    private class Silent : Exception()

    private val settings = AppSettings(InMemorySettingsStorage())

    /** A desktop that answers everything except the paths ending in [failing], which fail without a reason. */
    private fun viewModel(vararg failing: String) = QAViewModel(settings, ServerEventService(settings)) {
        QAService(
            it,
            mockClient { path ->
                if (failing.any(path::endsWith)) throw Silent()
                respond(if (path.endsWith("/status")) """{"sessionActive":true}""" else "[]", HttpStatusCode.OK)
            },
        )
    }

    private suspend fun QAViewModel.loaded() = uiState.first { it !is QAUiState.Loading }

    private suspend fun QAViewModel.reported() = actionError.first { it != null }

    @Test
    fun aLoadThatFailsWithoutAReasonStillSaysSo() = runVmTestUnconfined {
        val vm = viewModel("/questions")
        try {
            assertEquals("Failed to load questions", assertIs<QAUiState.Error>(vm.loaded()).message)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun anActionThatFailsWithoutAReasonStillSaysSo() = runVmTestUnconfined {
        val vm = viewModel("/deny")
        try {
            vm.loaded()
            vm.denyQuestion("q1")
            assertEquals("Action failed", vm.reported())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun goingLiveSaysWhichOfItsTwoStepsFailed() = runVmTestUnconfined {
        listOf("/approve" to "Failed to approve", "/display" to "Failed to go live").forEach { (step, words) ->
            val vm = viewModel(step)
            try {
                vm.loaded()
                vm.approveAndDisplay("q1")
                assertEquals(words, vm.reported())
            } finally {
                tearDown(vm)
            }
        }
    }

    @Test
    fun withNoDesktopNothingIsAsked() = runVmTestUnconfined {
        AppModeHolder.set(settings, AppMode.CALENDAR)
        val vm = viewModel()
        try {
            assertIs<QAUiState.Loading>(vm.uiState.value)
        } finally {
            tearDown(vm)
            AppModeHolder.resetForTest()
        }
    }

    @Test
    fun theTabsOwnConnectionReportsAnAddressItCannotUse() = runVmTestUnconfined {
        settings.host = "not a host:port"
        val vm = QAViewModel(settings, ServerEventService(settings))
        try {
            assertIs<QAUiState.Error>(vm.loaded())
        } finally {
            tearDown(vm)
        }
    }
}
