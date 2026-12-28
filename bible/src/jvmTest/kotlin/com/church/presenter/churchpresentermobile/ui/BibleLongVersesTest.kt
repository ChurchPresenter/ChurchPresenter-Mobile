package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.LongVerses
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Verses too long for one slide, drawn as the two halves that go up, and moving between chapters. */
@OptIn(ExperimentalTestApi::class)
class BibleLongVersesTest {

    private val first = "Then the king gathered the people together and spoke to them at great length " +
        "about the house that was to be built upon the hill."
    private val second = "And all the people answered with one voice that they would bring of their " +
        "gold and their silver until the work was finished."
    private val long = BibleVerse(verse = 1, text = "$first $second")
    private val short = BibleVerse(verse = 2, text = "And it was so")

    private fun ComposeUiTest.showVerses(
        verses: List<BibleVerse> = listOf(long, short),
        split: LongVerses = LongVerses.Slides,
        projected: Int? = null,
        half: Int? = null,
        selected: Set<Int> = setOfNotNull(projected),
        chosen: Pair<Int, Int>? = null,
        picksSeveral: Boolean = false,
        isLoading: Boolean = false,
        onToggle: (Int) -> Unit = {},
        onHalf: (Int, Int) -> Unit = { _, _ -> },
    ) = showScreen {
        BibleVersesPane(
            book = genesis,
            selectedChapter = 1,
            verses = verses,
            isProjecting = projected != null,
            selectedVerseIndices = selected,
            projectedVerseIndex = projected,
            onChapterSelect = {},
            onVerseToggleSelection = onToggle,
            onToggleProjecting = {},
            onAddToSchedule = {},
            isLoading = isLoading,
            longVerses = split,
            projectedHalf = half,
            chosenHalf = chosen,
            isMultiSelectMode = picksSeveral,
            onVerseHalfTap = onHalf,
        )
    }

    @Test
    fun onlyALongVerseIsDrawnAsTwoHalves() = runComposeUiTest {
        showVerses()

        assertTrue(exists(UiTags.bibleVerseHalf(0, 0)) && exists(UiTags.bibleVerseHalf(0, 1)))
        assertFalse(exists(UiTags.bibleVerseHalf(1, 0)))
        assertTrue(isShowing(first) && isShowing(second))
    }

    @Test
    fun aDesktopThatDoesNotSplitGetsTheVerseWhole() = runComposeUiTest {
        showVerses(split = LongVerses.Whole)

        assertFalse(exists(UiTags.bibleVerseHalf(0, 0)))
        assertTrue(isShowing("$first $second"))
    }

    @Test
    fun eachHalfReportsItselfAndAShortVerseItsIndex() = runComposeUiTest {
        val halves = mutableListOf<Pair<Int, Int>>()
        val toggled = mutableListOf<Int>()
        showVerses(onToggle = { toggled += it }, onHalf = { index, half -> halves += index to half })

        click(UiTags.bibleVerseHalf(0, 1))
        click(UiTags.bibleVerseHalf(0, 0))
        click(UiTags.bibleVerse(1))

        assertEquals(listOf(0 to 1, 0 to 0), halves)
        assertEquals(listOf(1), toggled)
    }

    @Test
    fun onlyTheHalfOnScreenIsMarked() = runComposeUiTest {
        showVerses(projected = 0, half = 1)

        tagged(UiTags.bibleVerseHalf(0, 1)).assertIsSelected()
        tagged(UiTags.bibleVerseHalf(0, 0)).assertIsNotSelected()
    }

    @Test
    fun theHalfChosenToGoUpNextIsMarked() = runComposeUiTest {
        showVerses(selected = setOf(0), chosen = 0 to 1)

        tagged(UiTags.bibleVerseHalf(0, 1)).assertIsSelected()
        tagged(UiTags.bibleVerseHalf(0, 0)).assertIsNotSelected()
    }

    @Test
    fun aLongVerseAmongSeveralIsPickedWhole() = runComposeUiTest {
        showVerses(selected = setOf(0, 1), chosen = 0 to 1, picksSeveral = true)

        tagged(UiTags.bibleVerse(0)).assertIsSelected()
        tagged(UiTags.bibleVerseHalf(0, 1)).assertIsNotSelected()
    }

    @Test
    fun aChapterStillLoadingIsNotCalledEmpty() = runComposeUiTest {
        mainClock.autoAdvance = false
        showVerses(verses = emptyList(), isLoading = true)
        mainClock.advanceTimeBy(100)

        assertFalse(exists(UiTags.BIBLE_NO_VERSES))
    }

    @Test
    fun aChapterOpenedFromElsewhereIsFollowedWithoutAskingForAnother() = runComposeUiTest {
        var chapter by mutableStateOf(1)
        val asked = mutableListOf<Int>()
        showScreen {
            BibleVersesPane(
                book = genesis,
                selectedChapter = chapter,
                verses = chapterOne,
                isProjecting = false,
                selectedVerseIndices = emptySet(),
                projectedVerseIndex = null,
                onChapterSelect = { asked += it },
                onVerseToggleSelection = {},
                onToggleProjecting = {},
                onAddToSchedule = {},
            )
        }
        chapter = 3
        waitForIdle()

        assertTrue(exists(UiTags.bibleVerse(0)), "chapter three is the page on show")
        assertEquals(emptyList(), asked)
    }

    @Test
    fun aVerseTheDesktopShowsInThreePagesHasThreeParts() = runComposeUiTest {
        val tapped = mutableListOf<Pair<Int, Int>>()
        showVerses(
            split = LongVerses.DesktopPages(words = 20),
            projected = 0,
            chosen = 0 to 2,
            onHalf = { index, part -> tapped += index to part },
        )

        // Nothing on this device says which page is up, so it is the one that was sent.
        tagged(UiTags.bibleVerseHalf(0, 2)).assertIsSelected()
        tagged(UiTags.bibleVerseHalf(0, 0)).assertIsNotSelected()
        click(UiTags.bibleVerseHalf(0, 1))
        assertEquals(listOf(0 to 1), tapped)
    }
}
