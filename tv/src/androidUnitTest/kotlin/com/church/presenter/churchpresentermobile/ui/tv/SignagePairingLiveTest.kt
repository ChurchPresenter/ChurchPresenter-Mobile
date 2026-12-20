package com.church.presenter.churchpresentermobile.ui.tv

import com.church.presenter.churchpresentermobile.signage.SignageStore
import com.church.presenter.churchpresentermobile.ui.ComposedTv
import io.ktor.http.HttpHeaders
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.header
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.DefaultWebSocketServerSession
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.churchpresenter.signage.core.IdleCard
import org.churchpresenter.signage.core.Manifest
import org.churchpresenter.signage.core.PlayerMessage
import org.churchpresenter.signage.core.ScreenSettings
import org.churchpresenter.signage.core.ServerMessage
import org.churchpresenter.signage.core.SignageJson
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A TV being paired, over a real socket: a stand-in desktop on a loopback port, and the whole of
 * [SignageMode]. Real time with a hard budget, because a handshake cannot run on a virtual clock.
 */
class SignagePairingLiveTest {

    private val files: File = Files.createTempDirectory("signage-live").toFile()
    private val store = SignageStore(File(files, "signage").apply { mkdirs() })

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively()
    }

    private val manifest = Manifest(
        ownerId = "church",
        screen = ScreenSettings(name = "Lobby"),
        playlists = emptyList(),
        idleCard = IdleCard(title = "Welcome to First Church"),
        timeZone = "UTC",
    )

    private suspend fun DefaultWebSocketServerSession.tell(message: ServerMessage) =
        send(Frame.Text(SignageJson.encodeToString(ServerMessage.serializer(), message)))

    private suspend fun DefaultWebSocketServerSession.hello(): PlayerMessage.Hello {
        val words = (incoming.receive() as Frame.Text).readText()
        return SignageJson.decodeFromString(PlayerMessage.serializer(), words) as PlayerMessage.Hello
    }

    @Test
    fun `a TV shows its code until the desktop approves it and then comes back as that church's`() = runBlocking {
        val code = CompletableDeferred<String?>()
        val approved = CompletableDeferred<Unit>()
        val returned = CompletableDeferred<Pair<String?, String?>>()
        val server = embeddedServer(CIO, port = 0) {
            install(WebSockets)
            routing {
                get("/api/signage/manifest") {
                    call.response.header(HttpHeaders.ETag, "\"v1\"")
                    call.respondText(SignageJson.encodeToString(Manifest.serializer(), manifest))
                }
                webSocket("/api/signage/ws") {
                    val hello = hello()
                    if (hello.pairingCode != null) {
                        code.complete(hello.pairingCode)
                        approved.await()
                        tell(ServerMessage.Paired("token", "church", "First Church"))
                    } else {
                        returned.complete(call.request.headers[HttpHeaders.Authorization] to hello.pairingCode)
                        tell(ServerMessage.Identify(seconds = 60))
                    }
                    closeReason.await()
                }
            }
        }.also { it.start(wait = false) }
        try {
            withTimeout(TEST_BUDGET_MS) {
                val address = "127.0.0.1:${server.engine.resolvedConnectors().first().port}"
                store.saveIdentity(store.identity().copy(lastAddress = address))
                coroutineScope {
                    val tv = ComposedTv(files, this)
                    try {
                        tv.show { SignageMode(appVersion = "1.0") }

                        tv.until { TvTags.PAIRING_CODE in tv.tags() }
                        assertEquals(true, code.await() in tv.texts())

                        approved.complete(Unit)
                        tv.until { returned.isCompleted }
                        val (token, secondCode) = returned.await()
                        assertEquals("Bearer token", token)
                        assertNull(secondCode, "a paired TV gives no code")
                        tv.until { "Welcome to First Church" in tv.texts() }
                        tv.until { "Lobby" in tv.texts() }
                        assertEquals(false, TvTags.PAIRING_CODE in tv.tags())
                    } finally {
                        tv.leave()
                    }
                }
            }
        } finally {
            server.stop(0, 0)
        }
    }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
