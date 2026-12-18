package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Tests [splitToFit]: a song whose import put a whole file into one section is cut into
 * sections the editor can open and save, keeping stanzas whole wherever they fit.
 */
class SectionSplitTest {

    @Test
    fun textThatFitsComesBackAsOnePiece() {
        assertEquals(listOf("Amazing grace"), splitToFit("  Amazing grace \n", limit = 20))
    }

    @Test
    fun blankTextComesBackAsNoPieces() {
        assertEquals(emptyList(), splitToFit(" \n\n ", limit = 5))
    }

    @Test
    fun aCutPrefersTheLastBlankLineThatFits() {
        val text = "one two\nthree\n\nfour five"
        assertEquals(listOf("one two\nthree", "four five"), splitToFit(text, limit = 16))
    }

    @Test
    fun withoutABlankLineACutFallsBackToALineBreak() {
        assertEquals(listOf("one two", "three four"), splitToFit("one two\nthree four", limit = 12))
    }

    @Test
    fun withoutALineBreakACutFallsBackToASpace() {
        assertEquals(listOf("one two", "three"), splitToFit("one two three", limit = 9))
    }

    @Test
    fun aRunWithNowhereToBreakIsCutAtTheLimit() {
        assertEquals(listOf("abcd", "efgh", "ij"), splitToFit("abcdefghij", limit = 4))
    }

    @Test
    fun everyPieceIsWithinTheLimitAndNoneIsEmpty() {
        val text = (1..40).joinToString("\n\n") { "line $it of the song" }
        val pieces = splitToFit(text, limit = 50)

        assertTrue(pieces.all { it.isNotEmpty() && it.length <= 50 })
        assertEquals(text.replace(Regex("\\s+"), ""), pieces.joinToString("").replace(Regex("\\s+"), ""))
    }

    @Test
    fun aLimitThatIsNotPositiveIsRefused() {
        assertFailsWith<IllegalArgumentException> { splitToFit("abc", limit = 0) }
    }

    @Test
    fun byDefaultEveryPieceIsShortEnoughToSave() {
        val stanza = "Amazing grace how sweet the sound\n".repeat(40)
        val text = List(4) { stanza }.joinToString("\n")

        val pieces = splitToFit(text)

        assertTrue(text.length > LibraryValidation.MAX_SECTION_CHARS)
        assertTrue(pieces.size > 1)
        assertTrue(pieces.all { it.length <= LibraryValidation.MAX_SECTION_CHARS })
        assertEquals(listOf("short"), splitToFit("short"))
    }
}
