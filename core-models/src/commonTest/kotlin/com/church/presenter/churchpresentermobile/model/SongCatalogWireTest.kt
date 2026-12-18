package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.int
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * `GET /api/songs` as the desktop sends it (COMPANION_API.md), the WebSocket
 * `select_song` payload, and the song keys used when a songbook is missing.
 */
class SongCatalogWireTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `the documented catalogue decodes into books and songs`() {
        val body = """
            {
              "song-book": [
                {
                  "book-name": "Hymns",
                  "song-total": 3,
                  "songs": [
                    { "number": "1",  "title": "Amazing Grace", "tune": "NEW BRITAIN", "author": "John Newton" },
                    { "number": "42", "title": "Great Is Thy Faithfulness", "tune": "", "author": "Thomas Chisholm" },
                    { "number": "85", "title": "How Great Thou Art", "tune": "O STORE GUD", "author": "Carl Boberg",
                      "secondaryTitle": "O Store Gud" }
                  ]
                }
              ],
              "songBooks": 1,
              "total": 3
            }
        """.trimIndent()

        val response = json.decodeFromString<SongsResponse>(body)

        assertEquals(1, response.songBooks)
        assertEquals(3, response.total)
        val book = response.songBook.single()
        assertEquals("Hymns", book.bookName)
        assertEquals(3, book.songTotal)
        assertEquals(listOf("1", "42", "85"), book.songs.map { it.number })
        val first = book.songs.first()
        assertEquals("Amazing Grace", first.title)
        assertEquals("NEW BRITAIN", first.tune)
        assertEquals("John Newton", first.author)
        // Not in the JSON: the row id and book are filled in by the app after parsing.
        assertEquals(-1, first.id)
        assertNull(first.bookName)
        assertNull(first.secondaryTitle)
        assertEquals("O Store Gud", book.songs.last().secondaryTitle)
    }

    @Test
    fun `a catalogue built in code is written under the desktop's kebab-case keys`() {
        // What a fake desktop in a test, or the phone's own server, serves.
        val response = SongsResponse(
            songBook = listOf(
                SongBook(
                    bookName = "Hymns",
                    songTotal = 1,
                    songs = listOf(Song(number = "1", title = "Amazing Grace")),
                ),
            ),
        )
        val obj = json.parseToJsonElement(json.encodeToString(response)).jsonObject
        val book = obj["song-book"]?.let { json.decodeFromJsonElement(SongBook.serializer(), (it as JsonArray)[0]) }

        assertEquals(setOf("song-book"), obj.keys)
        assertEquals("Hymns", book?.bookName)
        assertEquals(1, book?.songTotal)
        assertEquals(response, json.decodeFromString<SongsResponse>(json.encodeToString(response)))
    }

    @Test
    fun `select_song carries the song's id — number — title and book`() {
        val encoded = json.encodeToString(
            SelectSongPayload(id = "7", songNumber = 42, title = "Amazing Grace", songbook = "Hymns"),
        )
        val obj: JsonObject = json.parseToJsonElement(encoded).jsonObject

        assertEquals("7", obj["id"]?.jsonPrimitive?.content)
        assertEquals(42, obj["songNumber"]?.jsonPrimitive?.int)
        assertEquals("Amazing Grace", obj["title"]?.jsonPrimitive?.content)
        assertEquals("Hymns", obj["songbook"]?.jsonPrimitive?.content)
    }

    @Test
    fun `select_song without a book omits it rather than sending a guess`() {
        val encoded = json.encodeToString(SelectSongPayload(id = "7", songNumber = 42, title = "Amazing Grace"))

        assertFalse("songbook" in json.parseToJsonElement(encoded).jsonObject)
        assertNull(json.decodeFromString<SelectSongPayload>(encoded).songbook)
    }

    @Test
    fun `the project payload keeps its songbook`() {
        val request = ProjectSongRequest(
            SongItemPayload(id = "1", songNumber = 42, title = "Amazing Grace", songbook = "Hymns", displayText = "42"),
        )

        assertEquals("Hymns", json.decodeFromString<ProjectSongRequest>(json.encodeToString(request)).item.songbook)
    }

    @Test
    fun `a song with no id and no book is keyed by its number alone`() {
        assertEquals("num:42/", Song(number = "42", title = "Amazing Grace").identity)
    }

    @Test
    fun `a song with no book is named to the desktop with an empty book`() {
        assertEquals("::42", Song(number = "42", title = "Amazing Grace").desktopSongId)
        assertEquals("::Amazing Grace", Song(number = "", title = "Amazing Grace").desktopSongId)
    }

    @Test
    fun `a section named only by name is labelled with it`() {
        assertEquals("Chorus", SongVerse(label = " ", type = "", name = "Chorus", number = 2).displayLabel)
        assertEquals("3", SongVerse(name = " ", number = 3).displayLabel)
    }

    @Test
    fun `a play order naming a section the desktop did not send falls back to the written order`() {
        val detail = SongDetail(
            verses = listOf(
                SongVerse(key = "v1", text = "One"),
                SongVerse(key = "c1", text = "Chorus"),
            ),
            playOrder = listOf("v1", "c1", "v9"),
        )

        assertEquals(listOf("One", "Chorus"), detail.slideVerses.map { it.displayText })
    }

    @Test
    fun `a section sent without a key cannot be called for by the play order`() {
        val detail = SongDetail(
            verses = listOf(
                SongVerse(key = "v1", text = "One"),
                SongVerse(text = "Unkeyed"),
            ),
            playOrder = listOf("v1", "v1"),
        )

        assertEquals(listOf("One", "One"), detail.slideVerses.map { it.displayText })
    }
}
