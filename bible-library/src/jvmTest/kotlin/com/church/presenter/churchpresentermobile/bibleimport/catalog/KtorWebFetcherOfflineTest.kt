package com.church.presenter.churchpresentermobile.bibleimport.catalog

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertFailsWith

/** The fetcher the app ships, over its own client and a real socket. */
class KtorWebFetcherOfflineTest {

    @Test
    fun `a server that cannot be reached is an exception for the installer to explain`() {
        // Bound and released, so nothing answers there.
        val port = ServerSocket(0).use { it.localPort }
        runBlocking {
            withTimeout(TEST_BUDGET_MS) {
                assertFailsWith<IOException> {
                    KtorWebFetcher().get("http://127.0.0.1:$port/a.zip", emptyMap()) { _, _ -> }
                }
            }
        }
    }

    private companion object {
        const val TEST_BUDGET_MS = 20_000L
    }
}
