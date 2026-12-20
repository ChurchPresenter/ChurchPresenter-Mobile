package com.church.presenter.churchpresentermobile.testutil

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A stand-in for the desktop that only pushes events and counts what it is asked for. It has no content,
 * so every request is answered "not found". On a loopback port: nothing leaves the machine.
 */
class PushingDesktop {

    private val pushes = MutableSharedFlow<String>(extraBufferCapacity = 16)
    private val listening = MutableStateFlow(0)
    private val asked = MutableStateFlow(emptyList<String>())
    private var server: EmbeddedServer<*, *>? = null

    /** Starts on a free port and returns it. */
    suspend fun start(): Int {
        val engine = embeddedServer(CIO, port = 0) {
            install(WebSockets)
            routing {
                webSocket("/ws") {
                    val pusher = launch {
                        pushes.onSubscription { listening.update { it + 1 } }.collect { send(Frame.Text(it)) }
                    }
                    incoming.receiveCatching()
                    pusher.cancel()
                }
                get("{path...}") {
                    asked.update { it + call.request.path() }
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
        engine.start(wait = false)
        server = engine
        return engine.engine.resolvedConnectors().first().port
    }

    fun stop() {
        server?.stop(gracePeriodMillis = 0, timeoutMillis = 500)
    }

    suspend fun awaitListener() = listening.first { it > 0 }

    /** Sends the phone the event called [type]. */
    fun push(type: String) = check(pushes.tryEmit("""{"type":"$type"}"""))

    /** How many times something under [path] has been asked for. */
    fun timesAsked(path: String): Int = asked.value.count { path in it }
}
