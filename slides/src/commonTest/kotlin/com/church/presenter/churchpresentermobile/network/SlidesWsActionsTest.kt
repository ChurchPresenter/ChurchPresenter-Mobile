package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Presentation
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the two tabs' services send over the WebSocket: the message type and what it names. */
class SlidesWsActionsTest {

    private val settings get() = AppSettings(InMemorySettingsStorage())
    private val unusedClient get() = mockClient { respond("", HttpStatusCode.OK) }

    // ── PicturesService ──────────────────────────────────────────────────────

    @Test
    fun pictureSelectScheduleAndClear() = runTest {
        val ws = FakeWsSender()
        val svc = PicturesService(settings, ws, unusedClient)

        svc.selectPicture("f1", fileName = "a.jpg", indexFallback = 3).getOrThrow()
        assertEquals(WsMessageType.SELECT_PICTURE, ws.lastType)
        assertTrue(ws.lastPayload.contains("f1"))

        svc.addToSchedule("f1", imageIndex = 2, displayText = "Sunset").getOrThrow()
        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)
        assertTrue(ws.lastPayload.contains("Sunset"))

        svc.clearDisplay().getOrThrow()
        assertEquals(WsMessageType.CLEAR, ws.lastType)
    }

    // ── PresentationService (WS actions) ─────────────────────────────────────

    @Test
    fun presentationSelectScheduleAndClear() = runTest {
        val ws = FakeWsSender()
        val svc = PresentationService(settings, ws, unusedClient)

        svc.selectPresentation("p1", 3).getOrThrow()
        assertEquals(WsMessageType.SELECT_SLIDE, ws.lastType)
        assertTrue(ws.lastPayload.contains("\"index\":3"))

        svc.addToSchedule(Presentation(id = "p1", fileName = "Sermon.pptx")).getOrThrow()
        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)
        assertTrue(ws.lastPayload.contains("Sermon.pptx"))

        svc.clearDisplay().getOrThrow()
        assertEquals(WsMessageType.CLEAR, ws.lastType)
    }
}
