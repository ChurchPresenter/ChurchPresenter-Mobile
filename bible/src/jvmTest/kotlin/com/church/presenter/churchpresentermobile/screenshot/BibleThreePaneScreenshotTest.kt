package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.ui.BibleBooksScreen
import com.church.presenter.churchpresentermobile.ui.BibleThreePane
import com.church.presenter.churchpresentermobile.ui.BibleVersesPane
import com.church.presenter.churchpresentermobile.ui.ChaptersGrid
import kotlin.test.Test

/** The tablet's Bible tab: books, chapters and verses side by side, each header over its own pane. */
class BibleThreePaneScreenshotTest {

    @Test
    fun bibleNothingOpen() = tablet("bible-three-pane__nothing-open") { biblePanes(book = null) }

    @Test
    fun bibleWithAChapterOpen() = tablet("bible-three-pane__chapter-open") { biblePanes(book = genesis) }

    @Composable
    private fun biblePanes(book: BibleBook?) {
        BibleThreePane(
            book = book,
            chapter = 1.takeIf { book != null },
            errorBanner = {},
            booksPane = {
                BibleBooksScreen(
                    books = listOf(genesis, BibleBook(name = "Exodus", chapterTotal = 40)),
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onBookSelect = {},
                    modifier = Modifier.fillMaxSize(),
                )
            },
            chaptersPane = { b, columns ->
                ChaptersGrid(
                    book = b,
                    onChapterSelect = {},
                    modifier = Modifier.fillMaxSize(),
                    selectedChapter = 1,
                    columns = columns,
                )
            },
            versesPane = { b, chapter ->
                BibleVersesPane(
                    book = b,
                    selectedChapter = chapter,
                    verses = verses,
                    isProjecting = true,
                    selectedVerseIndices = setOf(2),
                    projectedVerseIndex = 2,
                    onChapterSelect = {},
                    onVerseToggleSelection = {},
                    onToggleProjecting = {},
                    onAddToSchedule = {},
                    modifier = Modifier.fillMaxSize(),
                )
            },
            onMenu = {},
            onSettings = {},
        )
    }

    private fun tablet(name: String, content: @Composable () -> Unit) =
        screenshot(name = name, width = null, surface = TABLET_SURFACE, content = content)

    private val genesis = BibleBook(name = "Genesis", chapterTotal = 50)

    private val verses = listOf(
        BibleVerse(verse = 1, text = "In the beginning God created the heaven and the earth."),
        BibleVerse(
            verse = 2,
            text = "And the earth was without form, and void; and darkness was upon " +
                "the face of the deep.",
        ),
        BibleVerse(verse = 3, text = "And God said, Let there be light: and there was light."),
        BibleVerse(
            verse = 4,
            text = "And God saw the light, that it was good: and God divided the " +
                "light from the darkness.",
        ),
    )
}
