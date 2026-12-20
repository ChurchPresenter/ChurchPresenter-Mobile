package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.present.PhotoSource
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.WebAsset
import com.church.presenter.churchpresentermobile.present.WebAssets
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

/** The browser screen with the platform's own server, on a platform that has none to run. */
class WebPageSinkWithoutServerTest {

    @Test
    fun `a device that cannot serve says so instead of offering an address`() = runTest {
        val offered = mutableListOf<String?>()
        val sink = WebPageSink(
            preferredPort = 0,
            onBaseUrl = { offered += it },
            address = { "192.168.1.20" },
            loadAssets = { WebAssets(mapOf("index.html" to WebAsset(ByteArray(1), "text/html"))) },
        )

        sink.attach()

        assertEquals(SinkState.ERROR, sink.status.value.state)
        assertNotNull(sink.status.value.detail, "the outputs row has a reason to show")
        assertEquals(emptyList(), offered, "nothing is told it has a server to load from")
    }

    @Test
    fun `the page's own files are found and it is the server that is missing`() = runTest {
        val sink = WebPageSink(preferredPort = 0, address = { "192.168.1.20" })

        sink.attach()

        val assets = WebAssets.load()
        WebAssets.FILE_NAMES.forEach { assertEquals(WebAssets.contentTypeFor(it), assets.forPath(it)?.contentType) }
        assertEquals("The JVM test host does not serve the display page", sink.status.value.detail)
    }

    @Test
    fun `the stand-in server never has a display and can be told anything`() = runTest {
        val server = localWebServerFactory(WebAssets(emptyMap()), PhotoSource.NONE)

        server.publish("{}")
        server.stop()

        assertEquals(0, server.clientCount.value)
        assertFailsWith<UnsupportedOperationException> { server.start(0, emptyList()) }
    }
}
