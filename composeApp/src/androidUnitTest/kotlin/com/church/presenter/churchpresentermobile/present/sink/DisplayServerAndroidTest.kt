package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.present.PhotoSource
import com.church.presenter.churchpresentermobile.present.WebAssets
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A bind that takes longer than this is stuck. */
private const val TEST_BUDGET_MS = 20_000L

/** The server the app really ships, through the interface [WebPageSink] holds it by. */
class DisplayServerAndroidTest {

    @Test
    fun `the real server binds a port and can be stopped twice`() = runBlocking {
        withTimeout(TEST_BUDGET_MS) {
            val server = localWebServerFactory(WebAssets(emptyMap()), PhotoSource { null })
            try {
                val port = server.start(preferredPort = 0, candidates = emptyList())
                server.publish("{}")

                assertTrue(port > 0, "no port was reported")
                assertEquals(port, server.start(preferredPort = 0, candidates = emptyList()))
                assertEquals(0, server.clientCount.value)
            } finally {
                server.stop()
                server.stop()
            }
        }
    }
}
