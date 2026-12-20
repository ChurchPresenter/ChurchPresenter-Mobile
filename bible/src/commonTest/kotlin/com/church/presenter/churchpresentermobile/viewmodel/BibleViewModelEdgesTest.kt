package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.library.ServiceOrder
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.DemoData
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.BibleCatalog
import com.church.presenter.churchpresentermobile.network.BibleReader
import com.church.presenter.churchpresentermobile.network.BibleService
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [BibleViewModel] where the happy path does not go: a desktop slow to answer or
 * failing, loads that overlap, a passage asked for with verses the chapter does not
 * have, presses with no chapter open, and refreshing at each level. Driven by an
 * in-memory [BibleReader] and a recording sender on virtual time.
 */
class BibleViewModelEdgesTest {

    private val genesis = BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)
    private val chapterOne = listOf(
        BibleVerse(verse = 1, text = "In the beginning"),
        BibleVerse(verse = 2, text = "And the earth was without form"),
        BibleVerse(verse = 3, text = "And God said, Let there be light"),
    )

    /** A desktop whose book lists are handed out from [bookAnswers], one per request, in order. */
    private class Desk(private val books: List<BibleBook>, private val verses: List<BibleVerse>) : BibleReader {
        val bookAnswers = ArrayDeque<CompletableDeferred<Result<List<BibleBook>>>>()
        var booksAsked = 0
        var chaptersAsked = 0

        override suspend fun getBooks(): Result<List<BibleBook>> {
            booksAsked++
            return bookAnswers.removeFirstOrNull()?.await() ?: Result.success(books)
        }

        override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> {
            chaptersAsked++
            return Result.success(verses)
        }
    }

    /** A sender whose [held] request waits on [answer], as a desktop with its approval prompt up does. */
    private class Prompting(private val held: String) : WsSender {
        val answer = CompletableDeferred<Result<Unit>>()
        val sent = mutableListOf<String>()

        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
            sent += type
            return if (type == held) answer.await() else Result.success(Unit)
        }
    }

    private fun remoteVm(
        desk: Desk = Desk(listOf(genesis), chapterOne),
        sender: WsSender = FakeWsSender(),
        presenter: StandaloneEngine? = null,
    ): BibleViewModel {
        val mode = MutableStateFlow(AppMode.REMOTE)
        return BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = sender,
            isDemoMode = false,
            presenter = presenter,
            mode = mode,
            catalog = BibleCatalog(mode, desk, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
            serviceFactory = { BibleService(it, sender, mockClient { respond("{}") }) },
        )
    }

    private fun TestScope.openChapterOne(vm: BibleViewModel) {
        advanceUntilIdle()
        vm.selectBook(vm.books.value.first())
        vm.selectChapter(1)
        advanceUntilIdle()
    }

    // ── Go live ──────────────────────────────────────────────────────────

    @Test
    fun `a go live the desktop is slow to answer says it is waiting`() = runVmTest {
        val sender = Prompting(held = WsMessageType.SELECT_BIBLE_VERSE)
        val vm = remoteVm(sender = sender)
        try {
            openChapterOne(vm)
            vm.toggleVerseSelection(0)

            vm.toggleProjecting()
            runCurrent()
            assertNull(vm.toastEvent.value)
            advanceTimeBy(SLOW_REQUEST_MS + 1)
            assertEquals(ToastEvent.WaitingForDesktop, vm.toastEvent.value)

            sender.answer.complete(Result.success(Unit))
            advanceUntilIdle()
            assertEquals(ToastEvent.BibleLive, vm.toastEvent.value)
            assertTrue(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `pressing go live again while the desktop decides sends it once`() = runVmTest {
        val sender = Prompting(held = WsMessageType.SELECT_BIBLE_VERSE)
        val vm = remoteVm(sender = sender)
        try {
            openChapterOne(vm)
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            runCurrent()

            vm.toggleProjecting()
            runCurrent()

            assertEquals(1, sender.sent.count { it == WsMessageType.SELECT_BIBLE_VERSE })
            assertFalse(WsMessageType.CLEAR in sender.sent, "a second press must not clear")
            sender.answer.complete(Result.success(Unit))
            advanceUntilIdle()
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a go live that fails says so and leaves the screen not live`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(sender = sender)
        try {
            openChapterOne(vm)
            vm.toggleVerseSelection(0)
            sender.failWith(IllegalStateException("socket closed"))

            vm.toggleProjecting()
            advanceUntilIdle()

            assertIs<ToastEvent.FailedToProjectBible>(vm.toastEvent.value)
            assertFalse(vm.isProjecting.value)
            assertNull(vm.projectedVerseIndex.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `stopping still turns live off when the clear does not reach the desktop`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(sender = sender)
        try {
            openChapterOne(vm)
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            advanceUntilIdle()
            assertTrue(vm.isProjecting.value)
            sender.failWith(IllegalStateException("socket closed"))

            vm.toggleProjecting()
            advanceUntilIdle()

            assertEquals(WsMessageType.CLEAR, sender.lastType)
            assertFalse(vm.isProjecting.value)
            assertTrue(vm.pendingRequests.value.isEmpty(), "the button is free to press again")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `in remote mode the verse goes to the desktop and not to this device's screen`() = runVmTest {
        val registry = SinkRegistry().apply { register(FakeOutputSink()) }
        val engine = StandaloneEngine(MutableStateFlow(AppMode.REMOTE), registry)
        val sender = FakeWsSender()
        val vm = remoteVm(sender = sender, presenter = engine)
        try {
            openChapterOne(vm)
            vm.toggleVerseSelection(1)

            vm.toggleProjecting()
            advanceUntilIdle()
            vm.selectVerse(2)
            advanceUntilIdle()

            assertEquals(WsMessageType.SELECT_BIBLE_VERSE, sender.lastType)
            assertTrue(sender.lastPayload.contains("Let there be light"), sender.lastPayload)
            assertEquals(Slide.BLANK, engine.currentSlide.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a book the desktop sent without an id is still projected and scheduled by name`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(Desk(listOf(BibleBook(name = "Ruth", chapterTotal = 4)), chapterOne), sender)
        try {
            openChapterOne(vm)
            vm.toggleVerseSelection(0)

            vm.toggleProjecting()
            advanceUntilIdle()
            vm.selectVerse(1)
            advanceUntilIdle()
            assertTrue(sender.lastPayload.contains("Ruth"), sender.lastPayload)

            vm.addToSchedule()
            advanceUntilIdle()

            assertEquals(WsMessageType.ADD_TO_SCHEDULE, sender.lastType)
            assertTrue(sender.lastPayload.contains("Ruth"), sender.lastPayload)
            assertTrue(vm.scheduleAdded.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Presses with no chapter open ─────────────────────────────────────

    @Test
    fun `go live with a book open but no chapter does nothing`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(sender = sender)
        try {
            advanceUntilIdle()
            vm.selectBook(vm.books.value.first())

            vm.toggleProjecting()
            vm.addToSchedule()
            advanceUntilIdle()

            assertTrue(sender.calls.isEmpty())
            assertNull(vm.toastEvent.value, "no verse prompt where there are no verses")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a verse tap after the operator has moved to another book sends nothing`() = runVmTest {
        val sender = FakeWsSender()
        val vm = remoteVm(sender = sender)
        try {
            openChapterOne(vm)
            vm.toggleVerseSelection(0)
            vm.toggleProjecting()
            advanceUntilIdle()
            val before = sender.calls.size

            vm.selectBook(genesis)
            vm.selectVerse(2)
            advanceUntilIdle()

            assertEquals(before, sender.calls.size)
            assertEquals(0, vm.projectedVerseIndex.value, "the screen still shows what it showed")
        } finally {
            tearDown(vm)
        }
    }

    // ── Loading ──────────────────────────────────────────────────────────

    @Test
    fun `a book list request that fails after a newer one succeeded is not shown`() = runVmTest {
        val desk = Desk(listOf(genesis), chapterOne)
        val slow = CompletableDeferred<Result<List<BibleBook>>>()
        desk.bookAnswers.addLast(slow)
        val vm = remoteVm(desk)
        try {
            runCurrent()
            vm.refresh()
            advanceUntilIdle()
            assertEquals(listOf("Genesis"), vm.books.value.map { it.displayName })

            slow.complete(Result.failure(IllegalStateException("Connect timeout has expired")))
            advanceUntilIdle()

            assertNull(vm.error.value, "the abandoned request has nothing to say")
            assertFalse(vm.isLoading.value)
            assertEquals(listOf("Genesis"), vm.books.value.map { it.displayName })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `asking for the books while a reload is out asks again`() = runVmTest {
        val desk = Desk(listOf(genesis), chapterOne)
        val vm = remoteVm(desk)
        try {
            advanceUntilIdle()
            desk.bookAnswers.addLast(CompletableDeferred())

            vm.refresh()
            runCurrent()
            vm.loadBooks()
            advanceUntilIdle()

            assertEquals(3, desk.booksAsked)
            assertFalse(vm.isLoading.value)
            assertEquals(listOf("Genesis"), vm.books.value.map { it.displayName })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `refreshing an open chapter fetches it again`() = runVmTest {
        val desk = Desk(listOf(genesis), chapterOne)
        val vm = remoteVm(desk)
        try {
            openChapterOne(vm)
            assertEquals(1, desk.chaptersAsked)

            vm.refresh()
            advanceUntilIdle()

            assertEquals(2, desk.chaptersAsked)
            assertEquals(1, desk.booksAsked, "only the chapter is reloaded")
            assertEquals(3, vm.verses.value.size)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `refreshing the chapter grid has nothing to reload`() = runVmTest {
        val desk = Desk(listOf(genesis), chapterOne)
        val vm = remoteVm(desk)
        try {
            advanceUntilIdle()
            vm.selectBook(vm.books.value.first())

            vm.refresh()
            advanceUntilIdle()

            assertEquals(1, desk.booksAsked)
            assertEquals(0, desk.chaptersAsked)
            assertEquals("Genesis", vm.selectedBook.value?.displayName)
        } finally {
            tearDown(vm)
        }
    }

    // ── Navigating from the schedule ─────────────────────────────────────

    @Test
    fun `verses asked for from the schedule arrive selected once the chapter loads`() = runVmTest {
        val vm = remoteVm()
        try {
            advanceUntilIdle()

            vm.navigateToBookAndChapter("Genesis", 1, setOf(2, 3))
            advanceUntilIdle()

            assertEquals(setOf(1, 2), vm.selectedVerseIndices.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `verses the chapter does not have select nothing`() = runVmTest {
        val vm = remoteVm()
        try {
            advanceUntilIdle()

            vm.navigateToBookAndChapter("Genesis", 1, setOf(40))
            advanceUntilIdle()

            assertEquals(3, vm.verses.value.size)
            assertTrue(vm.selectedVerseIndices.value.isEmpty())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `demo verses the chapter does not have select nothing`() = runVmTest {
        val settings = AppSettings(InMemorySettingsStorage())
        val vm = BibleViewModel(settings, ServerEventService(settings), isDemoMode = true)
        try {
            advanceUntilIdle()

            vm.navigateToBookAndChapter(DemoData.books.first().displayName, 1, setOf(999))
            advanceUntilIdle()

            assertEquals(1, vm.selectedChapter.value)
            assertTrue(vm.selectedVerseIndices.value.isEmpty())
        } finally {
            tearDown(vm)
        }
    }

    // ── Standalone ───────────────────────────────────────────────────────

    private fun module() = """
        ##Title: King James Version
        1 Genesis 50
        -----
        B001C001V001 1 1 1 In the beginning God created the heavens and the earth.
        B001C001V002 1 1 2 Now the earth was formless and void.
    """.trimIndent()

    @Test
    fun `casting before the chapter has loaded puts nothing up`() = runVmTest {
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        bibles.install("en_KJV.spb", module())
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val sink = FakeOutputSink()
        val engine = StandaloneEngine(mode, SinkRegistry().apply { register(sink) }) { }
        val vm = BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = FakeWsSender(),
            isDemoMode = false,
            presenter = engine,
            mode = mode,
            catalog = BibleCatalog(mode, Desk(emptyList(), emptyList()), bibles, work = Dispatchers.Unconfined),
        )
        try {
            advanceUntilIdle()
            vm.selectBook(vm.books.value.first())
            vm.selectChapter(1)
            vm.toggleVerseSelection(0)

            vm.toggleProjecting()

            assertFalse(vm.isProjecting.value)
            assertTrue(sink.rendered.isEmpty(), "nothing should reach the screen")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `standalone adds a run of verses to the running order as a range`() = runVmTest {
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1_700_000_000_000 }
        bibles.install("en_KJV.spb", module())
        val mode = MutableStateFlow(AppMode.STANDALONE)
        val sender = FakeWsSender()
        val order = ServiceOrder(LibraryRepository(InMemoryFileStorage()) { 1_700_000_000_000 })
        val vm = BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = sender,
            isDemoMode = false,
            presenter = null,
            mode = mode,
            catalog = BibleCatalog(mode, Desk(emptyList(), emptyList()), bibles, work = Dispatchers.Unconfined),
            service = order,
        )
        try {
            advanceUntilIdle()
            vm.selectBook(vm.books.value.first())
            vm.selectChapter(1)
            advanceUntilIdle()
            vm.toggleMultiSelectMode()
            vm.toggleVerseSelection(0)
            vm.toggleVerseSelection(1)

            vm.addToSchedule()

            val entry = order.current.single()
            assertEquals("Genesis 1:1-2", entry.title)
            assertEquals("Genesis:1:1-2", entry.reference)
            assertEquals(ToastEvent.BibleAddedToSchedule("Genesis 1:1-2"), vm.toastEvent.value)
            assertTrue(sender.calls.isEmpty(), "nothing goes to a desktop")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a schedule row opens its book under any name the desktop gives it`() = runVmTest {
        val john = BibleBook(name = "Ioan", bookName = "Evanghelia dupa Ioan", chapterTotal = 21, bookId = 43)
        listOf("ioan", "evanghelia dupa ioan").forEach { asked ->
            val vm = remoteVm(Desk(listOf(genesis, john), chapterOne))
            try {
                vm.navigateToBookAndChapter(asked, 3)
                advanceUntilIdle()

                assertEquals(john, vm.selectedBook.value, asked)
                assertEquals(3, vm.selectedChapter.value)
            } finally {
                tearDown(vm)
            }
        }
    }

    @Test
    fun `a schedule row for a book this Bible does not have opens nothing`() = runVmTest {
        val vm = remoteVm()
        try {
            vm.navigateToBookAndChapter("Tobit", 3)
            advanceUntilIdle()

            assertNull(vm.selectedBook.value)
        } finally {
            tearDown(vm)
        }
    }
}
