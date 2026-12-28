package com.church.presenter.churchpresentermobile.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.LongVerses
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.DesktopRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The books, chapters and verses while what they show changes under the operator. */
@OptIn(ExperimentalTestApi::class)
class BibleScreensChangingTest {

    private val long = BibleVerse(
        verse = 1,
        text = "Then the king gathered the people together and spoke to them at great length " +
            "about the house that was to be built upon the hill. And all the people answered with one " +
            "voice that they would bring of their gold and their silver until the work was finished.",
    )
    private val short = BibleVerse(verse = 2, text = "And it was so")

    @Test
    fun theMarkFollowsTheVerseOnScreenThroughAChangeOfTheme() = runComposeUiTest {
        var live by mutableStateOf<Int?>(0)
        var selected by mutableStateOf(setOf(0))
        var projecting by mutableStateOf(true)
        var theme by mutableStateOf(ThemeMode.DARK)
        var pending by mutableStateOf(emptySet<DesktopRequest>())
        setContent {
            AppTheme(themeMode = theme) {
                BibleDetailScreen(
                    book = genesis,
                    selectedChapter = 1,
                    verses = listOf(long, short),
                    isProjecting = projecting,
                    selectedVerseIndices = selected,
                    projectedVerseIndex = live,
                    onChapterSelect = {},
                    onVerseToggleSelection = {
                        selected = setOf(it)
                        live = it
                    },
                    onToggleProjecting = { projecting = false },
                    onAddToSchedule = {},
                    pendingRequests = pending,
                )
            }
        }
        tagged(UiTags.bibleVerse(0)).assertIsSelected()

        click(UiTags.bibleVerse(1))
        theme = ThemeMode.LIGHT
        waitForIdle()
        tagged(UiTags.bibleVerse(0)).assertIsNotSelected()
        tagged(UiTags.bibleVerse(1)).assertIsSelected()

        click(UiTags.FAB_HOLD)
        click(UiTags.FAB_CLEAR_DISPLAY)
        click(UiTags.FAB_SELECT)
        tagged(UiTags.bibleVerse(1)).assertIsSelected()

        pending = setOf(DesktopRequest.SCHEDULE)
        waitForIdle()
        pending = emptySet()
        click(UiTags.FAB_CAST)
        awaitThat { !exists(UiTags.FAB_HOLD) }
    }

    @Test
    fun leavingAChapterBringsTheGridBack() = runComposeUiTest {
        var chapter by mutableStateOf<Int?>(null)
        showScreen {
            BibleDetailScreen(
                book = genesis,
                selectedChapter = chapter,
                verses = listOf(short),
                isProjecting = false,
                selectedVerseIndices = emptySet(),
                projectedVerseIndex = null,
                onChapterSelect = { chapter = it },
                onVerseToggleSelection = {},
                onToggleProjecting = {},
                onAddToSchedule = {},
            )
        }
        click(UiTags.bibleChapter(2))
        awaitThat { exists(UiTags.bibleVerse(0)) }
        assertFalse(exists(UiTags.BIBLE_CHAPTERS_GRID))

        chapter = null
        awaitThat { exists(UiTags.BIBLE_CHAPTERS_GRID) }
    }

    @Test
    fun swipingAsksForTheNextChapterOnce() = runComposeUiTest {
        var chapter by mutableStateOf(1)
        var loading by mutableStateOf(false)
        val asked = mutableListOf<Int>()
        showScreen {
            BibleVersesPane(
                // A desktop that does not say how many chapters a book has.
                book = BibleBook(name = "Genesis"),
                selectedChapter = chapter,
                verses = if (loading) emptyList() else listOf(short),
                isProjecting = false,
                selectedVerseIndices = emptySet(),
                projectedVerseIndex = null,
                onChapterSelect = {
                    asked += it
                    chapter = it
                    loading = true
                },
                onVerseToggleSelection = {},
                onToggleProjecting = {},
                onAddToSchedule = {},
                isLoading = loading,
            )
        }
        assertTrue(exists(UiTags.bibleVerse(0)))

        onRoot().performTouchInput { swipeLeft() }

        awaitThat { asked == listOf(2) }
        assertFalse(exists(UiTags.bibleVerse(0)), "the last chapter's words are not the next one's")
        loading = false
        awaitThat { exists(UiTags.bibleVerse(0)) }
        assertEquals(listOf(2), asked)
    }

    @Test
    fun aHalfTappedWhereNobodyTellsThemApartTogglesTheVerse() = runComposeUiTest {
        val toggled = mutableListOf<Int>()
        var splits by mutableStateOf(true)
        var half by mutableStateOf<Int?>(0)
        var multi by mutableStateOf(false)
        showScreen {
            BibleVersesPane(
                book = genesis,
                selectedChapter = 1,
                verses = listOf(long, short),
                isProjecting = true,
                selectedVerseIndices = setOf(0),
                projectedVerseIndex = 0,
                onChapterSelect = {},
                onVerseToggleSelection = { toggled += it },
                onToggleProjecting = {},
                onAddToSchedule = {},
                isMultiSelectMode = multi,
                longVerses = if (splits) LongVerses.Slides else LongVerses.Whole,
                projectedHalf = half,
            )
        }
        click(UiTags.bibleVerseHalf(0, 1))
        assertEquals(listOf(0), toggled)

        half = 1
        waitForIdle()
        tagged(UiTags.bibleVerseHalf(0, 1)).assertIsSelected()
        half = null
        waitForIdle()
        tagged(UiTags.bibleVerseHalf(0, 0)).assertIsSelected()

        multi = true
        awaitThat { exists(UiTags.BIBLE_MULTI_SELECT_COUNT) }

        splits = false
        awaitThat { !exists(UiTags.bibleVerseHalf(0, 0)) }
        click(UiTags.bibleVerse(0))
        assertEquals(listOf(0, 0), toggled)
    }

