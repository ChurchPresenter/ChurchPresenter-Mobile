package com.church.presenter.churchpresentermobile.ui.standalone

import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The live bar labels a long verse's halves by verse, "9a" and "9b", rather than by slide position,
 * which is what once put "8:8" on the screen for Esther 8:9.
 */
class SectionLabelTest {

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
    fun theLiveBarLabelsBibleSlidesByVerse() {
        assertEquals(listOf("8", "9a", "9b", "10"), deck.slides.indices.map { sectionLabel(deck.slides, it) })
    }

    @Test
    fun theLiveBarLabelsOtherSlidesByPosition() {
        val song = listOf(Slide(body = "one"), Slide(body = "two"))
        assertEquals(listOf("1", "2"), song.indices.map { sectionLabel(song, it) })
    }
}
