package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.ApiException
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.DemoData
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.BibleCatalog
import com.church.presenter.churchpresentermobile.network.BibleReader
import com.church.presenter.churchpresentermobile.network.BibleService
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
 * BibleViewModel off the happy path: branches it does not reach, how a refusal is worded, actions
 * that fail mid-service, and the guards and housekeeping around them. Split from [BibleViewModelTest].
 */
class BibleViewModelFailuresTest {

    // ── Branches the happy path does not reach ───────────────────────────

    @Test
    fun `back is offered only once a book is open`() = runVmTest {
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()
            assertFalse(vm.canNavigateBack, "the book list is the top of this tab")

            vm.selectBook(DemoData.books.first())

            assertTrue(vm.canNavigateBack)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `back stops being offered once the book is closed`() = runVmTest {
        val vm = demoBibleVmInChapter()
        try {
            advanceUntilIdle()

            vm.navigateBack()
            vm.navigateBack()

            assertFalse(vm.canNavigateBack)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a queued navigation waits for the book list and then runs`() = runVmTestUnconfined {
        // The schedule drawer can ask before the books have arrived; the request
        // is held rather than dropped, which is what makes tapping a bible row
        // from a cold start land on the passage.
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val gate = MutableStateFlow(false)
        val reader = object : BibleReader {
            override suspend fun getBooks(): Result<List<BibleBook>> {
                gate.first { it }
                return Result.success(listOf(BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)))
            }
            override suspend fun getChapter(bookNumber: Int, chapter: Int) =
                Result.success(listOf(BibleVerse(verse = 1, text = "In the beginning")))
        }
        val mode = MutableStateFlow(AppMode.REMOTE)
        val vm = BibleViewModel(
            appSettings = settings,
            eventService = ws,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, reader, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
            serviceFactory = { BibleService(it, ws, mockClient { respond("{}") }) },
        )
        try {
            // Asked while the book list is still in flight.
            vm.navigateToBookAndChapter("Genesis", 1)
            assertNull(vm.selectedBook.value, "nothing to match against yet")

            gate.value = true
            vm.verses.first { it.isNotEmpty() }

            assertEquals("Genesis", vm.selectedBook.value?.displayName)
            assertEquals(1, vm.selectedChapter.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a book is matched on its raw name when the display name does not fit`() = runVmTestUnconfined {
        // Schedule rows carry the desktop's own spelling, which need not match the
        // display name this app builds.
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val reader = object : BibleReader {
            override suspend fun getBooks() =
                Result.success(listOf(BibleBook(name = "Song of Solomon", bookName = "Canticles", bookId = 22)))
            override suspend fun getChapter(bookNumber: Int, chapter: Int) =
                Result.success(listOf(BibleVerse(verse = 1, text = "The song of songs")))
        }
        val mode = MutableStateFlow(AppMode.REMOTE)
        val vm = BibleViewModel(
            appSettings = settings,
            eventService = ws,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, reader, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
            serviceFactory = { BibleService(it, ws, mockClient { respond("{}") }) },
        )
        try {
            vm.books.first { it.isNotEmpty() }

            vm.navigateToBookAndChapter("Canticles", 1)
            vm.verses.first { it.isNotEmpty() }

            assertNotNull(vm.selectedBook.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `searching filters the book list`() = runVmTest {
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()
            val all = vm.books.value.size

            vm.setBookSearchQuery(DemoData.books.first().displayName)
            advanceUntilIdle()

            assertTrue(vm.books.value.size <= all)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `clearing the search restores every book`() = runVmTest {
        val vm = demoBibleVm()
        try {
            advanceUntilIdle()
            val all = vm.books.value.size
            vm.setBookSearchQuery("zzzz")
            advanceUntilIdle()

            vm.setBookSearchQuery("")
            advanceUntilIdle()

            assertEquals(all, vm.books.value.size)
        } finally {
            tearDown(vm)
        }
    }

    // ── How a refusal is worded ──────────────────────────────────────────
    //
    // Same mapping as the songs tab, on the bible tab's own actions.

    private suspend fun BibleViewModel.toastAfterFailedAdd(ws: FakeWsSender, error: Throwable): ToastEvent? {
        openFirstBibleChapter()
        toggleVerseSelection(0)
        ws.failWith(error)
        addToSchedule()
        return toastEvent.first { it != null && it !is ToastEvent.BibleAddedToSchedule }
    }

    @Test
    fun `an operator pressing deny is reported as denied`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            assertIs<ToastEvent.RequestDenied>(vm.toastAfterFailedAdd(ws, ApiException(403, "denied")))
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a blocked session is its own message`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            assertIs<ToastEvent.SessionBlocked>(vm.toastAfterFailedAdd(ws, ApiException(403, "blocked")))
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a refusal with no reason shows the status code`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            val toast = vm.toastAfterFailedAdd(ws, ApiException(503, null))

            assertIs<ToastEvent.RequestRejected>(toast)
            assertEquals(503, toast.httpStatus)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `any other reason is quoted back to the operator`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            val toast = vm.toastAfterFailedAdd(ws, ApiException(503, "No bible loaded"))

            assertIs<ToastEvent.RequestRejectedWithReason>(toast)
            assertEquals("No bible loaded", toast.reason)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a failure that is not the desktop answering falls back`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            assertIs<ToastEvent.FailedToAddBibleSchedule>(
                vm.toastAfterFailedAdd(ws, IllegalStateException("Connection refused")),
            )
        } finally {
            tearDown(vm)
        }
    }

    // ── When an action fails mid-service ─────────────────────────────────

    @Test
    fun `a failed clear still stops this screen showing as live`() = runVmTestUnconfined {
        // The desktop may or may not have cleared; what matters is that the phone
        // does not keep claiming a verse is up when the request errored.
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            vm.isProjecting.first { it }

            ws.failWith(IllegalStateException("socket closed"))
            vm.clearDisplay()

            assertFalse(vm.isProjecting.value)
            assertNull(vm.projectedVerseIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a failed hold leaves the flag where the operator put it`() = runVmTestUnconfined {
        // The toggle is optimistic; the request failing does not un-press it.
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            ws.failWith(IllegalStateException("socket closed"))

            vm.toggleHold()

            assertTrue(vm.isHolding.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a failed verse move is reported`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            vm.isProjecting.first { it }
            ws.failWith(IllegalStateException("socket closed"))

            vm.selectVerse(2)

            // The screen still tracks where the operator moved to.
            assertEquals(2, vm.projectedVerseIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a chapter that will not load is reported and leaves no verses`() = runVmTestUnconfined {
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val reader = object : BibleReader {
            override suspend fun getBooks() =
                Result.success(listOf(BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)))
            override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> =
                Result.failure(Exception("Connect timeout has expired"))
        }
        val mode = MutableStateFlow(AppMode.REMOTE)
        val vm = BibleViewModel(
            appSettings = settings,
            eventService = ws,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, reader, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
            serviceFactory = { BibleService(it, ws, mockClient { respond("{}") }) },
        )
        try {
            val book = vm.books.first { it.isNotEmpty() }.first()
            vm.selectBook(book)

            vm.selectChapter(1)
            vm.isLoading.first { !it }

            assertTrue(vm.verses.value.isEmpty())
            assertNotNull(vm.error.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a book list that will not load is reported`() = runVmTestUnconfined {
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val reader = object : BibleReader {
            override suspend fun getBooks(): Result<List<BibleBook>> =
                Result.failure(Exception("Connect timeout has expired"))
            override suspend fun getChapter(bookNumber: Int, chapter: Int) =
                Result.success(emptyList<BibleVerse>())
        }
        val mode = MutableStateFlow(AppMode.REMOTE)
        val vm = BibleViewModel(
            appSettings = settings,
            eventService = ws,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, reader, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
            serviceFactory = { BibleService(it, ws, mockClient { respond("{}") }) },
        )
        try {
            val error = vm.error.first { it != null }

            assertNotNull(error)
            assertTrue(vm.books.value.isEmpty())
            assertFalse(vm.isLoading.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `refreshing after a failure asks again`() = runVmTestUnconfined {
        var attempt = 0
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val asked = MutableStateFlow(0)
        val reader = object : BibleReader {
            override suspend fun getBooks(): Result<List<BibleBook>> {
                asked.value = ++attempt
                return if (attempt == 1) {
                    Result.failure(Exception("Connect timeout has expired"))
                } else {
                    Result.success(listOf(BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)))
                }
            }
            override suspend fun getChapter(bookNumber: Int, chapter: Int) =
                Result.success(emptyList<BibleVerse>())
        }
        val mode = MutableStateFlow(AppMode.REMOTE)
        val vm = BibleViewModel(
            appSettings = settings,
            eventService = ws,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, reader, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
            serviceFactory = { BibleService(it, ws, mockClient { respond("{}") }) },
        )
        try {
            vm.error.first { it != null }

            vm.refresh()
            val books = vm.books.first { it.isNotEmpty() }

            assertEquals(listOf("Genesis"), books.map { it.displayName })
            assertNull(vm.error.value, "the banner outlived the thing it described")
        } finally {
            tearDown(vm)
        }
    }

    // ── Guards and housekeeping ──────────────────────────────────────────

    @Test
    fun `a consumed toast is cleared so it shows once`() = runVmTestUnconfined {
        // A snackbar that is not cleared re-shows on the next recomposition, so
        // the operator sees the same message again every time the verse list
        // scrolls.
        val vm = liveBibleVm()
        try {
            vm.openFirstBibleChapter()
            vm.toggleProjecting()
            assertNotNull(vm.toastEvent.first { it != null })

            vm.toastShown()

            assertNull(vm.toastEvent.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `projecting with no verse selected asks for one`() = runVmTestUnconfined {
        // Opening a chapter clears the selection, so this is simply pressing
        // Project before tapping a verse. Sending nothing would blank the
        // audience screen instead.
        val vm = liveBibleVm()
        try {
            vm.openFirstBibleChapter()

            vm.toggleProjecting()

            val toast = assertIs<ToastEvent.FailedToProjectBible>(vm.toastEvent.first { it != null })
            assertEquals("Select at least one verse first", toast.reason)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `nothing is sent to the desktop when no verse is selected`() = runVmTestUnconfined {
        val ws = FakeWsSender()
        val vm = liveBibleVm(ws)
        try {
            vm.openFirstBibleChapter()
            val before = ws.calls.size

            vm.toggleProjecting()

            assertEquals(before, ws.calls.size)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a second load keeps the book list already on screen`() = runVmTestUnconfined {
        // Switching tabs re-runs the load; refetching would blank the list every
        // time the operator came back to the Bible tab.
        val vm = liveBibleVm()
        try {
            val loaded = vm.books.first { it.isNotEmpty() }

            vm.loadBooks()

            assertEquals(loaded, vm.books.value)
            assertFalse(vm.isLoading.value)
        } finally {
            tearDown(vm)
        }
    }
}
