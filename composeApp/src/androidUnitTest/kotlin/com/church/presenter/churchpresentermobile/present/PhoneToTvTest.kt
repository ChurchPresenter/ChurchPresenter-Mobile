package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.tv.LiveState
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.tv.phoneLiveStates
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

private const val BUDGET_MS = 15_000L

/** This phone's server (`:live-output`) and a TV's view of it (`:tv`), over a real socket. */
class PhoneToTvTest {

    @Test
    fun `a TV watching this phone is given the slide on screen and then the next`() = runBlocking {
        val server = LocalWebServer(WebAssets(emptyMap()), PhotoSource.NONE)
        val client = HttpClient(OkHttp) { install(WebSockets) }
        val port = server.start(0, emptyList())
        fun envelope(rev: Long, words: String) =
            Json.encodeToString(SlideEnvelope(rev = rev, slide = Slide(body = words)))
        server.publish(envelope(1, "verse one"))

        val seen = try {
            withTimeout(BUDGET_MS) {
                phoneLiveStates(TvSource("Pixel", "127.0.0.1", port), client)
                    .onEach { state ->
                        val showing = (state as? LiveState.Showing)?.slide?.body
                        if (showing == "verse one") server.publish(envelope(2, "verse two"))
                    }
                    .take(3)
                    .toList()
            }
        } finally {
            server.stop()
            client.close()
        }

        assertEquals(
            listOf("verse one", "verse two"),
            seen.filterIsInstance<LiveState.Showing>().map { it.slide.body },
        )
    }
}
