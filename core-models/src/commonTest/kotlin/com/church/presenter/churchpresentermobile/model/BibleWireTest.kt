package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/**
 * `GET /api/bible` as the desktop sends it (COMPANION_API.md), and the verse the
 * phone sends to `POST /api/project` / `/api/schedule/add`.
 */
class BibleWireTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `the documented book list decodes ids — names and chapter sizes`() {
        val body = """
            {
              "translation": "KJV",
              "books": [
                { "book-id": 1, "book-name": "Genesis", "chapter-total": 50,
                  "chapters": [ { "chapter": 1, "verse-total": 31 }, { "chapter": 2, "verse-total": 25 } ] },
                { "book-id": 43, "book-name": "John", "chapter-total": 21,
                  "chapters": [ { "chapter": 1, "verse-total": 51 }, { "chapter": 3, "verse-total": 36 } ] }
              ],
              "book-total": 66,
              "verse-total": 31102
            }
        """.trimIndent()

        val books = json.decodeFromString<BibleBooksResponse>(body).allBooks

        assertEquals(listOf(1, 43), books.map { it.bookId })
        assertEquals(listOf("Genesis", "John"), books.map { it.bookName })
        assertEquals(listOf("Genesis", "John"), books.map { it.displayName })
        assertNull(books.first().name)
        assertEquals(50, books.first().totalChapters)
        val john = books.last()
        assertEquals(listOf(1, 3), john.chapters.orEmpty().map { it.chapter })
        assertEquals(listOf(51, 36), john.chapters.orEmpty().map { it.verseTotal })
    }

    @Test
    fun `a chapter whose verse count is not sent has none`() {
        assertNull(json.decodeFromString<BibleChapterInfo>("""{"chapter":4}""").verseTotal)
    }

    @Test
    fun `a verse sent under text keeps it`() {
        val verse = json.decodeFromString<BibleVerse>("""{"verse":16,"text":"For God so loved the world"}""")

        assertEquals("For God so loved the world", verse.text)
        assertNull(verse.content)
    }

    @Test
    fun `a desktop-sourced verse sends only the reference and its text`() {
        val request = ProjectBibleRequest(
            BibleItemPayload(bookName = "John", chapter = 3, verseNumber = 16, verseText = "For God so loved"),
        )
        val item = json.parseToJsonElement(json.encodeToString(request)).jsonObject["item"]?.jsonObject

        // Defaults are not encoded, so an older desktop sees exactly what it always did.
        assertEquals(setOf("bookName", "chapter", "verseNumber", "verseText"), item?.keys)
        assertEquals("John", item?.get("bookName")?.jsonPrimitive?.content)
        assertEquals(3, item?.get("chapter")?.jsonPrimitive?.int)
        assertEquals(16, item?.get("verseNumber")?.jsonPrimitive?.int)
    }

    @Test
    fun `a verse read from a downloaded Bible tells the desktop to show the phone's words`() {
        val payload = BibleItemPayload(
            id = "v1",
            bookName = "Jean",
            chapter = 3,
            verseNumber = 16,
            verseText = "Car Dieu a tant aimé le monde",
            verseRange = "16-17",
            bibleName = "Louis Segond",
            bibleAbbreviation = "LSG",
            useClientText = true,
            bookId = 43,
        )
        val item = json.parseToJsonElement(json.encodeToString(payload)).jsonObject

        assertEquals("v1", item["id"]?.jsonPrimitive?.content)
        assertEquals("16-17", item["verseRange"]?.jsonPrimitive?.content)
        assertEquals("Louis Segond", item["bibleName"]?.jsonPrimitive?.content)
        assertEquals("LSG", item["bibleAbbreviation"]?.jsonPrimitive?.content)
        assertEquals(true, item["useClientText"]?.jsonPrimitive?.boolean)
        assertEquals(43, item["bookId"]?.jsonPrimitive?.int)

        val decoded = json.decodeFromString<BibleItemPayload>(json.encodeToString(payload))
        assertEquals("Louis Segond", decoded.bibleName)
        assertEquals(43, decoded.bookId)
    }

    @Test
    fun `a verse source names the translation and its abbreviation`() {
        val source = VerseSource(name = "King James Version", abbreviation = "KJV")

        assertEquals("King James Version", source.name)
        assertEquals("KJV", source.abbreviation)
        assertNotEquals(source, VerseSource(name = "King James Version", abbreviation = "AKJV"))
    }
}
