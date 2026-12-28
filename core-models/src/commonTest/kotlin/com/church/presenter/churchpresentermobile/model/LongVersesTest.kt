package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LongVersesTest {

    private fun words(count: Int) = (1..count).joinToString(" ") { "word$it" }

    @Test
    fun aVerseIsWholeUnlessSomethingSplitsIt() {
        assertEquals(listOf(words(90)), LongVerses.Whole.partsOf(words(90)))
        assertEquals(listOf(words(90)), LongVerses.DesktopPages(0).partsOf(words(90)))
        assertEquals(2, LongVerses.Slides.partsOf(words(90)).size)
    }

    @Test
    fun aVerseWithinTheDesktopsLimitIsOnePage() {
        assertEquals(listOf(words(45)), LongVerses.DesktopPages(45).partsOf(words(45)))
        assertEquals(2, LongVerses.DesktopPages(45).partsOf(words(46)).size)
    }

    @Test
    fun esther89IsAsManyPagesAsTheDesktopMakesIt() {
        // 90 words in the KJV: two pages at the desktop's own default of 45, three at 30.
        assertEquals(2, LongVerses.DesktopPages(45).partsOf(words(90)).size)
        val three = LongVerses.DesktopPages(30).partsOf(words(90))
        assertEquals(3, three.size)
        assertEquals(words(90), three.joinToString(" "))
    }

    @Test
    fun aPageEndsAtTheSpaceNearestAnEqualShareOfTheLength() {
        assertEquals(listOf("aaaaaaaa", "b c d"), desktopVersePages(" aaaaaaaa b c d ", 2))
    }

    @Test
    fun aBracketedPhraseStaysOnOnePage() {
        val pages = desktopVersePages("one two [three four five six] seven", 4)
        assertTrue(pages.any { "[three four five six]" in it }, "$pages")
    }

    @Test
    fun aVerseThatIsAllOneBracketHasNowhereToBreak() {
        assertEquals(listOf("[one two three]"), desktopVersePages("[one two three]", 2))
    }
}
