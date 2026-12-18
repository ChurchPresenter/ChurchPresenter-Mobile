package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Tests `calendar.json` as the planner writes it and a desktop sends it: every row type comes
 * back as itself under its `type` discriminator, a field a newer desktop adds is ignored, and a
 * field an older file lacks takes its default rather than failing the whole document.
 */
class CalendarWireTest {

    /** The configuration `CalendarRepository` reads and writes the file with. */
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        classDiscriminator = "type"
    }

    private val sample = """
        {
          "version": 1,
          "services": [
            {
              "id": "svc-1",
              "date": "2026-12-20",
              "name": "Christmas Sunday",
              "startTime": "10:30",
              "kind": "special",
              "rows": [
                { "type": "section", "id": "r1", "title": "Worship", "color": "#86EFAC" },
                { "type": "song", "id": "r2", "title": "O Holy Night", "songId": "s-42", "songbook": "Hymns", "number": "42" },
                { "type": "bible", "id": "r3", "title": "Luke 2:1-14", "preview": "In those days", "bookId": 42 },
                { "type": "ministry", "id": "r4", "title": "Choir", "detail": "Two songs" },
                { "type": "preset", "id": "r5", "title": "Welcome loop", "presetId": "p-1", "kind": "pictures" },
                { "type": "ref", "id": "r6", "title": "Blank outputs", "kind": "cue", "subtitle": "All screens" }
              ],
              "plannedSeconds": { "r2": 300 },
              "timing": { "r5": { "startAt": "10:20", "repeats": 0, "atEnd": "next" } },
              "armed": false,
              "seriesId": "advent",
              "updatedAt": "2026-12-14T09:00:00Z",
              "rev": 12,
              "version": 3,
              "editedAt": "2026-12-14T08:59:00Z",
              "deleted": false,
              "addedByANewerDesktop": true
            }
          ],
          "presets": [
            { "id": "p-1", "name": "Welcome loop", "kind": "pictures", "detail": "12 pictures" },
            { "id": "p-2", "name": "Countdown" }
          ]
        }
    """.trimIndent()

    private fun decode(text: String): CalendarDocument = json.decodeFromString(CalendarDocument.serializer(), text)

    @Test
    fun `a service decodes every field the desktop sends`() {
        val service = decode(sample).services.single()

        assertEquals("Christmas Sunday", service.name)
        assertEquals("special", service.kind)
        assertEquals(ServiceKind.SPECIAL, ServiceKind.byId(service.kind))
        assertFalse(service.armed)
        assertEquals("advent", service.seriesId)
        assertEquals("2026-12-14T09:00:00Z", service.updatedAt)
        assertEquals(12L, service.rev)
        assertEquals(3L, service.version)
        assertEquals("2026-12-14T08:59:00Z", service.editedAt)
        assertFalse(service.deleted)
        assertEquals(300, service.plannedSecondsFor("r2"))
        assertEquals(RowTiming(startAt = "10:20", repeats = 0, atEnd = RowEnd.NEXT), service.timingFor("r5"))
    }

    @Test
    fun `each row comes back as its own type with its fields`() {
        val rows = decode(sample).services.single().rows

        val section = assertIs<PlanRow.Section>(rows[0])
        assertEquals("Worship", section.title)
        assertEquals(SectionPalette.GREEN, section.color)

        val song = assertIs<PlanRow.Song>(rows[1])
        assertEquals("O Holy Night", song.title)
        assertEquals("s-42", song.songId)
        assertEquals("Hymns", song.songbook)
        assertEquals("42", song.number)

        val bible = assertIs<PlanRow.Bible>(rows[2])
        assertEquals("Luke 2:1-14", bible.title)
        assertEquals("In those days", bible.preview)
        assertEquals(42, bible.bookId)

        val ministry = assertIs<PlanRow.Ministry>(rows[3])
        assertEquals("Choir", ministry.title)
        assertEquals("Two songs", ministry.detail)

        val preset = assertIs<PlanRow.Preset>(rows[4])
        assertEquals("Welcome loop", preset.title)
        assertEquals("p-1", preset.presetId)

        val ref = assertIs<PlanRow.Ref>(rows[5])
        assertEquals("Blank outputs", ref.title)
        assertEquals("All screens", ref.subtitle)
    }

    @Test
    fun `a rows kind key is its type for planner rows and its own kind for presets and refs`() {
        val keys = decode(sample).services.single().rows.map { it.kindKey }

        assertEquals(
            listOf(RowKind.SECTION, RowKind.SONG, RowKind.BIBLE, RowKind.MINISTRY, RowKind.PICTURES, RowKind.CUE),
            keys,
        )
    }

    @Test
    fun `a preset or ref without a kind is drawn as a preset or as other`() {
        assertEquals(RowKind.PRESET, PlanRow.Preset("r", "Loop", presetId = "p").kindKey)
        assertEquals(RowKind.OTHER, PlanRow.Ref("r", "Something").kindKey)
    }

    @Test
    fun `the desktops presets decode with a default kind and detail`() {
        val presets = decode(sample).presets

        assertEquals(PresetSummary("p-1", "Welcome loop", RowKind.PICTURES, "12 pictures"), presets[0])
        assertEquals(RowKind.PRESET, presets[1].kind)
        assertEquals("", presets[1].detail)
    }

    @Test
    fun `a service written by an older app takes the defaults for what it lacks`() {
        val document = decode(
            """{ "services": [ { "id": "a", "date": "2026-12-20", "name": "Sunday", "startTime": "10:00" } ] }""",
        )
        val service = document.services.single()

        assertEquals(CURRENT_CALENDAR_VERSION, document.version)
        assertEquals(emptyList(), document.presets)
        assertEquals(ServiceKind.SUNDAY.id, service.kind)
        assertTrue(service.armed)
        assertEquals("", service.seriesId)
        assertEquals("", service.updatedAt)
        assertEquals("", service.editedAt)
        assertFalse(service.deleted)
        assertEquals(emptyList(), service.rows)
    }

    @Test
    fun `a section without a color is drawn in the default sky`() {
        val section = assertIs<PlanRow.Section>(
            json.decodeFromString(PlanRow.serializer(), """{ "type": "section", "id": "s", "title": "Word" }"""),
        )

        assertEquals(SectionPalette.SKY, section.color)
        assertEquals(SectionPalette.DEFAULT, section.color)
    }

    @Test
    fun `a document survives being written and read back`() {
        val original = decode(sample).copy(
            templates = listOf(
                SavedTemplate(
                    id = "t1",
                    name = "Sunday morning",
                    startTime = "10:00",
                    kind = ServiceKind.MIDWEEK.id,
                    rows = listOf(PlanRow.Song("r1", "Opening")),
                    plannedSeconds = mapOf("r1" to 240),
                    timing = mapOf("r1" to RowTiming(followsPrevious = true)),
                ),
            ),
        )

        val reread = decode(json.encodeToString(CalendarDocument.serializer(), original))

        assertEquals(original, reread)
        val template = reread.templates.single()
        assertEquals(ServiceKind.MIDWEEK.id, template.kind)
        assertEquals(listOf("r1"), template.rows.map { it.id })
        assertEquals(240, template.plannedSeconds["r1"])
        assertTrue(template.timing.getValue("r1").followsPrevious)
    }

    @Test
    fun `the empty document is a fresh calendar`() {
        assertEquals(CalendarDocument(), CalendarDocument.EMPTY)
        assertTrue(CalendarDocument.EMPTY.services.isEmpty())
        assertEquals(CURRENT_CALENDAR_VERSION, CalendarDocument.EMPTY.version)
    }

    @Test
    fun `a service kind is found by its id and falls back to sunday`() {
        assertEquals(ServiceKind.MIDWEEK, ServiceKind.byId("midweek"))
        assertEquals(ServiceKind.SPECIAL, ServiceKind.byId("special"))
        assertEquals(ServiceKind.SUNDAY, ServiceKind.byId("sunday"))
        assertEquals(ServiceKind.SUNDAY, ServiceKind.byId("conference"))
        assertEquals(ServiceKind.SUNDAY, ServiceKind.byId(""))
    }

    @Test
    fun `each service kind has its own color`() {
        val colors = ServiceKind.entries.map { it.colorHex }

        assertEquals(colors.size, colors.toSet().size)
        assertTrue(colors.all { it.matches(Regex("#[0-9A-F]{6}")) })
    }

    @Test
    fun `the section palette offers six distinct colors starting with the default`() {
        assertEquals(6, SectionPalette.ALL.toSet().size)
        assertEquals(SectionPalette.DEFAULT, SectionPalette.ALL.first())
        assertTrue(SectionPalette.ALL.all { it.matches(Regex("#[0-9A-F]{6}")) })
    }

    @Test
    fun `a timing with only a follow flag still starts without a cue`() {
        val timing = RowTiming(followsPrevious = true)

        assertFalse(timing.startsOnItsOwn())
        assertTrue(timing.startsWithoutCue())
        assertTrue(RowTiming(startAt = "09:00").startsWithoutCue())
        assertEquals(RowEnd.HOLD, timing.atEnd)
        assertEquals(1, timing.repeats)
    }
}
