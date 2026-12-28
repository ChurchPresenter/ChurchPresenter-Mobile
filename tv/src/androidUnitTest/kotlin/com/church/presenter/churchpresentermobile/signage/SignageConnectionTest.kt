package com.church.presenter.churchpresentermobile.signage

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.churchpresenter.signage.core.PlayerMessage
import org.churchpresenter.signage.core.SECURE_PORT_PATH
import org.churchpresenter.signage.core.ServerMessage
import org.churchpresenter.signage.core.SignageJson
import java.io.File
import java.nio.file.Files
import java.time.Instant
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The TV's connection to ChurchPresenter: whom it tries, how often, and what
 * one open session says and does.
 *
 * A session runs over plain channels on virtual time ([SignageConnection.session]);
 * the retry loop runs against a mock engine that refuses every upgrade, which is
 * what a network with no ChurchPresenter on it looks like.
 */
class SignageConnectionTest {

    private val dir: File = Files.createTempDirectory("signage-connection").toFile()
    private val store = SignageStore(dir)
    private val synced = ArrayList<String>()
    private val player = SignagePlayer(
        store,
        sync = { address ->
            synced += address
            SyncResult.UpToDate
        },
        now = { Instant.EPOCH },
    )
    private val info = PlayerInfo("1.0", 1920, 1080)

    /** Each upgrade the TV asked for, as `host:port` and its `Authorization` header. */
    private val asked = Channel<Pair<String, String?>>(Channel.UNLIMITED)

    private val refusing = HttpClient(
        MockEngine { request ->
            // The question about an encrypted port comes first; what is counted is the control channel.
            if (request.url.encodedPath != SECURE_PORT_PATH) {
                asked.trySend("${request.url.host}:${request.url.port}" to request.headers[HttpHeaders.Authorization])
            }
            respond("", HttpStatusCode.NotFound)
        },
    ) { install(WebSockets) }

    @AfterTest
    fun cleanUp() {
        refusing.close()
        dir.deleteRecursively()
    }

    private fun connection(addresses: () -> List<String> = { emptyList() }) =
        SignageConnection(refusing, store, player, info, addresses)

    private fun paired(): PlayerIdentity =
        store.identity().copy(token = "t", ownerId = "church").also(store::saveIdentity)

    private fun message(text: String): PlayerMessage = SignageJson.decodeFromString(PlayerMessage.serializer(), text)

    private fun server(message: ServerMessage): Frame =
        Frame.Text(SignageJson.encodeToString(ServerMessage.serializer(), message))

    /** One session, its two channels, and what it ended with once it ends. */
    private inner class Session(scope: TestScope, identity: PlayerIdentity, address: String = "a:1") {
        val incoming = Channel<Frame>(Channel.UNLIMITED)
        val outgoing = Channel<Frame>(Channel.UNLIMITED)
        val result = scope.async { connection().session(address, identity, incoming, outgoing) }

        /** Every message the TV has sent so far. */
        fun sent(): List<PlayerMessage> = generateSequence { outgoing.tryReceive().getOrNull() }
            .map { message((it as Frame.Text).readText()) }
            .toList()
    }

    // ── Retrying ─────────────────────────────────────────────────────────

    @Test
    fun `with nothing answering the TV tries less often up to every fifteen seconds`() = runTest {
        val rounds = Channel<Long>(Channel.UNLIMITED)
        backgroundScope.launch {
            connection(addresses = {
                rounds.trySend(currentTime)
                listOf("a:1")
            }).run()
        }

        val times = List(6) { rounds.receive() }

        assertEquals(listOf(0L, 4_000L, 12_000L, 27_000L, 42_000L, 57_000L), times)
    }

    @Test
    fun `the address that answered last is tried first and each address once`() = runTest {
        // A paired TV restarting should not wait on mDNS to find a computer it already knows.
        store.saveIdentity(store.identity().copy(lastAddress = "10.0.0.2:8765"))
        backgroundScope.launch {
            connection(addresses = { listOf("10.0.0.1:8765", "10.0.0.2:8765") }).run()
        }

        val round = List(2) { asked.receive().first }

        assertEquals(listOf("10.0.0.2:8765", "10.0.0.1:8765"), round)
    }

    @Test
    fun `a paired TV asks with its token and an unpaired one without`() = runTest {
        backgroundScope.launch { connection(addresses = { listOf("a:1") }).run() }
        assertNull(asked.receive().second)

        paired()

        // The next round reads the identity afresh.
        assertEquals("Bearer t", asked.receive().second)
    }

    @Test
    fun `after a pairing or a release the TV reconnects at once`() {
        assertEquals(2_000L, backoffAfter(SessionNext.RECONNECT, 15_000L))
    }

    @Test
    fun `a desktop on another protocol is left for a minute`() {
        assertEquals(60_000L, backoffAfter(SessionNext.WAIT_LONG, 2_000L))
    }

