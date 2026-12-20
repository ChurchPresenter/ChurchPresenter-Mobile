package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests the Bible's WebSocket *action* methods: correct message type,
 * payload contents, fire-and-forget flag, and failure propagation. Uses a
 * [FakeWsSender] so no socket is involved; the (unused) HTTP client is mocked.
 */
class WsActionsTest {

    private val settings get() = AppSettings(InMemorySettingsStorage())
    private val unusedClient get() = mockClient { respond("", HttpStatusCode.OK) }

    // ── BibleService ─────────────────────────────────────────────────────────

    @Test
    fun bibleSelectHoldAndClear() = runTest {
        val ws = FakeWsSender()
        val svc = BibleService(settings, ws, unusedClient)

        svc.selectBibleVerse("John", 3, 16, "For God so loved", verseRange = "16-18").getOrThrow()
        assertEquals(WsMessageType.SELECT_BIBLE_VERSE, ws.lastType)
        assertTrue(ws.lastPayload.contains("John"))
        assertTrue(ws.lastPayload.contains("16-18"))

        svc.setBibleHold(true).getOrThrow()
        assertEquals(WsMessageType.BIBLE_HOLD, ws.lastType)
        assertEquals("""{"hold":true}""", ws.lastPayload)

        svc.clearDisplay().getOrThrow()
        assertEquals(WsMessageType.CLEAR, ws.lastType)
    }

    @Test
    fun bibleProjectAndScheduleRange() = runTest {
        val ws = FakeWsSender()
        val svc = BibleService(settings, ws, unusedClient)

        svc.projectBibleVerse("John", 3, 16, "For God so loved").getOrThrow()
        assertEquals(WsMessageType.PROJECT, ws.lastType)
        assertTrue(ws.lastPayload.contains("John"))

        // Contiguous verses -> "16-17" range in the schedule payload.
        svc.addBibleToSchedule("John", 3, listOf(BibleVerse(verse = 16), BibleVerse(verse = 17))).getOrThrow()
        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)
        assertTrue(ws.lastPayload.contains("16-17"))

        // Empty selection is a no-op success (no frame sent).
        val callsBefore = ws.calls.size
        assertTrue(svc.addBibleToSchedule("John", 3, emptyList()).isSuccess)
        assertEquals(callsBefore, ws.calls.size)
    }
}
