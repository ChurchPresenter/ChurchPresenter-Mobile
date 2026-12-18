package com.church.presenter.churchpresentermobile.tv

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import io.ktor.client.plugins.websocket.WebSockets as ClientWebSockets
import io.ktor.server.websocket.WebSockets as ServerWebSockets

/**
 * A TV showing a desktop's output, over a real socket and a real image decoder:
 * the pieces [DesktopSourceTest] and [FrameCompositorTest] replace with seams.
 * A stand-in desktop on a loopback port sends a header and a PNG; the TV must
 * paint it where the header says.
 *
 * Real time, with a hard budget, because a real socket's handshake cannot run on
 * a virtual clock. On the JVM because it needs a real bitmap and a server.
 */
class DesktopFramesLiveTest {

    /**
     * Compose 1.13 installs its Skia graphics when a window or a Compose test starts; these tests
     * make pictures with neither, so they install it themselves. Installing it twice is a no-op.
     */
    @OptIn(InternalComposeUiApi::class)
    @BeforeTest
    fun installComposeGraphics() = registerSkikoComposeImplementation()

    private fun liveTest(block: suspend CoroutineScope.() -> Unit) =
        runBlocking { withTimeout(TEST_BUDGET_MS) { block() } }

    /** A [width] x [height] PNG of one solid colour. */
    private fun png(width: Int, height: Int, argb: Int): ByteArray {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        for (x in 0 until width) for (y in 0 until height) image.setRGB(x, y, argb)
        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }

    /** A desktop message: six big-endian numbers, then the picture. */
    private fun message(numbers: List<Int>, picture: ByteArray): ByteArray =
        numbers.flatMap { n -> listOf(n ushr 24, n ushr 16, n ushr 8, n).map { it.toByte() } }.toByteArray() +
            picture

    private fun desktop(port: Int) = TvSource("Sanctuary PC", "127.0.0.1", port, SourceKind.DESKTOP, output = 1)

    private fun serve(configure: Application.() -> Unit): EmbeddedServer<*, *> =
        embeddedServer(CIO, port = 0, module = configure).also { it.start(wait = false) }

    private suspend fun EmbeddedServer<*, *>.port(): Int = engine.resolvedConnectors().first().port

    @Test
    fun `a rectangle is painted where its header puts it on a fresh picture`() {
        val red = 0xFFFF0000.toInt()
        val pictures = FrameCompositor()

        val picture = pictures.apply(message(listOf(1, 1, 2, 2, 4, 4), png(2, 2, red)))

        val pixels = assertIs<ImageBitmap>(picture).toPixelMap()
        assertEquals(4, picture.width)
        assertEquals(Color.Red, pixels[1, 1])
        assertEquals(Color.Red, pixels[2, 2])
        assertEquals(0f, pixels[0, 0].alpha, "outside the rectangle nothing was painted")
    }

    @Test
    fun `bytes that are not a picture are skipped by the real decoder`() {
        val garbage = byteArrayOf(1, 2, 3, 4)

        assertNull(FrameCompositor().apply(message(listOf(0, 0, 1, 1, 4, 4), garbage)))
    }

    @Test
    fun `a desktop's pictures arrive over its socket and stay up when it goes away`() = liveTest {
        val blue = 0xFF0000FF.toInt()
        val server = serve {
            install(ServerWebSockets)
            routing {
                webSocket("/api/browser-source/1/ws") {
                    // A text frame is not a picture and must be passed over.
                    send(Frame.Text("hello"))
                    send(Frame.Binary(true, message(listOf(0, 0, 2, 2, 2, 2), png(2, 2, blue))))
                    // Returning closes the socket: the desktop has gone away.
                }
            }
        }
        val client = HttpClient(OkHttp) { install(ClientWebSockets) }
        try {
            val states = desktopLiveStates(desktop(server.port()), client).take(3).toList()

            assertEquals(LiveState.Connecting, states[0])
            val picture = assertIs<LiveState.Picture>(states[1])
            assertEquals(1, picture.version)
            assertEquals(Color.Blue, picture.image.toPixelMap()[0, 0])
            val lost = assertIs<LiveState.Lost>(states[2])
            assertSame(picture.image, lost.lastPicture, "the last picture stays on the TV")
        } finally {
            client.close()
            server.stop(gracePeriodMillis = 0, timeoutMillis = 500)
        }
    }

    @Test
    fun `a desktop's outputs are found from what its pages answer`() = liveTest {
        val server = serve {
            routing {
                get("/browser-source/1") { call.respond(HttpStatusCode.OK, "output") }
                get("/browser-source/2") { call.respond(HttpStatusCode.Unauthorized, "key needed") }
            }
        }
        val client = HttpClient(OkHttp)
        try {
            val outputs = findOutputs(desktop(server.port()), client)

            assertEquals(listOf(DesktopOutput(1, needsKey = false), DesktopOutput(2, needsKey = true)), outputs)
        } finally {
            client.close()
            server.stop(gracePeriodMillis = 0, timeoutMillis = 500)
        }
    }

    @Test
    fun `a desktop that cannot be reached offers no outputs`() = liveTest {
        val client = HttpClient(MockEngine { error("unreachable") })
        try {
            assertTrue(findOutputs(desktop(port = 9), client).isEmpty())
        } finally {
            client.close()
        }
    }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