    @Test
    fun `a session that ended by itself backs off like a failure`() {
        assertEquals(8_000L, backoffAfter(SessionNext.STAY, 4_000L))
        assertEquals(15_000L, backoffAfter(null, 15_000L))
    }

    // ── One session ──────────────────────────────────────────────────────

    @Test
    fun `an unpaired TV opens with a hello carrying its code and shows the code`() = runTest {
        val session = Session(this, store.identity())
        runCurrent()

        val hello = assertIs<PlayerMessage.Hello>(session.sent().first())

        assertEquals(player.pairingCode, hello.pairingCode)
        assertEquals(SignageScreen.Pairing(player.pairingCode), player.screen.value)
        assertTrue(synced.isEmpty(), "nothing to fetch before it is paired")
        session.incoming.close()
    }

    @Test
    fun `the address that answered is remembered for next time`() = runTest {
        val session = Session(this, store.identity(), address = "10.0.0.7:8765")
        runCurrent()

        assertEquals("10.0.0.7:8765", store.identity().lastAddress)
        session.incoming.close()
    }

    @Test
    fun `a paired TV fetches its manifest as soon as it connects`() = runTest {
        val session = Session(this, paired(), address = "10.0.0.7:8765")
        runCurrent()

        assertEquals(listOf("10.0.0.7:8765"), synced)
        assertNull(assertIs<PlayerMessage.Hello>(session.sent().first()).pairingCode)
        session.incoming.close()
    }

    @Test
    fun `the TV reports its status once a minute while connected`() = runTest {
        val session = Session(this, paired())
        runCurrent()
        session.sent()

        advanceTimeBy(120_001)

        assertEquals(2, session.sent().count { it is PlayerMessage.Status })
        session.incoming.close()
    }

    @Test
    fun `a preview the player makes goes out on the open connection`() = runTest {
        val session = Session(this, paired())
        runCurrent()
        session.sent()
        val preview = PlayerMessage.Preview("jpeg", 480, 270, 0)

        player.outgoing.send(preview)
        runCurrent()

        assertEquals(listOf<PlayerMessage>(preview), session.sent())
        session.incoming.close()
    }

    @Test
    fun `being paired ends the session so the TV reconnects with its token`() = runTest {
        val session = Session(this, store.identity())
        runCurrent()

        session.incoming.send(server(ServerMessage.Paired("token", "church", "First Church")))

        assertEquals(SessionNext.RECONNECT, session.result.await())
        assertTrue(store.identity().isPaired)
    }

    @Test
    fun `nothing more is sent once the session has ended`() = runTest {
        val session = Session(this, paired())
        session.incoming.send(server(ServerMessage.Released))
        session.result.await()
        session.sent()

        advanceTimeBy(180_000)

        assertTrue(session.sent().isEmpty(), "the status reporter stopped with the session")
    }

    @Test
    fun `a desktop on another protocol ends the session for a long wait`() = runTest {
        val session = Session(this, store.identity())

        session.incoming.send(server(ServerMessage.Unsupported(9)))

        assertEquals(SessionNext.WAIT_LONG, session.result.await())
    }

    @Test
    fun `frames the TV cannot read are skipped and the session goes on`() = runTest {
        val session = Session(this, paired())

        session.incoming.send(Frame.Binary(true, byteArrayOf(1, 2, 3)))
        session.incoming.send(Frame.Text("not a message"))
        session.incoming.send(server(ServerMessage.Identify(seconds = 5)))
        runCurrent()

        assertEquals("", player.identify.value, "the message after the junk was acted on")
        session.incoming.close()
        assertEquals(SessionNext.STAY, session.result.await())
    }

    @Test
    fun `a desktop that hangs up leaves the TV to try again later`() = runTest {
        val session = Session(this, paired())

        session.incoming.close()

        assertEquals(SessionNext.STAY, session.result.await())
    }

    @Test
    fun `a slow connection holds messages back and loses none`() = runTest {
        // Both ways unbuffered: each side waits for the other at every message.
        val incoming = Channel<Frame>()
        val outgoing = Channel<Frame>()
        val session = async { connection().session("a:1", paired(), incoming, outgoing) }
        val heard = ArrayList<PlayerMessage>()
        val listening = backgroundScope.launch {
            for (frame in outgoing) {
                delay(50)
                heard += message((frame as Frame.Text).readText())
            }
        }
        incoming.send(server(ServerMessage.Identify(seconds = 5)))
        player.outgoing.send(PlayerMessage.Preview("jpeg", 480, 270, 0))
        advanceTimeBy(60_200)

        incoming.send(server(ServerMessage.Wipe))
        incoming.send(server(ServerMessage.Released))

        assertEquals(SessionNext.RECONNECT, session.await())
        listening.cancel()
        assertIs<PlayerMessage.Hello>(heard.first())
        assertEquals(2, heard.count { it is PlayerMessage.Status })
        assertEquals(1, heard.count { it is PlayerMessage.Preview })
        assertEquals(listOf("a:1", "a:1"), synced, "once on connecting and once after the wipe")
    }
}
