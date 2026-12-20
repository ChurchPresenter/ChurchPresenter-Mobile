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
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Every Bible action sent to a desktop that takes its time, and then agrees or refuses. */
class BibleViewModelSlowDesktopTest {

    private object Desk : BibleReader {
        override suspend fun getBooks(): Result<List<BibleBook>> {
            delay(SLOW_MS)
            return Result.success(listOf(BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)))
        }

        override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> {
            delay(SLOW_MS)
            return Result.success(
                listOf(BibleVerse(verse = 1, text = "In the beginning"), BibleVerse(verse = 2, text = "And the earth")),
            )
        }
    }

    private class Slow(var answer: Result<Unit> = Result.success(Unit)) : WsSender {
        val sent = mutableListOf<String>()

        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean): Result<Unit> {
            sent += type
            delay(SLOW_MS)
            return answer
        }
    }

    private val refused = Result.failure<Unit>(IllegalStateException("no"))

    private fun vm(
        sender: WsSender,
        mode: AppMode = AppMode.REMOTE,
        bibles: LocalBibleRepository? = LocalBibleRepository(InMemoryFileStorage()) { 1L },
        withScreen: Boolean = false,
    ): BibleViewModel {
        val modes = MutableStateFlow(mode)
        return BibleViewModel(
            appSettings = AppSettings(InMemorySettingsStorage()),
            eventService = sender,
            presenter = if (withScreen) StandaloneEngine(modes, SinkRegistry()) else null,
            mode = modes,
            catalog = BibleCatalog(modes, Desk, bibles),
            serviceFactory = { BibleService(it, sender, mockClient { respond("{}") }) },
        )
    }

    private fun TestScope.open(vm: BibleViewModel) {
        advanceUntilIdle()
        vm.selectBook(vm.books.value.first())
        vm.selectChapter(1)
        advanceUntilIdle()
    }

    /** Runs [body] against a desktop that agrees, and again against one that refuses. */
    private fun eitherAnswer(body: TestScope.(BibleViewModel, Slow, agrees: Boolean) -> Unit) = runVmTest {
        listOf(true, false).forEach { agrees ->
            val sender = Slow()
            val vm = vm(sender)
            try {
                open(vm)
                vm.toggleVerseSelection(0)
                vm.toggleProjecting()
                advanceUntilIdle()
                vm.toastShown()
                sender.sent.clear()
                sender.answer = if (agrees) Result.success(Unit) else refused
                body(vm, sender, agrees)
            } finally {
                tearDown(vm)
            }
        }
    }

    @Test
    fun `holding keeps the flag the operator set whatever the desktop says`() = eitherAnswer { vm, sender, _ ->
        vm.toggleHold()
        advanceUntilIdle()

        assertTrue(vm.isHolding.value)
        assertEquals(listOf(WsMessageType.BIBLE_HOLD), sender.sent)
    }

    @Test
    fun `clearing takes this screen down at once`() = eitherAnswer { vm, sender, _ ->
        vm.clearDisplay()
        assertFalse(vm.isProjecting.value, "not once the desktop gets round to it")
        advanceUntilIdle()

        assertFalse(vm.isProjecting.value)
        assertEquals(listOf(WsMessageType.CLEAR), sender.sent)
    }

    @Test
    fun `stopping clears the desktop once`() = eitherAnswer { vm, sender, _ ->
        vm.toggleProjecting()
        vm.toggleProjecting()
        advanceUntilIdle()

        assertFalse(vm.isProjecting.value)
        assertEquals(listOf(WsMessageType.CLEAR), sender.sent)
    }

    @Test
    fun `moving to the next verse complains only when refused`() = eitherAnswer { vm, sender, agrees ->
        vm.selectVerse(1)
        assertEquals(1, vm.projectedVerseIndex.value)
        advanceUntilIdle()

        assertEquals(listOf(WsMessageType.SELECT_BIBLE_VERSE), sender.sent)
        if (agrees) assertNull(vm.toastEvent.value) else assertIs<ToastEvent.FailedToProjectBible>(vm.toastEvent.value)
    }

    @Test
    fun `adding reloads the schedule only once the desktop has it`() = eitherAnswer { vm, _, agrees ->
        vm.addToSchedule()
        assertEquals(0, vm.scheduleRefreshTrigger.value)
        advanceUntilIdle()

        assertEquals(agrees, vm.scheduleAdded.value)
        assertEquals(if (agrees) 1 else 0, vm.scheduleRefreshTrigger.value)
    }

    @Test
    fun `tapping the half already up in remote takes the verse out of the selection`() = eitherAnswer { vm, _, _ ->
        // The desktop shows a verse whole, so there is no half on a screen here to ask about.
        assertNull(vm.projectedHalf.value)
        vm.selectVerseHalf(0, 0)
        advanceUntilIdle()

        assertTrue(vm.selectedVerseIndices.value.isEmpty())
    }

    @Test
    fun `with a screen of its own the remote phone still follows the verse on it`() = runVmTest {
        val sender = Slow()
        val vm = vm(sender, withScreen = true)
        try {
            open(vm)
            vm.toggleVerseSelection(1)
            vm.toggleProjecting()
            advanceUntilIdle()
            assertEquals(1, vm.projectedVerseIndex.value)

            vm.selectVerse(0)
            advanceUntilIdle()

            assertEquals(0, vm.projectedVerseIndex.value)
            assertEquals(List(2) { WsMessageType.SELECT_BIBLE_VERSE }, sender.sent)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `with nowhere to keep Bibles the desktop is always the one asked`() = runVmTest {
        val vm = vm(Slow(), bibles = null)
        try {
            open(vm)

            assertFalse(vm.hasNoLocalBibles.value)
            assertEquals(listOf("In the beginning", "And the earth"), vm.verses.value.map { it.displayText })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `standalone with no screen to drive still asks for the verse to go up`() = runVmTest {
        val sender = Slow()
        val bibles = LocalBibleRepository(InMemoryFileStorage()) { 1L }
        bibles.install(
            "en_KJV.spb",
            "##Title:\tKing James Version\n##Abbreviation:\tKJV\n1\tGenesis\t50\n-----\n" +
                "B001C001V001\t1\t1\t1\tIn the beginning\n",
        )
        val vm = vm(sender, AppMode.STANDALONE, bibles)
        try {
            advanceUntilIdle()
            vm.selectBook(vm.books.value.first())
            vm.selectChapter(1)
            vm.verses.first { it.isNotEmpty() }
            vm.toggleVerseSelection(0)

            vm.toggleProjecting()
            advanceUntilIdle()

            assertEquals(listOf(WsMessageType.SELECT_BIBLE_VERSE), sender.sent)
            assertTrue(vm.isProjecting.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a demo moves the screen on this device and sends nothing`() = runVmTest {
        val sender = Slow()
        val modes = MutableStateFlow(AppMode.REMOTE)
        val engine = StandaloneEngine(modes, SinkRegistry())
        val settings = AppSettings(InMemorySettingsStorage())
        val vm = BibleViewModel(settings, sender, isDemoMode = true, presenter = engine, mode = modes)
        try {
            vm.selectBook(DemoData.books.first())
            vm.selectChapter(1)
            advanceUntilIdle()
            vm.toggleVerseSelection(1)
            vm.toggleProjecting()
            assertTrue(vm.isProjecting.value)

            vm.selectVerse(0)
            vm.toggleHold()
            vm.toggleProjecting()
            advanceUntilIdle()

            assertFalse(vm.isProjecting.value)
            assertTrue(sender.sent.isEmpty())
        } finally {
            tearDown(vm)
        }
    }

    private companion object {
        const val SLOW_MS = 100L
    }
}
