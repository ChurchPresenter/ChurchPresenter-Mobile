package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.ApiException
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import io.ktor.utils.io.InternalAPI
import io.ktor.websocket.CloseReason
import io.ktor.websocket.DefaultWebSocketSession
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketExtension
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The socket service with a session open, on virtual time.
 *
 * A [FakeSession] stands in for the desktop's end of the socket, handed to
 * [ServerEventService.runSession] the way the listen loop hands it a real one.
 * That reaches what [ServerEventServiceLiveTest] cannot without waiting out real
 * timeouts: an approval nobody answers for two minutes, a send that hangs, a
 * send that throws, and what is and is not sent again after each.
 */
class ServerEventServiceSessionTest {

    private val svc = ServerEventService(AppSettings(InMemorySettingsStorage()), MutableStateFlow(AppMode.REMOTE))

    /** The desktop's end of one session: what the phone sent, and frames to push at it. */
    private class FakeSession(
        /** Pushed back after every frame the phone sends, as a desktop's answer would be. */
        private val reply: String? = null,
        /** Runs before a frame counts as sent: throw or hang here to break the send. */
        private val onSend: suspend () -> Unit = {},
    ) : DefaultWebSocketSession {
        val job = Job()
        val frames = Channel<Frame>(Channel.UNLIMITED)
        val sent = ArrayList<String>()

        init {
            // The listen loop's session ends when its scope is cancelled; so does this one.
            job.invokeOnCompletion { frames.close() }
        }

        override val coroutineContext: CoroutineContext = job
        override val incoming: ReceiveChannel<Frame> = frames
        override val outgoing: SendChannel<Frame> = Channel(Channel.UNLIMITED)
        override val extensions: List<WebSocketExtension<*>> = emptyList()
        override var masking = false
        override var maxFrameSize = Long.MAX_VALUE
        override var pingIntervalMillis = 0L
        override var timeoutMillis = 0L
        override val closeReason: Deferred<CloseReason?> = CompletableDeferred()

        override suspend fun send(frame: Frame) {
            onSend()
            sent += (frame as Frame.Text).readText()
            reply?.let { frames.trySend(Frame.Text(it)) }
        }

        override suspend fun flush() = Unit

        @Deprecated("Use cancel() instead.")
        override fun terminate() = Unit

        @InternalAPI
        override fun start(negotiatedExtensions: List<WebSocketExtension<*>>) = Unit
    }

    /** Opens [session] on the service and lets it settle. */
    private fun TestScope.open(session: FakeSession): FakeSession {
        backgroundScope.launch { svc.runSession(session) }
        runCurrent()
        return session
    }

    /**
     * A desktop that is always there: each time the service drops its session,
     * a new one from [next] opens, as the listen loop would reconnect.
     */
    private fun TestScope.alwaysThere(next: () -> FakeSession): List<FakeSession> {
        val opened = ArrayList<FakeSession>()
        backgroundScope.launch {
            while (true) {
                svc.connected.first { !it }
                val session = next()
                opened += session
                launch { svc.runSession(session) }
                svc.connected.first { it }
            }
        }
        runCurrent()
        return opened
    }

