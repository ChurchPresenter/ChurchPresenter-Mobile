package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelStore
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
import kotlinx.coroutines.isActive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** An address no request can be built from fails before anything is sent, and the host is still told. */
class QAMistypedAddressTest {

    private val mistyped = "not a host:port"

    private fun settings(address: String) = AppSettings(InMemorySettingsStorage()).apply { host = address }

    private fun viewModel(settings: AppSettings) = QAViewModel(settings, ServerEventService(settings)) {
        QAService(it, mockClient { respond("[]", HttpStatusCode.OK) })
    }

    @Test
    fun theBoardReportsTheProblem() = runVmTestUnconfined {
        val vm = viewModel(settings(mistyped))
        try {
            assertIs<QAUiState.Error>(vm.uiState.first { it !is QAUiState.Loading })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun everyActionReportsTheProblem() = runVmTestUnconfined {
        val vm = viewModel(settings(mistyped))
        try {
            listOf<Pair<String, QAViewModel.() -> Unit>>(
                "approve" to { approveQuestion("q1") },
                "deny" to { denyQuestion("q1") },
                "edit" to { editQuestion("q1", "reworded") },
                "done" to { markDone("q1") },
                "display" to { displayQuestion("q1") },
                "delete" to { deleteQuestion("q1") },
                "add" to { addQuestion("Why?", "Ruth") },
                "clear" to { clearDisplay() },
                "approve and display" to { approveAndDisplay("q1") },
            ).forEach { (name, act) ->
                vm.clearActionError()
                vm.act()
                assertNotNull(vm.actionError.first { it != null }, name)
            }
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun aSilentRefreshKeepsTheBoardThatIsShowing() = runVmTestUnconfined {
        val settings = settings("192.168.1.10")
        val vm = QAViewModel(settings, ServerEventService(settings)) {
            QAService(
                it,
                mockClient { path ->
                    respond(if (path.endsWith("/status")) """{"sessionActive":true}""" else "[]", HttpStatusCode.OK)
                },
            )
        }
        try {
            val board = assertIs<QAUiState.Admin>(vm.uiState.first { it !is QAUiState.Loading })

            settings.host = mistyped
            vm.loadQuestions(silent = true)

            assertEquals<QAUiState>(board, vm.uiState.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun closingTheTabClosesItsConnection() = runVmTestUnconfined {
        val client = mockClient { respond("[]", HttpStatusCode.OK) }
        val settings = settings("192.168.1.10")
        val store = ViewModelStore()
        store.put("qa", QAViewModel(settings, ServerEventService(settings)) { QAService(it, client) })

        store.clear()

        assertFalse(client.isActive)
    }
}
