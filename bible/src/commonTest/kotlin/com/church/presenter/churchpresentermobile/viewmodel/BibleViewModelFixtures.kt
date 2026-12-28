package com.church.presenter.churchpresentermobile.viewmodel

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
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

// The BibleViewModels that BibleViewModelTest and BibleViewModelFailuresTest are built on.

/** A BibleViewModel on the demo data, which short-circuits before any request. */
internal fun demoBibleVm(): BibleViewModel {
    val settings = AppSettings(InMemorySettingsStorage())
    return BibleViewModel(settings, ServerEventService(settings), isDemoMode = true)
}

/** [demoBibleVm] with the first demo book open at [chapter]. */
internal fun demoBibleVmInChapter(chapter: Int = 1): BibleViewModel {
    val vm = demoBibleVm()
    vm.selectBook(DemoData.books.first())
    vm.selectChapter(chapter)
    return vm
}

/**
 * A BibleViewModel on the real paths: reading from an injected catalog with Genesis 1 in it, the
 * projection actions through an injected service that sends over [ws].
 */
internal fun liveBibleVm(
    ws: FakeWsSender = FakeWsSender(),
    desktopWordsPerPage: StateFlow<Int> = MutableStateFlow(0),
): BibleViewModel {
    val settings = AppSettings(InMemorySettingsStorage())
    val reader = object : BibleReader {
        override suspend fun getBooks(): Result<List<BibleBook>> =
            Result.success(listOf(BibleBook(name = "Genesis", chapterTotal = 50, bookId = 1)))

        override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> =
            Result.success(
                listOf(
                    BibleVerse(verse = 1, text = "In the beginning"),
                    BibleVerse(verse = 2, text = "And the earth was without form"),
                    BibleVerse(verse = 3, text = "And God said, Let there be light"),
                ),
            )
    }
    val mode = MutableStateFlow(AppMode.REMOTE)
    return BibleViewModel(
        appSettings = settings,
        eventService = ws,
        isDemoMode = false,
        presenter = null,
        mode = mode,
        catalog = BibleCatalog(mode, reader, LocalBibleRepository(InMemoryFileStorage()) { 1L }),
        serviceFactory = { BibleService(it, ws, mockClient { respond("{}") }) },
        desktopWordsPerPage = desktopWordsPerPage,
    )
}

/** Opens the first book's first chapter and waits for its verses. */
internal suspend fun BibleViewModel.openFirstBibleChapter() {
    val book = books.first { it.isNotEmpty() }.first()
    selectBook(book)
    selectChapter(1)
    verses.first { it.isNotEmpty() }
}
