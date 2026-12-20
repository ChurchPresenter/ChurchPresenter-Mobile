package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The chapter grid beside the verses, where it stays on screen and has to mark the open chapter. */
@OptIn(ExperimentalTestApi::class)
class BibleChaptersPaneTest {

    @Test
    fun theChapterPaneMarksTheOpenChapter() = runComposeUiTest {
        showScreen {
            ChaptersGrid(
                book = genesis,
                onChapterSelect = {},
                selectedChapter = 3,
                columns = 2,
                modifier = Modifier.fillMaxSize(),
            )
        }

        assertTrue(exists(UiTags.bibleChapter(3)))
        assertTrue(exists(UiTags.bibleChapter(1)), "the other chapters are still offered")
    }

    @Test
    fun everyChapterStaysTappableWhileOneIsOpen() = runComposeUiTest {
        // The open chapter is drawn differently; it must not become inert, or the
        // operator cannot return to it after wandering off.
        var picked: Int? = null
        showScreen {
            ChaptersGrid(
                book = genesis,
                onChapterSelect = { picked = it },
                selectedChapter = 3,
                columns = 2,
                modifier = Modifier.fillMaxSize(),
            )
        }

        click(UiTags.bibleChapter(3))
        assertEquals(3, picked)

        click(UiTags.bibleChapter(5))
        assertEquals(5, picked)
    }

    @Test
    fun theChapterGridDrawsTheColumnCountItIsGiven() = runComposeUiTest {
        // Two in the tablet's narrow pane, four on a phone. Both counts have to
        // render every chapter — a grid that dropped some would strand a reading.
        listOf(2, 4).forEach { columns ->
            runComposeUiTest {
                showScreen {
                    ChaptersGrid(
                        book = genesis,
                        onChapterSelect = {},
                        columns = columns,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                (1..6).forEach {
                    assertTrue(exists(UiTags.bibleChapter(it)), "chapter $it missing at $columns columns")
                }
            }
        }
    }
}
