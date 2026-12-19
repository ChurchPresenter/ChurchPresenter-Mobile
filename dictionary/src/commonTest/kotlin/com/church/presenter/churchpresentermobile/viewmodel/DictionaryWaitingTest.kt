package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.network.DictionaryService
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** While the desktop has not answered yet, nothing may claim that it has. */
class DictionaryWaitingTest {

    private val genesis = BibleBook(name = "Genesis", chapterTotal = 50)
    private val approval = CompletableDeferred<Result<Unit>>()
    private val books = CompletableDeferred<List<BibleBook>>()
    private val verses = CompletableDeferred<List<BibleVerse>>()

    private val desktop = object : WsSender {
        override suspend fun sendAction(type: String, payloadJson: String, fireAndForget: Boolean) = approval.await()
    }

    private val bible = object : DictionaryBible {
        override suspend fun getBooks() = Result.success(books.await())
        override suspend fun getChapter(bookNumber: Int, chapter: Int) = Result.success(verses.await())
        override fun closeClient() = Unit
    }

    private fun viewModel(sender: WsSender = FakeWsSender()) = DictionaryViewModel(
        appSettings = AppSettings(InMemorySettingsStorage()),
        eventService = sender,
        serviceFactory = { DictionaryService(it, sender, mockClient { respond(ENTRIES) }) },
        bibleServiceFactory = { bible },
    )

    @Test
    fun anEntryIsNotLiveUntilTheDesktopApproves() = runVmTestUnconfined {
        val vm = viewModel(desktop)
        try {
            vm.selectEntry(vm.entries.first { it.isNotEmpty() }.first())
            vm.projectSelected()
            assertNull(vm.projectedNumber.value)

            approval.complete(Result.success(Unit))

            assertEquals("H1", vm.projectedNumber.first { it != null })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun anEntryIsNotInTheScheduleUntilTheDesktopApproves() = runVmTestUnconfined {
        val vm = viewModel(desktop)
        try {
            vm.selectEntry(vm.entries.first { it.isNotEmpty() }.first())
            vm.addSelectedToSchedule()
            assertFalse(vm.scheduleAdded.value)

            approval.complete(Result.success(Unit))

            assertTrue(vm.scheduleAdded.first { it })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun theReferenceFilterFillsInAsASlowDesktopAnswers() = runVmTestUnconfined {
        val vm = viewModel()
        try {
            assertTrue(vm.books.value.isEmpty())
            books.complete(listOf(genesis))
            vm.setRefBook(vm.books.first { it.isNotEmpty() }.first())

            vm.setRefChapter(1)
            assertEquals(0, vm.refVerseCount.value)
            verses.complete(List(31) { BibleVerse(verse = it + 1, text = "") })

            assertEquals(31, vm.refVerseCount.first { it > 0 })
        } finally {
            tearDown(vm)
        }
    }

    private companion object {
        const val ENTRIES = """[{"number":"H1","word":"ab"}]"""
    }
}
