package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.WebAsset
import com.church.presenter.churchpresentermobile.present.WebAssets
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
