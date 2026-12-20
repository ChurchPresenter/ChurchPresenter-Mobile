package com.church.presenter.churchpresentermobile.tv

import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.model.SlideMessageType
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.server.websocket.WebSockets as ServerWebSockets

/**
 * A TV following a phone over a real socket, which [LiveStreamTest] replaces with a seam. Real time
 * with a hard budget, because a socket's handshake cannot run on a virtual clock.
 */
class PhoneLiveStatesLiveTest {

    private fun envelope(rev: Long, words: String) =
        Json.encodeToString(SlideEnvelope(rev = rev, slide = Slide(body = words)))

    private val ended = Json.encodeToString(SlideEnvelope(rev = 9, type = SlideMessageType.BYE))

    /** What a TV sees of a phone that answers each connection, numbered from one, with [phone]. */
    private fun watching(
        phone: suspend DefaultWebSocketServerSession.(connection: Int) -> Unit,
        block: suspend (Flow<LiveState>) -> Unit,
    ) = runBlocking {
        val connections = AtomicInteger()
        val server = embeddedServer(CIO, port = 0) {
            install(ServerWebSockets)
            routing { webSocket("/live") { phone(connections.incrementAndGet()) } }
        }.also { it.start(wait = false) }
        val client = HttpClient(OkHttp) { install(ClientWebSockets) }
        try {
            withTimeout(TEST_BUDGET_MS) {
                val port = server.engine.resolvedConnectors().first().port
                block(phoneLiveStates(TvSource("Pixel", "127.0.0.1", port), client))
            }
        } finally {
            client.close()
            server.stop(0, 0)
        }
    }

    private fun words(states: List<LiveState>) = states.filterIsInstance<LiveState.Showing>().map { it.slide.body }

    @Test
    fun `each slide sent as words is shown and anything else is passed over`() {
        val shown = CompletableDeferred<Unit>()
        watching(phone = {
            send(Frame.Text(envelope(1, "verse one")))
            send(Frame.Binary(true, byteArrayOf(1, 2, 3)))
            send(Frame.Text("not a slide"))
            // The second slide comes while the TV is already up, as it does in a service.
            shown.await()
            send(Frame.Text(envelope(2, "verse two")))
            send(Frame.Text(ended))
            closeReason.await()
        }) { states ->
            val seen = states.onEach { if (it is LiveState.Showing) shown.complete(Unit) }.take(4).toList()

            assertEquals(LiveState.Connecting, seen.first())
            assertEquals(listOf("verse one", "verse two"), words(seen))
            assertEquals(LiveState.Ended, seen.last())
        }
    }

    @Test
    fun `a phone that hangs up keeps its last slide up and is followed again when it returns`() =
        watching(phone = { connection ->
            send(Frame.Text(envelope(1, "from connection $connection")))
            if (connection == 1) close() else closeReason.await()
        }) { states ->
            val seen = states.take(4).toList()

            assertEquals(listOf("from connection 1", "from connection 2"), words(seen))
            assertEquals("from connection 1", assertIs<LiveState.Lost>(seen[2]).lastSlide?.body)
        }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
