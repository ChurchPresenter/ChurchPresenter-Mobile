package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AnnouncementItemPayload
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tests what [AnnouncementService] sends down the socket. */
class AnnouncementServiceTest {

    @Test
    fun announcementShowScheduleAndClear() = runTest {
        val ws = FakeWsSender()
        val svc = AnnouncementService(ws)
        val item = AnnouncementItemPayload(id = "", announcementText = "Coffee after service")

        svc.showOnScreen(item).getOrThrow()
        assertEquals(WsMessageType.PROJECT, ws.lastType)
        assertTrue(ws.lastPayload.contains("Coffee after service"))

        svc.addToSchedule(item).getOrThrow()
        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)

        svc.clearScreen().getOrThrow()
        assertEquals(WsMessageType.CLEAR, ws.lastType)
    }
}
