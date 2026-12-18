package com.church.presenter.churchpresentermobile.bibleimport

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the convert screen shows about a Bible before it is written: its size and a preview verse. */
class SourceBibleTest {

    private fun bible(vararg books: SourceBook) = SourceBible("Test", "", "ENG", books.toList())

    private val genesis = SourceBook(
        1,
        "Genesis",
        listOf(SourceChapter(1, listOf(SourceVerse(1, "In the beginning"), SourceVerse(2, "And the earth")))),
    )
    private val john = SourceBook(
        43,
        "John",
        listOf(SourceChapter(3, listOf(SourceVerse(16, "For God so loved the world")))),
    )

    @Test
    fun `a Bible counts its verses across books and chapters`() {
        val bible = bible(genesis, john)
        assertEquals(3, bible.verseCount)
        assertTrue(bible.hasVerses)
    }

    @Test
    fun `a Bible of empty books has no verses and no preview`() {
        val bible = bible(SourceBook(1, "Genesis", listOf(SourceChapter(1, emptyList()))))
        assertFalse(bible.hasVerses)
        assertNull(bible.previewVerse())
        assertNull(bible().previewVerse())
    }

    @Test
    fun `the preview is John 3 16 when the Bible has it`() {
        assertEquals("John 3:16" to "For God so loved the world", bible(genesis, john).previewVerse())
    }

    @Test
    fun `without John 3 16 the preview is the first verse of the first book`() {
        val johnWithoutIt = SourceBook(
            43,
            "John",
            listOf(SourceChapter(1, listOf(SourceVerse(1, "In the beginning was the Word")))),
        )
        assertEquals("Genesis 1:1" to "In the beginning", bible(genesis, johnWithoutIt).previewVerse())
    }

    @Test
    fun `the optional details default to empty`() {
        val bible = bible(genesis)
        assertEquals("", bible.title)
        assertEquals("", bible.identifier)
        assertEquals("", bible.rights)
        assertEquals("", bible.source)
    }
}
