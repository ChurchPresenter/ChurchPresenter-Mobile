package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests the `.cpset` document — a songbook or a Sunday's set shared between devices — as
 * `CpsetSerializer` reads it, and the counts the import preview shows before anything is written.
 */
class CpsetDocumentTest {

    /** The configuration `CpsetSerializer` reads files with. */
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val sample = """
        {
          "format": "churchpresenter.set",
          "version": 1,
          "exportedAt": 1765700000000,
          "appVersion": "2.4.0",
          "name": "Christmas Sunday",
          "songs": [
            {
              "id": "song-1",
              "number": "42",
              "title": "O Holy Night",
              "author": "Adolphe Adam",
              "sections": [
                { "type": "VERSE", "text": "O holy night" },
                { "type": "CHORUS", "text": "Fall on your knees", "label": "Chorus" }
              ],
              "origin": "DESKTOP"
            }
          ],
          "announcements": [ { "id": "ann-1", "title": "Carols", "body": "Tonight at six" } ],
          "setlists": [
            {
              "id": "set-1",
              "name": "Morning",
              "entries": [
                { "type": "SONG", "reference": "song-1", "title": "O Holy Night" },
                { "type": "BIBLE", "reference": "Luke:2:1-14" }
              ]
            }
          ],
          "assets": [ { "id": "bg-1", "mime": "image/png", "base64": "iVBORw0KGgo=" } ],
          "signature": "from a newer app"
        }
    """.trimIndent()

    private fun decode(text: String): CpsetDocument = json.decodeFromString(CpsetDocument.serializer(), text)

    @Test
    fun `a shared set decodes everything it carries`() {
        val document = decode(sample)

        assertEquals(CPSET_FORMAT, document.format)
        assertEquals(CPSET_VERSION, document.version)
        assertEquals(1765700000000L, document.exportedAt)
        assertEquals("2.4.0", document.appVersion)
        assertEquals("Christmas Sunday", document.name)

        val song = document.songs.single()
        assertEquals("42 O Holy Night", song.displayTitle)
        assertEquals("Adolphe Adam", song.author)
        assertEquals(ContentOrigin.DESKTOP, song.origin)
        assertEquals(listOf(SectionType.VERSE, SectionType.CHORUS), song.sections.map { it.type })
        assertEquals("Chorus", song.sections[1].label)

        assertEquals("Tonight at six", document.announcements.single().body)

        val setlist = document.setlists.single()
        assertEquals("Morning", setlist.name)
        assertEquals(listOf(SetlistEntryType.SONG, SetlistEntryType.BIBLE), setlist.entries.map { it.type })
        assertEquals("Luke:2:1-14", setlist.entries[1].reference)

        assertEquals(CpsetAsset("bg-1", "image/png", "iVBORw0KGgo="), document.assets.single())
    }

    @Test
    fun `the item count is songs announcements and setlists but not assets`() {
        val document = decode(sample)

        assertEquals(3, document.itemCount)
        assertFalse(document.isEmpty)
    }

    @Test
    fun `a document with only assets has nothing to import`() {
        val document = CpsetDocument(assets = listOf(CpsetAsset("bg", "image/png", "")))

        assertEquals(0, document.itemCount)
        assertTrue(document.isEmpty)
    }

    @Test
    fun `a document survives being written and read back`() {
        val original = decode(sample)

        assertEquals(original, decode(json.encodeToString(CpsetDocument.serializer(), original)))
    }

    @Test
    fun `a new document is stamped as ours at the current version with the cpset extension`() {
        val document = CpsetDocument(name = "Hymns")

        assertEquals("churchpresenter.set", document.format)
        assertEquals(CPSET_VERSION, document.version)
        assertEquals("cpset", CPSET_EXTENSION)
        assertTrue(document.isEmpty)
    }

    @Test
    fun `a file written by a newer app keeps its version so it can be refused`() {
        val document = decode("""{ "format": "churchpresenter.set", "version": 2, "songs": [ { "id": "s" } ] }""")

        assertTrue(document.version > CPSET_VERSION)
        assertEquals(1, document.itemCount)
    }

    @Test
    fun `a file without a format marker reads as ours`() {
        // Documents current behaviour: the format marker defaults to ours, so a stray JSON file
        // with no "format" key passes the WRONG_FORMAT check and is judged on its contents alone.
        assertEquals(CPSET_FORMAT, decode("""{ "name": "someone else's" }""").format)
    }

    @Test
    fun `a read result carries the document or the reason with its detail`() {
        val document = decode(sample)
        val results: List<CpsetReadResult> = listOf(
            CpsetReadResult.Success(document),
            CpsetReadResult.Failure(CpsetError.TOO_NEW, "2"),
            CpsetReadResult.Failure(CpsetError.EMPTY),
        )

        val described = results.map { result ->
            when (result) {
                is CpsetReadResult.Success -> "ok ${result.document.name}"
                is CpsetReadResult.Failure -> "${result.error} ${result.detail}"
            }
        }

        assertEquals(listOf("ok Christmas Sunday", "TOO_NEW 2", "EMPTY null"), described)
    }

    @Test
    fun `every reason a file can be refused is distinct`() {
        assertEquals(
            listOf(CpsetError.UNREADABLE, CpsetError.WRONG_FORMAT, CpsetError.TOO_NEW, CpsetError.EMPTY),
            CpsetError.entries,
        )
        assertEquals(listOf(ConflictResolution.KEEP_MINE, ConflictResolution.REPLACE), ConflictResolution.entries)
    }

    // ── The import preview ───────────────────────────────────────────────

    @Test
    fun `a preview counts new items and conflicts separately`() {
        val preview = ImportPreview(
            document = CpsetDocument(),
            newSongs = listOf(LocalSong("s1"), LocalSong("s2")),
            conflictingSongs = listOf(LocalSong("s3")),
            newAnnouncements = listOf(LocalAnnouncement("a1")),
            conflictingAnnouncements = listOf(LocalAnnouncement("a2"), LocalAnnouncement("a3")),
            newSetlists = listOf(LocalSetlist("l1")),
        )

        assertEquals(4, preview.newCount)
        assertEquals(3, preview.conflictCount)
        assertFalse(preview.isEmpty)
    }

    @Test
    fun `a preview with only conflicts is not empty`() {
        val preview = ImportPreview(document = CpsetDocument(), conflictingSongs = listOf(LocalSong("s")))

        assertEquals(0, preview.newCount)
        assertFalse(preview.isEmpty)
    }

    @Test
    fun `a preview with nothing new and nothing conflicting is empty`() {
        val preview = ImportPreview(document = CpsetDocument())

        assertTrue(preview.isEmpty)
        assertEquals(0, preview.newCount)
        assertEquals(0, preview.conflictCount)
    }
}
