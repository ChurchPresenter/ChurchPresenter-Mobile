package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.Parameters
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The song-detail query string, the flexible scan's rejects, and how a song is named when projected. */
class SongServiceBranchesTest {

    private var query: Parameters = Parameters.Empty

    private fun service(body: String = """{"title":"T","text":"line"}""", ws: FakeWsSender = FakeWsSender()) =
        SongService(
            AppSettings(InMemorySettingsStorage()),
            ws,
            HttpClient(
                MockEngine { request ->
                    query = request.url.parameters
                    respond(body)
                },
            ),
        )

    @Test
    fun `a blank songbook and a negative id are left out of the request`() = runTest {
        service().getSongDetail("42", "", -1, "Grace").getOrThrow()

        assertNull(query["songbook"])
        assertNull(query["id"])
        assertNull(query["title"], "a numbered song is found by its number, not its title")
    }

    @Test
    fun `a songbook and an id are sent when known`() = runTest {
        service().getSongDetail("42", "Hymns", 7, null).getOrThrow()

        assertEquals("Hymns", query["songbook"])
        assertEquals("7", query["id"])
    }

    @Test
    fun `an unnumbered song with no title is asked for by its placeholder alone`() = runTest {
        service().getSongDetail("", null, -1, "").getOrThrow()
        assertNull(query["title"])

        service().getSongDetail("", null, -1, null).getOrThrow()
        assertNull(query["title"])
    }

    @Test
    fun `arrays that are not verses and values that are not text are passed over by the scan`() = runTest {
        val lyrics = "Amazing grace how sweet the sound\\nThat saved a wretch like me"
        val body = """{"title":"T","ids":[1,2,3],"meta":{"k":"v"},"count":4,"refrainText":"$lyrics"}"""

        val detail = service(body).getSongDetail("1", null, -1, null).getOrThrow()

        assertTrue(detail.hasLyrics)
        assertEquals("Amazing grace how sweet the sound\nThat saved a wretch like me", detail.text)
    }

    @Test
    fun `projecting an unnumbered song names it by title alone`() = runTest {
        val ws = FakeWsSender()

        service(ws = ws).projectSong(Song(id = 1, number = "", title = "Be Thou My Vision")).getOrThrow()

        assertEquals(WsMessageType.PROJECT, ws.lastType)
        assertTrue(ws.lastPayload.contains("\"displayText\":\"Be Thou My Vision\""), ws.lastPayload)
        assertTrue(ws.lastPayload.contains("\"songNumber\":0"), ws.lastPayload)
        assertFalse(ws.calls.last().third, "projecting waits for the desktop to confirm")
    }

    @Test
    fun `scheduling a numbered song names it by number and title`() = runTest {
        val ws = FakeWsSender()

        service(ws = ws).addSongToSchedule(Song(id = 1, number = "10b", title = "Vision")).getOrThrow()

        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)
        assertTrue(ws.lastPayload.contains("\"displayText\":\"10b - Vision\""), ws.lastPayload)
        assertTrue(ws.lastPayload.contains("\"songNumber\":0"), ws.lastPayload)
    }
}