    /** Everything [flow] emits from now on. */
    private fun <T> TestScope.collected(flow: Flow<T>): List<T> {
        val got = ArrayList<T>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect { got += it } }
        return got
    }

    private fun FakeSession.push(text: String) {
        frames.trySend(Frame.Text(text))
    }

    // ── Sending ──────────────────────────────────────────────────────────

    @Test
    fun `an approved action is sent once with its payload as a string`() = runTest {
        val session = open(FakeSession(reply = """{"ok":true}"""))

        val result = svc.sendAction(WsMessageType.PROJECT, """{"id":"1"}""")

        assertTrue(result.isSuccess)
        assertEquals(listOf("""{"type":"project","payload":"{\"id\":\"1\"}"}"""), session.sent)
    }

    @Test
    fun `an approval nobody answers fails after two minutes and is not sent again`() = runTest {
        // The dialog on the desktop was left open. Sending again would put a
        // second copy in front of the operator, so the phone gives up instead.
        val session = open(FakeSession())
        val started = currentTime

        val result = svc.sendAction(WsMessageType.ADD_TO_SCHEDULE, "{}")

        assertEquals(408, assertIs<ApiException>(result.exceptionOrNull()).httpStatus)
        assertEquals(120_000L, currentTime - started)
        assertEquals(1, session.sent.size)
    }

    @Test
    fun `an approval that timed out drops the session so the next action gets a fresh one`() = runTest {
        // A frame that met no answer may never have arrived: the send path is suspect.
        val session = open(FakeSession())

        svc.sendAction(WsMessageType.PROJECT, "{}")

        assertFalse(svc.connected.value)
        assertTrue(session.job.isCancelled)
    }

    @Test
    fun `a reply that says neither yes nor no is not an approval`() = runTest {
        val session = open(FakeSession())

        val pending = async { svc.sendAction(WsMessageType.PROJECT, "{}") }
        runCurrent()
        session.push("{}")

        assertEquals(400, assertIs<ApiException>(pending.await().exceptionOrNull()).httpStatus)
        assertEquals(1, session.sent.size, "a refusal is not sent again")
    }

    @Test
    fun `a hung send is abandoned and the action goes out on the next session`() = runTest {
        // Seen on iOS: the write never returns. The phone must not sit on it.
        var first = true
        val sessions = alwaysThere {
            if (first) {
                first = false
                FakeSession(onSend = { awaitCancellation() })
            } else {
                FakeSession(reply = """{"ok":true}""")
            }
        }

        val result = svc.sendAction(WsMessageType.PROJECT, "{}")

        assertTrue(result.isSuccess)
        assertEquals(2, sessions.size)
        assertTrue(sessions[0].sent.isEmpty())
        assertEquals(1, sessions[1].sent.size, "sent exactly once where it got through")
        assertTrue(sessions[0].job.isCancelled, "the hung session was dropped")
    }

    @Test
    fun `a fire and forget send that hangs gives up after five seconds`() = runTest {
        var first = true
        val sessions = alwaysThere {
            if (first) {
                first = false
                FakeSession(onSend = { awaitCancellation() })
            } else {
                FakeSession()
            }
        }
        val started = currentTime

        val result = svc.sendAction(WsMessageType.CLEAR, "", fireAndForget = true)

        assertTrue(result.isSuccess)
        assertEquals(5_000L, currentTime - started)
        assertEquals(1, sessions[1].sent.size)
    }

    @Test
    fun `a fire and forget send that throws is retried on a new session`() = runTest {
        var first = true
        val sessions = alwaysThere {
            if (first) {
                first = false
                FakeSession(onSend = { throw IllegalStateException("broken pipe") })
            } else {
                FakeSession()
            }
        }

        val result = svc.sendAction(WsMessageType.SELECT_SONG, "{}", fireAndForget = true)

        assertTrue(result.isSuccess)
        assertTrue(sessions[0].sent.isEmpty())
        assertEquals(1, sessions[1].sent.size)
    }

    @Test
    fun `a send that fails on every session gives up after three and says why`() = runTest {
        val sessions = alwaysThere { FakeSession(onSend = { throw IllegalStateException("socket broke") }) }

        val result = svc.sendAction(WsMessageType.PROJECT, "{}")

        assertEquals("socket broke", result.exceptionOrNull()?.message)
        assertEquals(3, sessions.count { it.job.isCancelled }, "one attempt per session, three in all")
        assertTrue(sessions.all { it.sent.isEmpty() })
    }

    @Test
    fun `a send that fails with no message on every session still fails`() = runTest {
        val sessions = alwaysThere { FakeSession(onSend = { throw object : IllegalStateException() {} }) }

        val result = svc.sendAction(WsMessageType.PROJECT, "{}")

        assertTrue(result.isFailure)
        assertEquals(null, result.exceptionOrNull()?.message)
        assertEquals(3, sessions.count { it.job.isCancelled })
    }

    @Test
    fun `backgrounding the app while an approval waits fails it without sending it again`() = runTest {
        val session = open(FakeSession())

        val pending = async { svc.sendAction(WsMessageType.PROJECT, "{}") }
        runCurrent()
        svc.pause()

        assertEquals("Paused", pending.await().exceptionOrNull()?.message)
        assertEquals(1, session.sent.size)
        assertFalse(svc.connected.value)
    }

    @Test
    fun `closing the client while an approval waits ends the wait instead of leaving it hanging`() = runTest {
        // closeClient runs when the app is torn down; an action still waiting on the operator must
        // not keep its caller suspended for the full two-minute approval window.
        val session = open(FakeSession())

        val pending = async { svc.sendAction(WsMessageType.PROJECT, "{}") }
        runCurrent()
        svc.closeClient()
        runCurrent()

        assertTrue(pending.isCompleted)
        assertEquals(1, session.sent.size, "the frame already sent is not sent again")
        assertFalse(svc.connected.value)
    }

    @Test
    fun `an answer with no action waiting is ignored and the session carries on`() = runTest {
        val session = open(FakeSession())
        val schedule = collected(svc.scheduleUpdated)

        session.push("""{"ok":false,"reason":"late"}""")
        session.push("""{"type":"schedule_updated"}""")
        runCurrent()

        assertEquals(1, schedule.size)
        assertTrue(svc.connected.value)
    }

    // ── What the desktop pushes ──────────────────────────────────────────

    @Test
    fun `the live slide follows the desktop and clearing shows nothing`() = runTest {
        val session = open(FakeSession())
        val cleared = collected(svc.displayCleared)

        session.push("""{"type":"live_state_changed","payload":"{\"liveSlide\":\"LYRICS\"}"}""")
        runCurrent()
        assertEquals("LYRICS", svc.liveSlide.value)

        session.push("""{"type":"display_cleared"}""")
        runCurrent()
        assertEquals(LIVE_NOTHING, svc.liveSlide.value)
        assertEquals(1, cleared.size)
    }

    @Test
    fun `the verse split is the connected desktop's own`() = runTest {
        val session = open(FakeSession())
        session.push("""{"type":"verse_split_changed","payload":"{\"wordsPerPage\":30}"}""")
        session.push("""{"type":"verse_split_changed","payload":"not json"}""")
        runCurrent()
        assertEquals(30, svc.wordsPerVersePage.value)

        open(FakeSession())
        assertEquals(0, svc.wordsPerVersePage.value, "a desktop that never says is not given the last one's")
    }

    @Test
    fun `a live state that cannot be read leaves the live slide alone`() = runTest {
        val session = open(FakeSession())
        session.push("""{"type":"live_state_changed","payload":"{\"liveSlide\":\"PICTURES\"}"}""")

        session.push("""{"type":"live_state_changed","payload":"not json"}""")
        runCurrent()

        assertEquals("PICTURES", svc.liveSlide.value)
    }

    @Test
    fun `an answer whose fields cannot be read still lets the waiting action through`() = runTest {
        val session = open(FakeSession())

        val pending = async { svc.sendAction(WsMessageType.PROJECT, "{}") }
        runCurrent()
        session.push("""{"ok":"yes please"}""")

        assertTrue(pending.await().isSuccess)
        assertEquals(1, session.sent.size)
    }

    @Test
    fun `the media state follows the desktop and one that cannot be read is ignored`() = runTest {
        val session = open(FakeSession())
        session.push("""{"type":"media_state_changed","payload":"{\"isLoaded\":true,\"title\":\"Sermon\"}"}""")
        runCurrent()

        session.push("""{"type":"media_state_changed","payload":"not json"}""")
        runCurrent()

        assertEquals("Sermon", svc.mediaState.value?.title)
        assertEquals(true, svc.mediaState.value?.isLoaded)
    }

    @Test
    fun `a section index that is not a number is ignored`() = runTest {
        val session = open(FakeSession())
        val sections = collected(svc.songSectionSelected)

        session.push("""{"type":"song_section_selected","payload":"chorus"}""")
        session.push("""{"type":"song_section_selected","payload":"3"}""")
        runCurrent()

        assertEquals(listOf(3), sections)
    }

    @Test
    fun `each list the desktop changes raises its own signal`() = runTest {
        val session = open(FakeSession())
        val bible = collected(svc.bibleUpdated)
        val presentations = collected(svc.presentationUpdated)
        val pictures = collected(svc.picturesUpdated)
        val questions = collected(svc.questionsUpdated)
        val songs = collected(svc.songsUpdated)

        for (type in listOf("bible_updated", "presentation_updated", "pictures_updated", "questions_updated")) {
            session.push("""{"type":"$type"}""")
        }
        runCurrent()

        assertEquals(listOf(1, 1, 1, 1), listOf(bible.size, presentations.size, pictures.size, questions.size))
        assertTrue(songs.isEmpty(), "nothing said the songs changed")
    }

    @Test
    fun `frames that are not events do not drop the session`() = runTest {
        // A binary frame, a JSON array and an event this build does not know.
        val session = open(FakeSession())
        val schedule = collected(svc.scheduleUpdated)

        session.frames.trySend(Frame.Binary(true, byteArrayOf(1, 2, 3)))
        session.push("[1,2,3]")
        session.push("""{"type":"something_new"}""")
        session.push("""{"type":"schedule_updated"}""")
        runCurrent()

        assertEquals(1, schedule.size)
        assertTrue(svc.connected.value)
        assertNull(svc.liveSlide.value)
    }
}
