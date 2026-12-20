package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.VerseSource
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests the Bible's WebSocket *action* methods: correct message type,
 * payload contents, fire-and-forget flag, and failure propagation. Uses a
 * [FakeWsSender] so no socket is involved; the (unused) HTTP client is mocked.
 */
class BibleServiceActionsTest {

    private val settings get() = AppSettings(InMemorySettingsStorage())
    private val unusedClient get() = mockClient { respond("", HttpStatusCode.OK) }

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

    @Test
    fun aVerseFromThisDevicesBibleIsSentWithItsWordsAndTheTranslationsName() = runTest {
        val ws = FakeWsSender()
        val svc = BibleService(settings, ws, unusedClient)
        val source = VerseSource(name = "King James Version", abbreviation = "KJV")

        svc.selectBibleVerse("John", 3, 16, "For God so loved", source = source, bookId = 43).getOrThrow()
        assertTrue(ws.lastPayload.contains("King James Version") && ws.lastPayload.contains("KJV"))
        assertTrue(ws.lastPayload.contains("43"))

        svc.addBibleToSchedule("John", 3, listOf(BibleVerse(verse = 16)), source, bookId = 43).getOrThrow()
        assertTrue(ws.lastPayload.contains("King James Version") && ws.lastPayload.contains("KJV"))

        svc.selectBibleVerse("John", 3, 16, "For God so loved").getOrThrow()
        assertFalse(ws.lastPayload.contains("KJV"), "the desktop's own words carry no name")
    }

    @Test
    fun everyActionWaitsForASlowDesktopAndSaysWhatItAnswered() = runTest {
        listOf(Result.success(Unit), Result.failure(IllegalStateException("no"))).forEach { answer ->
            val sent = mutableListOf<String>()
            val slow = object : WsSender {
                override suspend fun sendAction(
                    type: String,
                    payloadJson: String,
                    fireAndForget: Boolean,
                ): Result<Unit> {
                    delay(SLOW_MS)
                    sent += type
                    return answer
                }
            }
            val svc = BibleService(settings, slow, unusedClient)

            val results = listOf(
                svc.selectBibleVerse("John", 3, 16, "For God so loved"),
                svc.projectBibleVerse("John", 3, 16, "For God so loved"),
                svc.addBibleToSchedule("John", 3, listOf(BibleVerse(verse = 16))),
                svc.setBibleHold(false),
                svc.clearDisplay(),
            )

            assertEquals(List(results.size) { answer.isSuccess }, results.map { it.isSuccess })
            assertEquals(
                listOf(
                    WsMessageType.SELECT_BIBLE_VERSE,
                    WsMessageType.PROJECT,
                    WsMessageType.ADD_TO_SCHEDULE,
                    WsMessageType.BIBLE_HOLD,
                    WsMessageType.CLEAR,
                ),
                sent,
            )
        }
    }

    @Test
    fun aChapterIsAskedForByNumberWithTheKeyTheDesktopExpects() = runTest {
        var asked: HttpRequestData? = null
        val client = HttpClient(
            MockEngine { request ->
                asked = request
                respond("""{"verses":[]}""", HttpStatusCode.OK)
            },
        )
        val secured = settings.apply { apiKey = "secret" }

        BibleService(secured, FakeWsSender(), client).getChapter(bookNumber = 43, chapter = 3)

        assertEquals("43", asked?.url?.parameters?.get("book"))
        assertEquals("3", asked?.url?.parameters?.get("chapter"))
        assertEquals("secret", asked?.headers?.get(ApiConstants.API_KEY_HEADER))
    }

    @Test
    fun aClosedServiceAsksTheDesktopNothingMore() = runTest {
        var asked = 0
        val client = mockClient {
            asked++
            respond("{}", HttpStatusCode.OK)
        }
        val svc = BibleService(settings, FakeWsSender(), client)

        svc.closeClient()
        runCatching { svc.getBooks() }

        assertEquals(0, asked)
    }

    private companion object {
        const val SLOW_MS = 1_000L
    }
}