    @Test
    fun anOpenChapterReportsToWhoeverIsListeningNow() = runComposeUiTest {
        var listener by mutableStateOf("before")
        var theme by mutableStateOf(ThemeMode.DARK)
        var live by mutableStateOf<Int?>(null)
        var verses by mutableStateOf(listOf(long, short))
        val told = mutableListOf<String>()
        setContent {
            AppTheme(themeMode = theme) {
                val name = listener
                BibleVersesPane(
                    book = genesis,
                    selectedChapter = 1,
                    verses = verses,
                    isProjecting = live != null,
                    selectedVerseIndices = setOfNotNull(live),
                    projectedVerseIndex = live,
                    onChapterSelect = { told += "$name chapter $it" },
                    onVerseToggleSelection = { told += "$name verse $it" },
                    onToggleProjecting = { told += "$name cast" },
                    onAddToSchedule = { told += "$name add" },
                    longVerses = LongVerses.Slides,
                    onVerseHalfTap = { index, half -> told += "$name half $index/$half" },
                )
            }
        }
        live = 1
        theme = ThemeMode.LIGHT
        listener = "after"
        waitForIdle()
        tagged(UiTags.bibleVerse(1)).assertIsSelected()

        click(UiTags.bibleVerseHalf(0, 1))
        click(UiTags.bibleVerse(1))
        click(UiTags.FAB_CAST)
        click(UiTags.FAB_ADD_TO_SCHEDULE)
        assertEquals(listOf("after half 0/1", "after verse 1", "after cast", "after add"), told)

        live = 0
        waitForIdle()
        tagged(UiTags.bibleVerseHalf(0, 0)).assertIsSelected()
        verses = emptyList()
        awaitThat { exists(UiTags.BIBLE_NO_VERSES) }
        theme = ThemeMode.DARK
        verses = listOf(short)
        awaitThat { exists(UiTags.bibleVerse(0)) && !exists(UiTags.BIBLE_NO_VERSES) }
    }

    @Test
    fun theGridRedrawsForAnotherBookAndAnotherOpenChapter() = runComposeUiTest {
        var book by mutableStateOf(BibleBook(name = "Ruth", chapterTotal = 4))
        var open by mutableStateOf<Int?>(1)
        var theme by mutableStateOf(ThemeMode.DARK)
        var listener by mutableStateOf("before")
        val picked = mutableListOf<String>()
        setContent {
            AppTheme(themeMode = theme) {
                val name = listener
                ChaptersGrid(book = book, onChapterSelect = { picked += "$name $it" }, selectedChapter = open)
            }
        }
        assertFalse(exists(UiTags.bibleChapter(5)))

        book = BibleBook(name = "Joel", chapterTotal = 6)
        open = 2
        theme = ThemeMode.LIGHT
        listener = "after"
        awaitThat { exists(UiTags.bibleChapter(6)) }

        click(UiTags.bibleChapter(5))
        assertEquals(listOf("after 5"), picked)
    }

    @Test
    fun theBookListFollowsTheTranslationAndTheTheme() = runComposeUiTest {
        var books by mutableStateOf(emptyList<BibleBook>())
        var theme by mutableStateOf(ThemeMode.DARK)
        var listener by mutableStateOf("before")
        val picked = mutableListOf<String>()
        setContent {
            AppTheme(themeMode = theme) {
                val name = listener
                BibleBooksScreen(
                    books = books,
                    searchQuery = "",
                    onSearchQueryChange = {},
                    onBookSelect = { picked += "$name ${it.displayName}" },
                )
            }
        }
        assertTrue(exists(UiTags.BIBLE_NO_BOOKS))

        books = pentateuch
        awaitThat { exists(UiTags.bibleBook("Genesis")) }
        theme = ThemeMode.LIGHT
        listener = "after"
        books = listOf(BibleBook(name = "Бытие", chapterTotal = 50), BibleBook(name = "Руфь"))
        awaitThat { exists(UiTags.bibleBook("Руфь")) }
        assertFalse(exists(UiTags.bibleBook("Genesis")))

        click(UiTags.bibleBook("Руфь"))
        assertEquals(listOf("after Руфь"), picked)
    }

    @Test
    fun theThreePanesFillInAsTheOperatorGoesAndEmptyAgain() = runComposeUiTest {
        var book by mutableStateOf<BibleBook?>(null)
        var chapter by mutableStateOf<Int?>(null)
        var theme by mutableStateOf(ThemeMode.DARK)
        setContent {
            AppTheme(themeMode = theme) {
                BibleThreePane(
                    book = book,
                    chapter = chapter,
                    errorBanner = {},
                    booksPane = { Text("the books") },
                    chaptersPane = { shown, columns -> Text("${shown.displayName} in $columns") },
                    versesPane = { shown, open -> Text("${shown.displayName} verses $open") },
                )
            }
        }
        assertTrue(isShowing("the books"))
        assertFalse(exists(UiTags.HEADER_MENU) || exists(UiTags.HEADER_SETTINGS))

        book = genesis
        awaitThat { isShowing("Genesis in 2") }
        chapter = 3
        awaitThat { isShowing("Genesis verses 3") }

        theme = ThemeMode.LIGHT
        book = BibleBook(name = "Exodus", chapterTotal = 40)
        awaitThat { isShowing("Exodus verses 3") && isShowing("Exodus in 2") }

        book = null
        awaitThat { !isShowing("Exodus") }
        assertTrue(isShowing("the books"))
    }
}
