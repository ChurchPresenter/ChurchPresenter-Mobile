package com.church.presenter.churchpresentermobile.signage

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import org.churchpresenter.signage.core.Manifest
import org.churchpresenter.signage.core.MediaKind
import org.churchpresenter.signage.core.PROTOCOL_VERSION
import org.churchpresenter.signage.core.Playlist
import org.churchpresenter.signage.core.PlaylistItem
import org.churchpresenter.signage.core.ScreenSettings
import org.churchpresenter.signage.core.SignageJson
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * The TV's side of `GET /api/signage/manifest` and `/api/signage/files/{sha}`:
 * what ChurchPresenter's answers mean, and what a sync does with each failure.
 * Every failure is an [IOException], which is what [ManifestSync] turns into
 * "keep playing what you have".
 */
class HttpContentSourceTest {

    private val dir: File = Files.createTempDirectory("signage-http").toFile()
    private val store = SignageStore(dir)

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private val manifest = Manifest(ownerId = "church", screen = ScreenSettings(name = "Lobby"), timeZone = "UTC")

    private val requests = mutableListOf<HttpRequestData>()

    private fun source(
        status: HttpStatusCode = HttpStatusCode.OK,
        etag: String? = "\"v3\"",
        body: String = SignageJson.encodeToString(Manifest.serializer(), manifest),
    ) = HttpContentSource(
        HttpClient(
            MockEngine { request ->
                requests += request
                val headers = etag?.let { headersOf(HttpHeaders.ETag, it) } ?: headersOf()
                respond(body, status, headers)
            },
        ),
        baseUrl = "http://10.0.0.5:8765",
        token = "t0k",
    )

    @Test
    fun `a manifest is read with its version from the ETag`() = runTest {
        val (version, read) = source().manifest()

        assertEquals("v3", version)
        assertEquals(manifest, read)
        val request = requests.single()
        assertEquals("/api/signage/manifest", request.url.encodedPath)
        assertEquals("Bearer t0k", request.headers[HttpHeaders.Authorization])
    }

    @Test
    fun `a manifest with no version is refused`() = runTest {
        val error = assertFailsWith<IOException> { source(etag = null).manifest() }
        assertEquals("manifest has no version", error.message)
    }

    @Test
    fun `a manifest ChurchPresenter refuses to give is a failure naming the status`() = runTest {
        val error = assertFailsWith<IOException> { source(status = HttpStatusCode.Unauthorized).manifest() }
        assertEquals("HTTP 401", error.message)
    }

    @Test
    fun `a manifest that is not JSON is refused as unreadable`() = runTest {
        val error = assertFailsWith<IOException> { source(body = "<html>captive portal</html>").manifest() }
        assertEquals("unreadable manifest", error.message)
    }

    @Test
    fun `a file is streamed from its own address`() = runTest {
        val text = source(body = "picture bytes").file("abc123") { it.readBytes().decodeToString() }

        assertEquals("picture bytes", text)
        assertEquals("/api/signage/files/abc123", requests.single().url.encodedPath)
        assertEquals("Bearer t0k", requests.single().headers[HttpHeaders.Authorization])
    }

    @Test
    fun `a file ChurchPresenter does not have is a failure naming the status`() = runTest {
        val error = assertFailsWith<IOException> {
            source(status = HttpStatusCode.NotFound, body = "").file("abc123") { it.readBytes() }
        }
        assertEquals("HTTP 404", error.message)
    }

    // ── What a sync makes of each failure ────────────────────────────────

    private fun paired() = store.saveIdentity(store.identity().copy(token = "t", ownerId = "church"))

    @Test
    fun `a sync that cannot reach ChurchPresenter says why and changes nothing`() = runTest {
        paired()

        val result = ManifestSync(store, source(status = HttpStatusCode.ServiceUnavailable)).sync()

        assertEquals(SyncResult.Failed("manifest: HTTP 503"), result)
        assertEquals("manifest: HTTP 503", assertIs<SyncResult.Failed>(result).reason)
        assertNull(store.manifest())
    }

    @Test
    fun `a manifest in a newer protocol than this TV speaks is refused`() = runTest {
        paired()
        val newer = manifest.copy(protocol = PROTOCOL_VERSION + 1)

        val result = ManifestSync(store, source(body = SignageJson.encodeToString(Manifest.serializer(), newer))).sync()

        assertEquals(SyncResult.Failed("manifest protocol ${PROTOCOL_VERSION + 1}"), result)
    }

    @Test
    fun `an empty manifest is taken with nothing to download`() = runTest {
        paired()

        val result = assertIs<SyncResult.Updated>(ManifestSync(store, source()).sync())

        assertEquals("v3", result.version)
        assertEquals(0, result.downloaded)
        assertEquals("v3", store.manifest()?.version)
    }

    @Test
    fun `a downloaded file that does not match its hash fails the sync`() = runTest {
        paired()
        val wanted = "0".repeat(64)
        val withFile = manifest.copy(
            playlists = listOf(
                Playlist(
                    "p1",
                    "Welcome",
                    listOf(
                        PlaylistItem(
                            sha256 = wanted,
                            kind = MediaKind.IMAGE,
                        ),
                    ),
                ),
            ),
        )
        val wrongBytes = object : ContentSource {
            override suspend fun manifest() = "v4" to withFile

            override suspend fun <T> file(sha256: String, consume: (InputStream) -> T): T =
                consume("not the picture".byteInputStream())
        }

        val result = ManifestSync(store, wrongBytes).sync()

        assertEquals(SyncResult.Failed("file $wanted did not match its hash"), result)
        assertNull(store.manifest())
    }
}
