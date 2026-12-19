package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelStore
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.network.DictionaryFilter
import com.church.presenter.churchpresentermobile.network.DictionaryService
import com.church.presenter.churchpresentermobile.testutil.FakeBible
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What the operator reads when a request cannot be made, or fails without saying why. */
class DictionaryFailuresTest {

    private class Silent : Exception()

    private val mistyped = "not a host:port"
    private val settings = AppSettings(InMemorySettingsStorage())
    private val sender = FakeWsSender()
    private val genesis = BibleBook(name = "Genesis", chapterTotal = 50)
    private val bible = FakeBible(books = { listOf(genesis) }, verses = { 3 })
    private val client = mockClient { path ->
        val entry = """{"number":"H1","word":"ab"}"""
        respond(if (path.endsWith("/dictionary")) "[$entry]" else entry)
    }

    private fun viewModel() = DictionaryViewModel(
        appSettings = settings,
        eventService = sender,
        serviceFactory = { DictionaryService(it, sender, client) },
        bibleServiceFactory = { bible },
    )

    @Test
    fun anAddressNoRequestCanBeBuiltFromIsReported() = runVmTestUnconfined {
        settings.host = mistyped
        // The tab's own connection, not a fake one: the address fails before anything is sent.
        val vm = DictionaryViewModel(settings, sender, bibleServiceFactory = { bible })
        try {
            assertNotNull(vm.error.first { it != null })
            vm.selectByNumber("H1")
            assertTrue(vm.actionError.first { it != null }.orEmpty().startsWith("Couldn't open H1"))
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun anActionThatFailsWithoutAReasonStillSaysSo() = runVmTestUnconfined {
        sender.failWith(Silent())
        val vm = viewModel()
        try {
            vm.selectEntry(vm.entries.first { it.isNotEmpty() }.first())

            vm.projectSelected()
            assertEquals("Failed to project", vm.actionError.first { it != null })
            vm.clearActionError()
            vm.addSelectedToSchedule()
            assertEquals("Failed to add to schedule", vm.actionError.first { it != null })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun versesThatCannotBeFetchedLeaveTheSectionOut() = runVmTestUnconfined {
        val vm = viewModel()
        try {
            val entry = vm.entries.first { it.isNotEmpty() }.first()
            settings.host = mistyped

            vm.selectEntry(entry)

            assertFalse(vm.appearsInLoading.first { !it })
            assertNull(vm.appearsIn.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun withNoDesktopNothingIsAsked() = runVmTestUnconfined {
        AppModeHolder.set(settings, AppMode.CALENDAR)
        val vm = viewModel()
        try {
            vm.setFilter(DictionaryFilter.GREEK)

            assertTrue(vm.books.value.isEmpty())
            assertFalse(vm.isLoading.value)
        } finally {
            tearDown(vm)
            AppModeHolder.resetForTest()
        }
    }

    @Test
    fun closingTheTabClosesBothConnections() = runVmTestUnconfined {
        val store = ViewModelStore()
        store.put("dictionary", viewModel())

        store.clear()

        assertFalse(client.isActive)
        assertTrue(bible.closed)
    }
}
