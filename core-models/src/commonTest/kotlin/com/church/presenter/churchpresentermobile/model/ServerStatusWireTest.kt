package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `GET /api/status` as the desktop sends it (COMPANION_API.md), and the probe
 * outcomes and warnings the connection screen is built from.
 */
class ServerStatusWireTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `the documented status response decodes every field the app reads`() {
        val body = """
            {
              "appVersion": "1.4.2",
              "endpoints": ["songs", "bible", "schedule", "presentations", "pictures", "status"],
              "apiKeyStatus": "none",
              "bibles": ["KJV"],
              "songbooks": ["Hymns", "Contemporary"],
              "features": ["canvas", "calendar"],
              "permissions": {
                "canPresent": true,
                "canAddToSchedule": true,
                "canRemoveFromSchedule": true,
                "canGoLive": true,
                "canUploadFiles": false,
                "maxMediaUploadMb": 250
              }
            }
        """.trimIndent()

        val status = json.decodeFromString<ServerStatus>(body)

        assertEquals("1.4.2", status.appVersion)
        assertEquals(listOf("songs", "bible", "schedule", "presentations", "pictures", "status"), status.endpoints)
        assertEquals("none", status.apiKeyStatus)
        assertEquals(listOf("KJV"), status.bibles)
        assertEquals(listOf("Hymns", "Contemporary"), status.songbooks)
        assertEquals(listOf("canvas", "calendar"), status.features)
        assertTrue(status.permissions.canPresent)
        assertFalse(status.permissions.canUploadFiles)
        assertEquals(250, status.permissions.maxMediaUploadMb)
        // Never on the wire: a body that decoded at all came from a live endpoint.
        assertTrue(status.endpointAvailable)
        assertEquals(listOf<StatusWarning>(StatusWarning.UploadBlocked), status.deriveWarnings())
    }

    @Test
    fun `an older desktop's bare status leaves everything permissive`() {
        val status = json.decodeFromString<ServerStatus>("""{"appVersion":"1.0.0"}""")

        assertNull(status.apiKeyStatus)
        assertTrue(status.endpoints.isEmpty())
        assertTrue(status.features.isEmpty())
        assertEquals(DevicePermissions(), status.permissions)
        assertEquals(700, status.permissions.maxMediaUploadMb)
    }

    @Test
    fun `a verified probe carries the status it read`() {
        val status = ServerStatus(appVersion = "2.0.0", bibles = listOf("KJV"), songbooks = listOf("Hymns"))
        val probe: StatusProbeResult = StatusProbeResult.Verified(status)

        assertTrue(probe is StatusProbeResult.Verified)
        assertEquals("2.0.0", probe.status.appVersion)
    }

    @Test
    fun `the four probe outcomes are told apart`() {
        val outcomes = listOf(
            StatusProbeResult.Verified(ServerStatus()),
            StatusProbeResult.ReachableNoStatusEndpoint,
            StatusProbeResult.Unauthorized(401),
            StatusProbeResult.NotChurchPresenter("nginx welcome page"),
        )

        assertEquals(outcomes.size, outcomes.toSet().size)
        assertEquals(StatusProbeResult.ReachableNoStatusEndpoint, StatusProbeResult.ReachableNoStatusEndpoint)
        assertNotEquals<StatusProbeResult>(StatusProbeResult.Unauthorized(401), StatusProbeResult.Unauthorized(403))
    }

    @Test
    fun `a rejected probe keeps the status code and a foreign host keeps what it said`() {
        assertEquals(403, StatusProbeResult.Unauthorized(403).httpStatus)
        assertEquals("nginx welcome page", StatusProbeResult.NotChurchPresenter("nginx welcome page").detail)
    }

    @Test
    fun `warnings that carry data keep it`() {
        assertNull(StatusWarning.UnknownVersion(null).version)
        assertEquals("0.9", StatusWarning.UnknownVersion("0.9").version)
        assertEquals("bible", StatusWarning.MissingEndpoint("bible").endpoint)
        assertNotEquals<StatusWarning>(StatusWarning.MissingEndpoint("bible"), StatusWarning.MissingEndpoint("songs"))
    }
}
