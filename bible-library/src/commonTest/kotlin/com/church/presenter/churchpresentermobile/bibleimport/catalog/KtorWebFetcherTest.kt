package com.church.presenter.churchpresentermobile.bibleimport.catalog

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The real fetcher, over a client whose network is a [MockEngine]. */
class KtorWebFetcherTest {

    private val body = ByteArray(10_000) { it.toByte() }

    @Test
    fun `the answer carries the body its status and its headers in lower case`() = runTest {
        val engine = MockEngine { respond(body, HttpStatusCode.OK, headersOf("ETag", "abc")) }

        val response = KtorWebFetcher(HttpClient(engine)).get("https://example.org/a.zip", emptyMap()) { _, _ -> }

        assertTrue(response.isSuccess)
        assertContentEquals(body, response.body)
        assertEquals("abc", response.headers["etag"], "GitHub's ETag is looked up in lower case")
    }

    @Test
    fun `the caller's headers are sent along with the app's name`() = runTest {
        val engine = MockEngine { respond(body) }

        KtorWebFetcher(HttpClient(engine)).get("https://example.org", mapOf("If-None-Match" to "abc")) { _, _ -> }

        val sent = engine.requestHistory.single().headers
        assertEquals("abc", sent["If-None-Match"])
        assertEquals("ChurchPresenter-Mobile", sent["User-Agent"])
    }

    @Test
    fun `progress ends at the whole body`() = runTest {
        val engine = MockEngine { respond(body, headers = headersOf("Content-Length", "${body.size}")) }
        val reported = mutableListOf<Long>()

        KtorWebFetcher(HttpClient(engine)).get("https://example.org", emptyMap()) { received, _ ->
            reported += received
        }

        assertEquals(body.size.toLong(), reported.last())
    }

    @Test
    fun `an error status is an answer and not an exception`() = runTest {
        val engine = MockEngine { respond("gone", HttpStatusCode.NotFound) }

        val response = KtorWebFetcher(HttpClient(engine)).get("https://example.org", emptyMap()) { _, _ -> }

        assertEquals(404, response.status)
        assertFalse(response.isSuccess)
    }
}
