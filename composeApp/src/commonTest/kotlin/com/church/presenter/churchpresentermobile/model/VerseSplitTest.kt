package com.church.presenter.churchpresentermobile.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VerseSplitTest {

    @Test
    fun aShortVerseStaysOnOneSlide() {
        assertEquals(listOf("Jesus wept."), splitVerse("Jesus wept."))
        assertEquals(listOf("abcd"), splitVerse("abcd", limit = 4))
    }

    @Test
    fun aLongVerseIsCutAtTheSentenceMarkNearestTheMiddle() {
        assertEquals(
            listOf("one two three four;", "five, six seven eight"),
            splitVerse("one two three four; five, six seven eight", limit = 10),
        )
    }

    @Test
    fun aCommaIsUsedWhenNoSentenceEndsNearTheMiddle() {
        assertEquals(
            listOf("no. two three four five,", "six seven eight nine ten"),
            splitVerse("no. two three four five, six seven eight nine ten", limit = 10),
        )
    }

    @Test
    fun wordsAreKeptWholeWhenThereIsNoPunctuation() {
        assertEquals(listOf("alpha bravo", "charlie delta"), splitVerse("alpha bravo charlie delta", limit = 10))
    }

    @Test
    fun unspacedTextIsCutAfterItsOwnPunctuationOrInTheMiddle() {
        assertEquals(listOf("一二三四。", "五六七八"), splitVerse("一二三四。五六七八", limit = 4))
        assertEquals(listOf("一二三", "四五六"), splitVerse("一二三四五六", limit = 4))
    }

    @Test
    fun aLongVerseTakesTwoNumberedSlidesAndTheNextVerseFollows() {
        val long = "word ".repeat(30) + "end; " + "more ".repeat(30)
        val deck = SlideDeckBuilder.fromBibleChapter(
            BibleBook(name = "Esther"),
            8,
            listOf(BibleVerse(verse = 9, text = long), BibleVerse(verse = 10, text = "x")),
        )

        assertEquals(listOf("Esther 8:9 (1/2)", "Esther 8:9 (2/2)", "Esther 8:10"), deck.slides.map { it.reference })
        assertEquals(listOf(0, 1, 2), deck.slides.map { it.index })
        assertEquals(listOf(3, 3, 3), deck.slides.map { it.total })
        assertEquals(listOf(9, 9, 10), deck.slides.map { it.verseCredit?.verse })
        assertEquals(0, deck.slideOfVerse(9))
        assertEquals(2, deck.slideOfVerse(10))
        assertNull(deck.slideOfVerse(11))
    }
}
