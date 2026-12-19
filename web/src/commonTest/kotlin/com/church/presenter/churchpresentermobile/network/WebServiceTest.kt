package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.WebsiteItemPayload
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests what [WebService] sends down the socket. */
class WebServiceTest {

    @Test
    fun webProjectScheduleAndClear() = runTest {
        val ws = FakeWsSender()
        val svc = WebService(ws)
        val page = WebsiteItemPayload(url = "https://example.com", websiteTitle = "Example")

        svc.projectPage(page).getOrThrow()
        assertEquals(WsMessageType.PROJECT, ws.lastType)
        assertTrue(ws.lastPayload.contains("example.com"))

        svc.addToSchedule(page).getOrThrow()
        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)

        svc.clearScreen().getOrThrow()
        assertEquals(WsMessageType.CLEAR, ws.lastType)
        assertTrue(ws.calls.last().third) // fireAndForget
    }

    @Test
    fun webActionPropagatesFailure() = runTest {
        val ws = FakeWsSender().apply { failWith(RuntimeException("ws down")) }
        assertTrue(WebService(ws).clearScreen().isFailure)
    }
}
