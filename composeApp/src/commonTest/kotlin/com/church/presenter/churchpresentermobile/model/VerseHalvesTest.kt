package com.church.presenter.churchpresentermobile.model

import com.church.presenter.churchpresentermobile.ui.standalone.sectionLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * A long verse shown as two slides: finding each half, telling which half is on screen, and
 * labelling the live bar by verse — "9a", "9b" — rather than by slide position, which is what
 * once put "8:8" on the screen for Esther 8:9.
 */
class VerseHalvesTest {

    private val long = "word ".repeat(30) + "end; " + "more ".repeat(30)

    /** Esther 8: verse 8 short, verse 9 in two halves, verse 10 short. */
    private val deck = SlideDeckBuilder.fromBibleChapter(
        BibleBook(name = "Esther"),
        8,
        listOf(
            BibleVerse(verse = 8, text = "short"),
            BibleVerse(verse = 9, text = long),
            BibleVerse(verse = 10, text = "short"),
        ),
    )

    @Test
    fun eachHalfOfALongVerseHasItsOwnSlide() {
        assertEquals(1, deck.slideOfVerse(9, part = 0))
        assertEquals(2, deck.slideOfVerse(9, part = 1))
    }

    @Test
    fun aHalfAShortVerseDoesNotHaveFallsBackToItsSlide() {
        assertEquals(0, deck.slideOfVerse(8, part = 1))
        assertEquals(3, deck.slideOfVerse(10, part = 1))
    }

    @Test
    fun aVerseTheDeckDoesNotHoldHasNoSlide() {
        assertNull(deck.slideOfVerse(11, part = 0))
    }

    @Test
    fun theSlideOnScreenSaysWhichHalfItIs() {
        assertEquals(0, deck.verseHalfAt(0))
        assertEquals(0, deck.verseHalfAt(1))
        assertEquals(1, deck.verseHalfAt(2))
        assertEquals(0, deck.verseHalfAt(3))
        assertNull(deck.verseHalfAt(9))
    }

    @Test
    fun aSlideThatIsNoVerseHasNoHalf() {
        val song = SlideDeck(slides = listOf(Slide(body = "Amazing grace")))
        assertNull(song.verseHalfAt(0))
    }

    @Test
    fun theLiveBarLabelsBibleSlidesByVerse() {
        assertEquals(listOf("8", "9a", "9b", "10"), deck.slides.indices.map { sectionLabel(deck.slides, it) })
    }

    @Test
    fun theLiveBarLabelsOtherSlidesByPosition() {
        val song = listOf(Slide(body = "one"), Slide(body = "two"))
        assertEquals(listOf("1", "2"), song.indices.map { sectionLabel(song, it) })
    }
}
