package com.church.presenter.churchpresentermobile.library

import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.SectionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SongBatchParserTest {

    private fun parse(text: String, fileName: String = "hymns.txt"): List<LocalSong> {
        var next = 0
        return SongBatchParser.parse(text, fileName) { "id${next++}" }
    }

    @Test
    fun `a lone hymn is named by its file like before`() {
        val songs = parse("Amazing grace\nhow sweet\n\nTwas grace", fileName = "Amazing Grace.txt")

        assertEquals(1, songs.size)
        assertEquals("Amazing Grace", songs.single().title)
        assertEquals(2, songs.single().sections.size)
    }

    @Test
    fun `dashes split a file into separate hymns titled by their first line`() {
        val songs = parse(
            """
            12. Amazing Grace
            Amazing grace

            Twas grace
            ---
            Holy Holy Holy
            Holy holy holy
            """.trimIndent(),
        )

        assertEquals(listOf("Amazing Grace", "Holy Holy Holy"), songs.map { it.title })
        assertEquals("12", songs[0].number)
        assertEquals("", songs[1].number)
        assertEquals(2, songs[0].sections.size)
        assertEquals(listOf("id0", "id1"), songs.map { it.id })
    }

    @Test
    fun `a new_song directive splits chordpro hymns that already carry titles`() {
        val songs = parse("{title: One}\nla la\n{new_song}\n{title: Two}\nda da")

        assertEquals(listOf("One", "Two"), songs.map { it.title })
    }

    @Test
    fun `a hymn with no words is dropped rather than imported empty`() {
        val songs = parse("Only a title\n---\nReal Hymn\nwords here")

        assertEquals(listOf("Real Hymn"), songs.map { it.title })
    }

    @Test
    fun `json array of songs keeps sections apart`() {
        val songs = parse(
            """[{"title":"A","number":"3","author":"Me","lyrics":"one\n\ntwo"},
                {"title":"B","verses":["v1","v2","v3"]}]""",
        )

        assertEquals(listOf("A", "B"), songs.map { it.title })
        assertEquals("3", songs[0].number)
        assertEquals("Me", songs[0].author)
        assertEquals(2, songs[0].sections.size)
        assertEquals(3, songs[1].sections.size)
    }

    @Test
    fun `json with explicit sections keeps their types`() {
        val songs = parse(
            """{"songs":[{"title":"C","sections":[
                {"type":"chorus","text":"sing","label":"Refrain"},{"text":"verse"}]}]}""",
        )

        val sections = songs.single().sections
        assertEquals(SectionType.CHORUS, sections[0].type)
        assertEquals("Refrain", sections[0].label)
        assertEquals(SectionType.VERSE, sections[1].type)
    }

    @Test
    fun `json entries without a title or words are skipped and bad json falls back to text`() {
        assertTrue(parse("""[{"title":"x"},{"lyrics":"y"},3]""").isEmpty())
        assertEquals(1, parse("[not json\nwords", fileName = "x.txt").size)
    }

    @Test
    fun `an unreadable document yields nothing`() {
        assertNull(DocxText.read(byteArrayOf(1, 2, 3)))
    }

    @Test
    fun `docx paragraphs become lines with blank ones kept between stanzas`() {
        val xml = """<w:document><w:body>
            <w:p><w:r><w:t>Title &amp; Co</w:t></w:r></w:p>
            <w:p/>
            <w:p><w:pPr/><w:r><w:t>line</w:t></w:r><w:r><w:br/><w:t>two</w:t></w:r></w:p>
            </w:body></w:document>"""
        val bytes = StoredZip.write(listOf("word/document.xml" to xml.encodeToByteArray()))

        assertEquals("Title & Co\n\nline\ntwo", DocxText.read(bytes))
    }

    @Test
    fun `a zip with no document yields nothing`() {
        assertNull(DocxText.read(StoredZip.write(listOf("other.xml" to byteArrayOf(1)))))
    }

    @Test
    fun `a first line that is too long or alone is not taken as a title`() {
        val long = "x".repeat(100)
        val songs = parse("$long\nwords\n---\n{title: Kept}\nla\n---\nlonely")

        assertEquals(listOf("Kept"), songs.map { it.title }.filter { it == "Kept" })
        assertEquals(1, songs.count { it.title == "Kept" })
    }

    @Test
    fun `json that is not a song list yields nothing`() {
        assertTrue(parse("""{"songs":"none"}""").isEmpty())
        assertTrue(parse("""[1,2]""").isEmpty())
        assertTrue(parse("""{"songs":3}""").isEmpty())
    }

    @Test
    fun `json sections may be plain strings with unknown or missing types`() {
        val songs = parse(
            """[{"name":"S","no":"7","artist":"A","hymnal":"H","copyright":"C","sections":[
                "plain stanza",{"type":"zzz","text":"odd"},{"type":"bridge"},{"text":"  "}]}]""",
        )

        val song = songs.single()
        assertEquals("7", song.number)
        assertEquals("H", song.bookName)
        assertEquals("C", song.copyright)
        assertEquals(listOf("plain stanza", "odd"), song.sections.map { it.text })
        assertEquals(SectionType.VERSE, song.sections[1].type)
    }

    @Test
    fun `json words may come under text or words`() {
        assertEquals(1, parse("""[{"title":"T","text":"a"}]""").size)
        assertEquals(1, parse("""[{"title":"T","words":"a"}]""").size)
        assertTrue(parse("""[{"title":"T","verses":[null,"  "]}]""").isEmpty())
    }
}
