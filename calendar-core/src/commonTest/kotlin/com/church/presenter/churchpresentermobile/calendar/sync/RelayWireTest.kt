package com.church.presenter.churchpresentermobile.calendar.sync

import com.church.presenter.churchpresentermobile.model.PresetSummary
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The relay's and the desktop's JSON shapes, read and written the way
 * [RelayClient] does: unknown keys ignored, defaults written. A relay or desktop
 * older or newer than this phone leaves fields out, and each must then read as
 * "nothing" rather than failing the whole sync.
 */
class RelayWireTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun `a changes page with only a revision has nothing in it and nothing more to fetch`() {
        val page = json.decodeFromString(ChangesResponse.serializer(), """{"rev":12}""")

        assertEquals(ChangesResponse(rev = 12), page)
        assertTrue(page.records.isEmpty())
        assertTrue(page.tombstones.isEmpty())
        assertEquals("", page.presetsBox)
        assertFalse(page.more)
    }

    @Test
    fun `a full changes page carries its records tombstones and the flag to read on`() {
        val body = """
            {"rev":40,"more":true,"presetsBox":"sealed",
             "records":[{"id":"svc-1","keepUntil":"2026-12-31","box":"abc","updatedAt":"2026-12-01T10:00:00Z",
                         "updatedBy":"dev-7","rev":39,"unknown":1}],
             "tombstones":[{"id":"svc-0","deletedAt":"2026-11-30T09:00:00Z"}]}
        """.trimIndent()

        val page = json.decodeFromString(ChangesResponse.serializer(), body)

        assertTrue(page.more)
        assertEquals("sealed", page.presetsBox)
        val record = page.records.single()
        assertEquals("dev-7", record.updatedBy)
        assertEquals(39L, record.rev)
        assertEquals(RemoteTombstone("svc-0", "2026-11-30T09:00:00Z"), page.tombstones.single())
        assertEquals("2026-11-30T09:00:00Z", page.tombstones.single().deletedAt)
    }

    @Test
    fun `a record from a relay that does not say who wrote it reads as nobody`() {
        val record = json.decodeFromString(SealedRecord.serializer(), """{"id":"a","keepUntil":"k","box":"b"}""")

        assertEquals("", record.updatedBy)
        assertEquals("", record.updatedAt)
        assertEquals(0L, record.rev)
    }

    @Test
    fun `a write answer carries the revision it was stored at`() {
        assertEquals(WriteResponse(rev = 7), json.decodeFromString(WriteResponse.serializer(), """{"rev":7}"""))
        assertEquals("""{"rev":7}""", json.encodeToString(WriteResponse.serializer(), WriteResponse(7)))
    }

    @Test
    fun `an enroll request sends the phone's name and the code the operator typed`() {
        val body = EnrollBody(deviceName = "Pixel 8", code = "482913")

        assertEquals("Pixel 8", body.deviceName)
        assertEquals("482913", body.code)
        assertEquals(
            """{"deviceName":"Pixel 8","code":"482913"}""",
            json.encodeToString(EnrollBody.serializer(), body),
        )
    }

    @Test
    fun `an empty preset index has no presets and one with presets keeps their order`() {
        assertEquals(PresetIndex(), json.decodeFromString(PresetIndex.serializer(), "{}"))
        assertTrue(PresetIndex().presets.isEmpty())

        val index = PresetIndex(listOf(PresetSummary("b", "Second"), PresetSummary("a", "First")))
        val read = json.decodeFromString(PresetIndex.serializer(), json.encodeToString(PresetIndex.serializer(), index))

        assertEquals(listOf("b", "a"), read.presets.map { it.id })
    }

    @Test
    fun `a song catalog with no books is empty rather than an error`() {
        assertEquals(
            SongCatalogRecordsResponse(),
            json.decodeFromString(SongCatalogRecordsResponse.serializer(), "{}"),
        )
        assertTrue(SongCatalogRecordsResponse().books.isEmpty())
    }

    @Test
    fun `a song catalog keeps each book's part and songs`() {
        val body = """{"books":[{"songbook":"Hymns","part":2,"songs":[{"n":"42","t":"Amazing Grace","s":240}]}]}"""

        val books = json.decodeFromString(SongCatalogRecordsResponse.serializer(), body).books

        assertEquals(
            listOf(CatalogRecord("Hymns", part = 2, songs = listOf(CatalogSong("42", "Amazing Grace", s = 240)))),
            books,
        )
    }

    @Test
    fun `an enroll reply from an older desktop completes nothing`() {
        // It kept the keys for its QR code; the phone must scan that instead.
        val reply = json.decodeFromString(
            EnrollReply.serializer(),
            """{"relayUrl":"https://sync.example.org","instanceId":"inst-1"}""",
        )

        assertNull(reply.toState())
    }
}
