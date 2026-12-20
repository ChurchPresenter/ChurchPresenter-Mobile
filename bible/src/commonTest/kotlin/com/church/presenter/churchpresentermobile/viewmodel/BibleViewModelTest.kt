package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.DemoData
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.BibleCatalog
import com.church.presenter.churchpresentermobile.network.BibleReader
import com.church.presenter.churchpresentermobile.network.BibleService
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests [verseRangeString] plus BibleViewModel on its happy paths: selection, navigation, projecting
 * and adding on demo data, then the same against a desktop. What goes wrong is [BibleViewModelFailuresTest].
 */
class BibleViewModelTest {

    // ── verseRangeString (pure) ──────────────────────────────────────────────

    @Test
    fun verseRangeStringHandlesAllCases() {
        assertNull(verseRangeString(emptyList()))
        assertNull(verseRangeString(listOf(5)))
        assertEquals("3-5", verseRangeString(listOf(3, 4, 5)))
        assertEquals("1-2", verseRangeString(listOf(1, 2)))
        assertEquals("3,5,9", verseRangeString(listOf(3, 5, 9)))
        assertEquals("7,9", verseRangeString(listOf(7, 9)))
    }

    // ── Multi-select machine ─────────────────────────────────────────────────

    @Test
    fun singleSelectReplacesAndDeselects() = runVmTest {
        val vm = demoBibleVm()
        try {
            vm.toggleVerseSelection(2)
            assertEquals(setOf(2), vm.selectedVerseIndices.value)
            vm.toggleVerseSelection(2) // tapping the only selected verse clears it
            assertEquals(emptySet(), vm.selectedVerseIndices.value)
            vm.toggleVerseSelection(2)
            vm.toggleVerseSelection(5) // single-select replaces
            assertEquals(setOf(5), vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun multiSelectAccumulatesAndTogglesOut() = runVmTest {
        val vm = demoBibleVm()
        try {
            vm.toggleMultiSelectMode()
            assertTrue(vm.isMultiSelectMode.value)
            vm.toggleVerseSelection(2)
            vm.toggleVerseSelection(5)
            assertEquals(setOf(2, 5), vm.selectedVerseIndices.value)
            vm.toggleVerseSelection(2)
            assertEquals(setOf(5), vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun leavingMultiSelectClearsSelection() = runVmTest {
        val vm = demoBibleVm()
        try {
            vm.toggleMultiSelectMode()
            vm.toggleVerseSelection(1)
            vm.toggleMultiSelectMode()
            assertFalse(vm.isMultiSelectMode.value)
            assertEquals(emptySet(), vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Book search filter (demo data) ───────────────────────────────────────

    @Test
    fun bookSearchFiltersByDisplayName() = runVmTest {
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()
            val all = vm.books.value
            assertTrue(all.isNotEmpty())
            val name = all.first().displayName
            val fragment = name.take(3)
            vm.setBookSearchQuery(fragment)
            advanceUntilIdle()
            assertTrue(vm.books.value.all { it.displayName.contains(fragment, ignoreCase = true) })
            assertTrue(vm.books.value.any { it.displayName == name })
            vm.setBookSearchQuery("")
            advanceUntilIdle()
            assertEquals(all.size, vm.books.value.size)
        } finally {
            tearDown(vm)
        }
    }

    // ── Chapter selection (demo mode) ────────────────────────────────────

    @Test
    fun selectingAChapterLoadsItsVerses() = runVmTest {
        val vm = demoBibleVm()
        try {
            val book = DemoData.books.first()

            vm.selectBook(book)
            vm.selectChapter(1)
            advanceUntilIdle()

            assertEquals(1, vm.selectedChapter.value)
            assertEquals(DemoData.getVerses(book.displayName, 1), vm.verses.value)
            assertTrue(vm.verses.value.isNotEmpty())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun selectingAChapterWithNoBookChosenDoesNothing() = runVmTest {
        val vm = demoBibleVm()
        try {
            vm.selectChapter(3)
            advanceUntilIdle()

            assertNull(vm.selectedChapter.value)
            assertTrue(vm.verses.value.isEmpty())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun movingToAnotherChapterClearsEverythingFromTheLastOne() = runVmTest {
        // Verse indices belong to the chapter they were picked in; carrying a
        // selection across would project the wrong verses under a new heading.
        val vm = demoBibleVm()
        try {
            vm.selectBook(DemoData.books.first())
            vm.selectChapter(1)
            advanceUntilIdle()
            vm.toggleMultiSelectMode()
            vm.toggleVerseSelection(0)
            vm.toggleVerseSelection(1)

            vm.selectChapter(2)
            advanceUntilIdle()

            assertEquals(emptySet(), vm.selectedVerseIndices.value)
            assertFalse(vm.isMultiSelectMode.value)
            assertFalse(vm.isProjecting.value)
            assertNull(vm.projectedVerseIndex.value)
            assertFalse(vm.scheduleAdded.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Projecting (demo mode) ───────────────────────────────────────────

    @Test
    fun projectingWithNoChapterOpenDoesNothing() = runVmTest {
        val vm = demoBibleVm()
        try {
            vm.toggleProjecting()
            advanceUntilIdle()

            assertFalse(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun projectingTurnsOnAndOffAgain() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleVerseSelection(0)

            vm.toggleProjecting()
            advanceUntilIdle()
            assertTrue(vm.isProjecting.value)

            vm.toggleProjecting()
            advanceUntilIdle()
            assertFalse(vm.isProjecting.value)
            assertNull(vm.projectedVerseIndex.value, "clearing must forget which verse was live")
        } finally {
            tearDown(vm)
        }
    }

    // ── Settings changes ─────────────────────────────────────────────────

    @Test
    fun savingSettingsClearsTheOpenBookAndChapter() = runVmTest {
        // A different server has a different catalogue; keeping the open chapter
        // would leave the screen showing something the new desktop may not have.
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()

            vm.onSettingsSaved(settingsSaveToken = 1)
            advanceUntilIdle()

            assertNull(vm.selectedBook.value)
            assertNull(vm.selectedChapter.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun theSameSaveTokenIsOnlyActedOnOnce() = runVmTest {
        // The token guards against a recomposition replaying the same save.
        val vm = demoBibleVm()
        try {
            vm.onSettingsSaved(settingsSaveToken = 7)
            advanceUntilIdle()
            vm.selectBook(DemoData.books.first())
            vm.selectChapter(1)
            advanceUntilIdle()

            vm.onSettingsSaved(settingsSaveToken = 7)
            advanceUntilIdle()

            assertEquals(1, vm.selectedChapter.value, "a repeated token must not reset the screen")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun anUntokenedSaveIsAlwaysActedOn() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()

            vm.onSettingsSaved()
            advanceUntilIdle()

            assertNull(vm.selectedChapter.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Navigating back ──────────────────────────────────────────────────

    @Test
    fun `back from a chapter returns to the chapter list and drops its state`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleMultiSelectMode()
            vm.toggleVerseSelection(0)

            vm.navigateBack()

            assertNull(vm.selectedChapter.value)
            assertTrue(vm.verses.value.isEmpty())
            assertEquals(emptySet(), vm.selectedVerseIndices.value)
            assertFalse(vm.isMultiSelectMode.value)
            assertFalse(vm.isProjecting.value)
            assertFalse(vm.scheduleAdded.value)
            // The book stays open — one step back, not two.
            assertNotNull(vm.selectedBook.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `back again from a book returns to the book list`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()

            vm.navigateBack()
            vm.navigateBack()

            assertNull(vm.selectedChapter.value)
            assertNull(vm.selectedBook.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `back at the book list does nothing`() = runVmTest {
        val vm = demoBibleVm()
        try {
            vm.navigateBack()

            assertNull(vm.selectedBook.value)
            assertNull(vm.selectedChapter.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Navigating in from the schedule drawer ───────────────────────────

    @Test
    fun `navigating to a book and chapter opens it`() = runVmTest {
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()
            val book = DemoData.books.first()

            vm.navigateToBookAndChapter(book.displayName, 1)
            advanceUntilIdle()

            assertEquals(book.displayName, vm.selectedBook.value?.displayName)
            assertEquals(1, vm.selectedChapter.value)
            assertTrue(vm.verses.value.isNotEmpty())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the book name is matched whatever case it arrives in`() = runVmTest {
        // It comes from a schedule row's display text, not from our own list.
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()
            val book = DemoData.books.first()

            vm.navigateToBookAndChapter(book.displayName.uppercase(), 1)
            advanceUntilIdle()

            assertEquals(book.displayName, vm.selectedBook.value?.displayName)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `requested verses arrive already selected`() = runVmTest {
        // Tapping "John 3:16-17" in the schedule should land on those verses,
        // not just on the chapter containing them.
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()
            val book = DemoData.books.first()
            val wanted = DemoData.getVerses(book.displayName, 1).take(2).map { it.number }.toSet()

            vm.navigateToBookAndChapter(book.displayName, 1, wanted)
            advanceUntilIdle()

            assertEquals(setOf(0, 1), vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `an unknown book leaves the screen where it was`() = runVmTest {
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()

            vm.navigateToBookAndChapter("Book Of Nowhere", 1)
            advanceUntilIdle()

            assertNull(vm.selectedBook.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Adding to the schedule (demo mode) ───────────────────────────────

    @Test
    fun `adding with no verses selected asks for one rather than sending nothing`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()

            vm.addToSchedule()

            assertFalse(vm.scheduleAdded.value)
            assertIs<ToastEvent.FailedToAddBibleSchedule>(vm.toastEvent.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding one verse names it as a single reference`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            val book = DemoData.books.first()
            val first = DemoData.getVerses(book.displayName, 1).first().number
            vm.toggleVerseSelection(0)

            vm.addToSchedule()

            assertTrue(vm.scheduleAdded.value)
            val toast = vm.toastEvent.value
            assertIs<ToastEvent.BibleAddedToSchedule>(toast)
            assertEquals("${book.displayName} 1:$first", toast.reference)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding a run of verses names it as a range`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleMultiSelectMode()
            vm.toggleVerseSelection(0)
            vm.toggleVerseSelection(1)
            vm.toggleVerseSelection(2)

            vm.addToSchedule()

            val toast = vm.toastEvent.value
            assertIs<ToastEvent.BibleAddedToSchedule>(toast)
            assertTrue(toast.reference.contains("-"), "expected a range, got ${toast.reference}")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding asks the schedule drawer to reload`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            val before = vm.scheduleRefreshTrigger.value
            vm.toggleVerseSelection(0)

            vm.addToSchedule()

            assertEquals(before + 1, vm.scheduleRefreshTrigger.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding with no chapter open does nothing at all`() = runVmTest {
        val vm = demoBibleVm()
        try {
            vm.addToSchedule()

            assertFalse(vm.scheduleAdded.value)
            assertNull(vm.toastEvent.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── The desktop clearing its screen ──────────────────────────────────

    @Test
    fun `a desktop clear resets what this screen thinks is live`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            advanceUntilIdle()

            vm.onDisplayCleared()

            assertFalse(vm.isProjecting.value)
            assertNull(vm.projectedVerseIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Hold ─────────────────────────────────────────────────────────────

    @Test
    fun `hold toggles on and off`() = runVmTest {
        // Held, the desktop freezes on the current verse so the operator can read
        // ahead without the congregation following along.
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            assertFalse(vm.isHolding.value)

            vm.toggleHold()
            assertTrue(vm.isHolding.value)

            vm.toggleHold()
            assertFalse(vm.isHolding.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Clearing the display ─────────────────────────────────────────────

    @Test
    fun `clearing the display stops projecting and releases the hold`() = runVmTest {
        // A held display that survived a clear would freeze the next verse too.
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            vm.toggleHold()
            advanceUntilIdle()

            vm.clearDisplay()
            advanceUntilIdle()

            assertFalse(vm.isProjecting.value)
            assertNull(vm.projectedVerseIndex.value)
            assertFalse(vm.isHolding.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `clearing when nothing is live is harmless`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()

            vm.clearDisplay()
            advanceUntilIdle()

            assertFalse(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Moving between verses while live ─────────────────────────────────

    @Test
    fun `a verse is only selectable while projecting`() = runVmTest {
        // Tapping a verse on a screen that is not live must not put it up.
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()

            vm.selectVerse(1)
            advanceUntilIdle()

            assertNull(vm.projectedVerseIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `selecting a verse while live projects it and adds it to the selection`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            advanceUntilIdle()

            vm.selectVerse(2)
            advanceUntilIdle()

            assertEquals(2, vm.projectedVerseIndex.value)
            assertTrue(2 in vm.selectedVerseIndices.value, "the tapped verse should join the selection")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `an out-of-range verse index is ignored rather than projecting nothing`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            advanceUntilIdle()
            val before = vm.projectedVerseIndex.value

            vm.selectVerse(999)
            advanceUntilIdle()

            assertEquals(before, vm.projectedVerseIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `moving between verses keeps the latest live`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            advanceUntilIdle()

            vm.selectVerse(1)
            vm.selectVerse(2)
            advanceUntilIdle()

            assertEquals(2, vm.projectedVerseIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── The live paths ───────────────────────────────────────────────────
    //
    // Everything above runs in demo mode, which short-circuits before any
    // request. These drive the real ones: reading comes from an injected
    // catalog, the projection actions from an injected service.

    @Test
    fun `the book list loads from the desktop`() = runVmTestUnconfined {
        val vm = liveBibleVm()
        try {
            val books = vm.books.first { it.isNotEmpty() }

            assertEquals(listOf("Genesis"), books.map { it.displayName })
            assertNull(vm.error.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `opening a chapter loads its verses`() = runVmTestUnconfined {
        val vm = liveBibleVm()
        try {
            vm.openFirstBibleChapter()

            assertEquals(3, vm.verses.value.size)
            assertEquals(1, vm.selectedChapter.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `projecting sends the selected verse to the desktop`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleVerseSelection(0)

            vm.toggleProjecting()
            vm.isProjecting.first { it }

            assertEquals(WsMessageType.SELECT_BIBLE_VERSE, ws.lastType)
            assertTrue(ws.lastPayload.contains("Genesis"), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `moving to another verse while live sends that one`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            vm.isProjecting.first { it }

            vm.selectVerse(2)
            vm.projectedVerseIndex.first { it == 2 }

            assertTrue(ws.lastPayload.contains("Let there be light"), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `turning projection off clears the desktop`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            vm.isProjecting.first { it }

            vm.toggleProjecting()
            vm.isProjecting.first { !it }

            assertEquals(WsMessageType.CLEAR, ws.lastType)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `hold is sent to the desktop with the flag`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()

            vm.toggleHold()
            vm.isHolding.first { it }

            assertEquals(WsMessageType.BIBLE_HOLD, ws.lastType)
            assertTrue(ws.lastPayload.contains("true"), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `clearing the display tells the desktop and releases the hold`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            vm.toggleHold()
            vm.isHolding.first { it }

            vm.clearDisplay()
            vm.isProjecting.first { !it }

            assertEquals(WsMessageType.CLEAR, ws.lastType)
            assertFalse(vm.isHolding.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding a range to the schedule sends it and confirms`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleMultiSelectMode()
            vm.toggleVerseSelection(0)
            vm.toggleVerseSelection(1)

            vm.addToSchedule()
            vm.scheduleAdded.first { it }

            assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)
            assertTrue(ws.lastPayload.contains("\"verseRange\":\"1-2\""), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a refused add is reported rather than confirmed`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        ws.failWith(IllegalStateException("denied"))
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleVerseSelection(0)

            vm.addToSchedule()
            val toast = vm.toastEvent.first { it is ToastEvent.FailedToAddBibleSchedule }

            assertIs<ToastEvent.FailedToAddBibleSchedule>(toast)
            assertFalse(vm.scheduleAdded.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `saving settings rebuilds the service and clears the open chapter`() = runVmTestUnconfined {
        var built = 0
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val mode = MutableStateFlow(AppMode.REMOTE)
        val reader = object : BibleReader {
            override suspend fun getBooks(): Result<List<BibleBook>> =
                Result.success(listOf(BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)))
            override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> =
                Result.success(listOf(BibleVerse(verse = 1, text = "In the beginning")))
        }
        val vm = BibleViewModel(
            appSettings = settings,
            eventService = ws,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, reader, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
            serviceFactory = {
                built++
                BibleService(it, ws, mockClient { respond("{}") })
            },
        )
        try {
            vm.openFirstBibleChapter()
            assertEquals(1, built)

            vm.onSettingsSaved(settingsSaveToken = 1)

            assertEquals(2, built, "a new server needs a new client")
            assertNull(vm.selectedChapter.value)
        } finally {
            tearDown(vm)
        }
    }
}
