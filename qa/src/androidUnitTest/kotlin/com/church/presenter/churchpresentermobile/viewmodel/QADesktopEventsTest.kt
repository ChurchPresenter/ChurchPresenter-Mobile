package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.QAService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The desktop announces a new question over the socket. Here rather than in commonTest because only
 * MockK can hand the view model an event without a desktop at the other end.
 */
class QADesktopEventsTest {

    @Test
    fun aQuestionAnnouncedByTheDesktopAppearsOnTheBoard() = runVmTestUnconfined {
        val announced = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val events = mockk<ServerEventService> { every { questionsUpdated } returns announced }
        var questions = "[]"
        val vm = QAViewModel(AppSettings(InMemorySettingsStorage()), events) {
            QAService(
                it,
                mockClient { path ->
                    respond(if (path.endsWith("/status")) """{"sessionActive":true}""" else questions)
                },
            )
        }
        try {
            vm.uiState.first { it is QAUiState.Admin }

            questions = """[{"id":"q9","text":"Just in","timestamp":1,"status":"PENDING"}]"""
            announced.emit(Unit)
            val board = vm.uiState.first { it is QAUiState.Admin && it.questions.isNotEmpty() } as QAUiState.Admin

            assertEquals(listOf("q9"), board.questions.map { it.id })
        } finally {
            tearDown(vm)
        }
    }
}
