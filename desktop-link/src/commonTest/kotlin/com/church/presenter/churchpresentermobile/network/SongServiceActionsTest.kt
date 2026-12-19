package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the song actions send over the socket, and what a source without a catalog answers. */
class SongServiceActionsTest {

    private val settings get() = AppSettings(InMemorySettingsStorage())
    private val unusedClient get() = mockClient { respond("", HttpStatusCode.OK) }

    @Test
    fun songSelectProjectScheduleAndSection() = runTest {
        val ws = FakeWsSender()
        val svc = SongService(settings, ws, unusedClient)
        val song = Song(id = 1, number = "42", title = "Amazing Grace", bookName = "Hymns")

        svc.selectSong(song).getOrThrow()
        assertEquals(WsMessageType.SELECT_SONG, ws.lastType)
        assertTrue(ws.lastPayload.contains("\"songNumber\":42"))
        assertTrue(ws.lastPayload.contains("Amazing Grace"))

        svc.projectSong(song).getOrThrow()
        assertEquals(WsMessageType.PROJECT, ws.lastType)
        assertTrue(ws.lastPayload.contains("42 - Amazing Grace")) // displayText built from number+title

        svc.addSongToSchedule(song).getOrThrow()
        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)

        svc.selectVerse("42", 2).getOrThrow()
        assertEquals(WsMessageType.SELECT_SONG_SECTION, ws.lastType)
        assertTrue(ws.lastPayload.contains("\"section\":2"))

        svc.clearDisplay().getOrThrow()
        assertEquals(WsMessageType.CLEAR, ws.lastType)
    }

    @Test
    fun songActionPropagatesFailure() = runTest {
        val ws = FakeWsSender().apply { failWith(RuntimeException("ws down")) }
        val svc = SongService(settings, ws, unusedClient)
        assertTrue(svc.projectSong(Song(number = "1", title = "T")).isFailure)
    }

    @Test
    fun aSourceWithoutACatalogAnswersAnEmptyOne() = runTest {
        val asked = mutableListOf<String>()
        val reader = object : SongReader {
            override suspend fun getSongs(): Result<List<Song>> = Result.success(emptyList())

            override suspend fun getSongDetail(
                number: String,
                bookName: String?,
                songId: Int,
                title: String?,
            ): Result<SongDetail> {
                asked += "$number/$bookName/$songId/$title"
                return Result.success(SongDetail())
            }
        }

        assertEquals(emptyList(), reader.getSongCatalog().getOrThrow())
        reader.getSongDetail("42").getOrThrow()
        assertEquals(listOf("42/null/-1/null"), asked)
    }
}
