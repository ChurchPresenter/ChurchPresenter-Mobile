package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.DemoData
import com.church.presenter.churchpresentermobile.network.BibleCatalog
import com.church.presenter.churchpresentermobile.network.BibleReader
import com.church.presenter.churchpresentermobile.network.BibleService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.bible_retry
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.BibleViewModel
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.stringResource
import java.util.concurrent.Executor
import javax.swing.SwingUtilities
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The Bible tab used end to end: every control pressed on screen, and what it did to the passage. */
@OptIn(ExperimentalTestApi::class)
class BibleTabFlowTest {

    /**
     * The app's view models live on one UI thread. A test host has none, and without one their work
     * is spread over a pool of threads, where loads that always follow each other can overlap.
     */
    @BeforeTest
    fun useTheUiThread() = Dispatchers.setMain(Executor(SwingUtilities::invokeLater).asCoroutineDispatcher())

    @AfterTest
    fun releaseTheUiThread() = Dispatchers.resetMain()

    private val settings = AppSettings(InMemorySettingsStorage())
    private val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1L }
    private val firstBook = DemoData.books.first().displayName

    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    /** A desktop that answers the book list with [lists] in turn, the last one for good. */
    private class Desktop(private val lists: List<Result<List<BibleBook>>>) : BibleReader {
        var asked = 0

        override suspend fun getBooks(): Result<List<BibleBook>> = lists[minOf(asked++, lists.lastIndex)]

        override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> =
            Result.success(listOf(BibleVerse(verse = 1, text = "In the beginning")))
    }

    private val genesisOnly = Result.success(listOf(BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)))

    private fun ComposeUiTest.demoVm() = runOnUiThread {
        BibleViewModel(settings, ServerEventService(settings), isDemoMode = true)
    }

    private fun ComposeUiTest.vm(reader: BibleReader, mode: AppMode = AppMode.REMOTE): BibleViewModel {
        val modes = MutableStateFlow(mode)
        val sender = FakeWsSender()
        return runOnUiThread {
            BibleViewModel(
                appSettings = settings,
                eventService = sender,
                presenter = StandaloneEngine(modes, SinkRegistry()),
                mode = modes,
                catalog = BibleCatalog(modes, reader, bibles),
                serviceFactory = { BibleService(it, sender, mockClient { respond("{}") }) },
            )
        }
    }

    private fun install(firstVerse: String) = bibles.install(
        "en_KJV.spb",
        "##Title:\tKing James Version\n##Abbreviation:\tKJV\n1\tGenesis\t50\n-----\n" +
            "B001C001V001\t1\t1\t1\t$firstVerse\nB001C001V002\t1\t1\t2\tAnd it was so\n",
    )

    private fun ComposeUiTest.openChapter(book: String = firstBook) {
        awaitThat { exists(UiTags.bibleBook(book)) }
        click(UiTags.bibleBook(book))
        awaitThat { exists(UiTags.bibleChapter(1)) }
        click(UiTags.bibleChapter(1))
        awaitThat { exists(UiTags.bibleVerse(0)) }
    }

    @Test
    fun theTabOnItsOwnPutsAVerseUpAndTakesItDown() = runComposeUiTest {
        showScreen {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                BibleScreen(
                    appSettings = settings,
                    isDemoMode = true,
                    settingsSaveToken = 0,
                    onNavigationChanged = { _, _ -> },
                    onRegisterBackAction = {},
                    noBibles = {},
                )
            }
        }
        openChapter()

        click(UiTags.bibleVerse(0))
        click(UiTags.FAB_ADD_TO_SCHEDULE)
        click(UiTags.FAB_CAST)
        awaitThat { exists(UiTags.FAB_HOLD) }
        tagged(UiTags.bibleVerse(0)).assertIsSelected()

        click(UiTags.FAB_CLEAR_DISPLAY)
        awaitThat { !exists(UiTags.FAB_HOLD) }
    }

    @Test
    fun retryAsksTheDesktopForTheBooksAgain() = runComposeUiTest {
        var retry = ""
        val desktop = Desktop(listOf(Result.failure(IllegalStateException("off")), genesisOnly))
        val vm = vm(desktop)
        showScreen {
            retry = stringResource(Res.string.bible_retry)
            BibleScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                onNavigationChanged = { _, _ -> },
                onRegisterBackAction = {},
                noBibles = {},
                providedViewModel = vm,
            )
        }
        awaitThat { vm.error.value != null && isShowing(retry) }

        onNode(hasText(retry) and hasClickAction()).performClick()

        awaitThat { exists(UiTags.bibleBook("Genesis")) }
        assertFalse(isShowing(retry))
        assertEquals(2, desktop.asked)
    }

    @Test
    fun withNoBibleOnThePhoneTheWayToGetOneStandsInUntilOneArrives() = runComposeUiTest {
        val vm = vm(Desktop(listOf(Result.failure(IllegalStateException("off")))), AppMode.STANDALONE)
        showScreen {
            BibleScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                onNavigationChanged = { _, _ -> },
                onRegisterBackAction = {},
                noBibles = { Text("Get a Bible", it) },
                providedViewModel = vm,
                translationPicker = { Text("King James Version") },
            )
        }
        awaitThat { isShowing("Get a Bible") }
        assertFalse(exists(UiTags.BIBLE_SEARCH))

        install("In the beginning")

        awaitThat { exists(UiTags.bibleBook("Genesis")) }
        assertFalse(isShowing("Get a Bible"))
        assertTrue(isShowing("King James Version"))
    }

    @Test
    fun theSecondHalfOfALongVerseIsTheOneThatGoesUp() = runComposeUiTest {
        install(
            "Then the king gathered the people together and spoke to them at great length " +
                "about the house that was to be built upon the hill. And all the people answered with one " +
                "voice that they would bring of their gold and their silver until the work was finished.",
        )
        val vm = vm(Desktop(listOf(genesisOnly)), AppMode.STANDALONE)
        showScreen {
            BibleScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                onNavigationChanged = { _, _ -> },
                onRegisterBackAction = {},
                noBibles = {},
                providedViewModel = vm,
            )
        }
        openChapter("Genesis")

        click(UiTags.bibleVerseHalf(0, 1))
        click(UiTags.FAB_CAST)
        awaitThat { vm.projectedHalf.value == 1 }
        awaitThat { exists(UiTags.FAB_HOLD) }

        click(UiTags.bibleVerseHalf(0, 0))
        awaitThat { vm.projectedHalf.value == 0 }
        assertTrue(vm.isProjecting.value)
    }

    @Test
    fun turningATabletKeepsTheChapterOpenAndBringsTheBooksBesideIt() = runComposeUiTest {
        var twoPane by mutableStateOf(false)
        val pressed = mutableListOf<String>()
        val vm = demoVm()
        showScreen {
            BibleScreen(
                appSettings = settings,
                isDemoMode = true,
                settingsSaveToken = 0,
                onNavigationChanged = { _, _ -> },
                onRegisterBackAction = {},
                noBibles = {},
                twoPane = twoPane,
                onMenu = { pressed += "menu" },
                onSettings = { pressed += "settings" },
                providedViewModel = vm,
                modifier = Modifier.size(1200.dp, 800.dp),
            )
        }
        openChapter()
        assertFalse(exists(UiTags.bibleBook(firstBook)), "a phone shows one at a time")

        twoPane = true
        awaitThat { exists(UiTags.bibleBook(firstBook)) }
        assertTrue(exists(UiTags.bibleVerse(0)) && exists(UiTags.bibleChapter(2)))

        click(UiTags.HEADER_MENU)
        click(UiTags.HEADER_SETTINGS)
        assertEquals(listOf("menu", "settings"), pressed)

        onNode(hasTestTag(UiTags.bibleChapter(2))).performClick()
        awaitThat { vm.selectedChapter.value == 2 }
    }

    @Test
    fun whoeverIsListeningNowIsTold() = runComposeUiTest {
        val told = mutableListOf<String>()
        var listener by mutableStateOf("before")
        var theme by mutableStateOf(ThemeMode.DARK)
        var back: (() -> Unit)? = null
        val vm = demoVm()
        setContent {
            AppTheme(themeMode = theme) {
                val name = listener
                BibleScreen(
                    appSettings = settings,
                    isDemoMode = true,
                    settingsSaveToken = 0,
                    onNavigationChanged = { book, chapter -> told += "$name $chapter ${book != null}" },
                    onRegisterBackAction = { back = it },
                    noBibles = {},
                    onScheduleRefresh = { told += "$name refresh" },
                    providedViewModel = vm,
                )
            }
        }
        awaitThat { "before null false" in told }
        told.clear()

        listener = "after"
        theme = ThemeMode.LIGHT
        waitForIdle()
        assertTrue(told.isEmpty(), "a new listener is not a new place")

        openChapter()
        click(UiTags.bibleVerse(0))
        click(UiTags.FAB_ADD_TO_SCHEDULE)
        awaitThat { "after refresh" in told }
        assertTrue("after 1 true" in told && told.none { it.startsWith("before") }, told.toString())

        back?.invoke()
        awaitThat { vm.selectedChapter.value == null }
        back?.invoke()
        awaitThat { back == null }
    }

    @Test
    fun savingTheSettingsLoadsTheBooksAfresh() = runComposeUiTest {
        var token by mutableStateOf(0)
        val desktop = Desktop(listOf(genesisOnly))
        val vm = vm(desktop)
        showScreen {
            BibleScreen(
                appSettings = settings,
                settingsSaveToken = token,
                onNavigationChanged = { _, _ -> },
                onRegisterBackAction = {},
                noBibles = {},
                providedViewModel = vm,
            )
        }
        openChapter("Genesis")

        token = 1

        awaitThat { desktop.asked == 2 && exists(UiTags.bibleBook("Genesis")) }
        assertNull(vm.selectedBook.value)
    }

    @Test
    fun twoScheduleRowsInARowEachOpenTheirOwnPassage() = runComposeUiTest {
        var row by mutableStateOf<Pair<String, Int>?>(firstBook to 1)
        var handled = 0
        val vm = demoVm()
        showScreen {
            BibleScreen(
                appSettings = settings,
                isDemoMode = true,
                settingsSaveToken = 0,
                onNavigationChanged = { _, _ -> },
                onRegisterBackAction = {},
                noBibles = {},
                pendingNavBookName = row?.first,
                pendingNavChapter = row?.second,
                pendingNavVerses = setOf(1),
                onPendingNavHandled = { handled++ },
                providedViewModel = vm,
            )
        }
        awaitThat { handled == 1 && vm.selectedVerseIndices.value == setOf(0) }

        row = DemoData.books[1].displayName to 2

        awaitThat { handled == 2 }
        assertEquals(DemoData.books[1].displayName, vm.selectedBook.value?.displayName)
        assertEquals(2, vm.selectedChapter.value)
    }
}
