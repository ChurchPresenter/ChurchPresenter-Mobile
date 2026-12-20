package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelStore
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.LocalAnnouncement
import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.SettingsStorage
import com.church.presenter.churchpresentermobile.model.SyncOutcome
import com.church.presenter.churchpresentermobile.network.ApiConstants
import com.church.presenter.churchpresentermobile.network.BibleDownloadService
import com.church.presenter.churchpresentermobile.network.SongService
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The library's view models when a request hangs, fails without a reason, or storage refuses a write. */
class LibraryViewModelsInterruptedTest {

    private val catalogue = """
        {"song-book":[{"book-name":"Hymns","song-total":1,
        "songs":[{"id":1,"number":"1","title":"Amazing Grace"}]},
        {"book-name":" ","song-total":1,"songs":[{"id":2,"number":"2","title":"No book"}]}]}
    """.trimIndent()
    private val lyrics = """{"title":"Amazing Grace","text":"Amazing grace, how sweet the sound"}"""

    /** Settings whose store refuses every write once [full], as a phone with no space left does. */
    private class FullStorage(private val backing: InMemorySettingsStorage = InMemorySettingsStorage()) :
        SettingsStorage by backing {
        var full = false

        override fun putString(key: String, value: String) {
            check(!full) { "no space left" }
            backing.putString(key, value)
        }
    }

    private fun client(respondTo: suspend (path: String) -> String) =
        HttpClient(MockEngine { request -> respond(respondTo(request.url.encodedPath)) })

    private fun songSync(
        library: LibraryRepository = LibraryRepository(InMemoryFileStorage()) { 1_000L },
        settings: AppSettings = AppSettings(InMemorySettingsStorage()),
        respondTo: suspend (path: String) -> String,
    ) = LibrarySyncViewModel(library, settings, SongService(settings, FakeWsSender(), client(respondTo)))

    private fun answer(path: String) = if (path.endsWith("/songs")) catalogue else lyrics

    @Test
    fun askingForTheBooksTwiceAsksTheComputerOnce() = runVmTestUnconfined {
        val gate = CompletableDeferred<Unit>()
        var asked = 0
        val viewModel = songSync { path ->
            asked++
            gate.await()
            answer(path)
        }
        try {
            viewModel.loadBooks()
            viewModel.loadBooks()
            assertTrue(viewModel.isLoadingBooks.value)

            gate.complete(Unit)

            assertEquals(listOf("Hymns"), viewModel.books.first { it.isNotEmpty() }, "a blank book is not one")
            viewModel.isLoadingBooks.first { !it }
            assertEquals(1, asked)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aFailureWithNoReasonStillSaysSomething() = runVmTestUnconfined {
        val songs = songSync { throw IllegalStateException() }
        val settings = AppSettings(InMemorySettingsStorage())
        val bibles = BibleSyncViewModel(
            LocalBibleRepository(InMemoryFileStorage(), now = { 0L }),
            settings,
            BibleDownloadService(settings, client { throw IllegalStateException() }),
        )
        try {
            songs.loadBooks()
            bibles.loadChoices()

            assertTrue(songs.booksError.filterNotNull().first().isNotBlank())
            assertTrue(bibles.loadError.filterNotNull().first().isNotBlank())
            assertFalse(bibles.needsApiKey.value, "nothing said a key was missing")
        } finally {
            tearDown(songs, bibles)
        }
    }

    @Test
    fun aCopyTheComputerIsSlowToAnswerStillArrives() = runVmTestUnconfined {
        val gate = CompletableDeferred<Unit>()
        val library = LibraryRepository(InMemoryFileStorage()) { 1_000L }
        val storage = FullStorage()
        val viewModel = songSync(library, AppSettings(storage)) { path ->
            gate.await()
            storage.full = true
            answer(path)
        }
        try {
            viewModel.sync()
            gate.complete(Unit)

            assertIs<SyncOutcome.Success>(viewModel.outcome.filterNotNull().first())
            assertEquals(2, library.songs.size)
            assertEquals(2, viewModel.state.first { it.songCount > 0 }.songCount, "shown though it was not saved")
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aTranslationTheComputerIsSlowToSendStillArrives() = runVmTestUnconfined {
        val module = "##Title: King James Version\n1 Genesis 50\n-----\nB001C001V001 1 1 1 In the beginning."
        val gate = CompletableDeferred<Unit>()
        val settings = AppSettings(InMemorySettingsStorage())
        val repository = LocalBibleRepository(InMemoryFileStorage(), now = { 0L })
        val viewModel = BibleSyncViewModel(
            repository,
            settings,
            BibleDownloadService(
                settings,
                client { path ->
                    gate.await()
                    if (path.endsWith(ApiConstants.BIBLE_TRANSLATIONS_ENDPOINT)) """["en_KJV.spb"]""" else module
                },
            ),
        )
        try {
            viewModel.sync()
            assertNull(viewModel.outcome.value, "nothing is ticked, so nothing is copied")

            viewModel.loadChoices()
            gate.complete(Unit)
            viewModel.choices.first { it.isNotEmpty() }
            viewModel.toggle("en_KJV.spb")
            viewModel.sync()
            viewModel.outcome.filterNotNull().first()
            viewModel.loadChoices()

            assertTrue(viewModel.choices.first { it.isNotEmpty() }.single().isInstalled)
            assertEquals(1, repository.index.value.bibles.size)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aSecondWipeWaitsItsTurnAndAFullPhoneDoesNotStopTheFirst() = runVmTestUnconfined {
        val storage = FullStorage()
        val files = InMemoryFileStorage()
        val library = LibraryRepository(files) { 1_000L }
        library.upsertSong(LocalSong(id = "s1", title = "Amazing Grace"))
        library.upsertAnnouncement(LocalAnnouncement(id = "n1", title = "Working bee"))
        val viewModel = LibraryClearViewModel(library, LocalBibleRepository(files, now = { 0L }), AppSettings(storage))
        storage.full = true
        try {
            viewModel.clearSongs()
            if (viewModel.isClearing.value) viewModel.clearEverything()

            assertEquals(ClearOutcome.SONGS, viewModel.outcome.filterNotNull().first())
            assertTrue(library.songs.isEmpty())
            assertEquals(1, library.announcements.size, "the second wipe was not started")
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun movesOffTheEndAndSplitsOfNothingLeaveTheSongAlone() {
        val library = LibraryRepository(InMemoryFileStorage()) { 1_000L }
        val viewModel = LibraryEditorViewModel(library)
        viewModel.editSong(null)
        viewModel.setSectionText(0, "One\n\n\n\n")
        val before = viewModel.song.value

        viewModel.moveSectionUp(0)
        viewModel.moveSectionDown(0)
        viewModel.moveSectionUp(5)
        viewModel.moveSectionDown(-1)
        viewModel.splitSection(0)
        viewModel.splitSection(5)

        assertEquals(before, viewModel.song.value)
    }

    @Test
    fun leavingTheLibraryClosesTheConnectionsItOpened() = runVmTestUnconfined {
        val settings = AppSettings(InMemorySettingsStorage())
        val songs = client { answer(it) }
        val bibles = client { "[]" }
        val store = ViewModelStore()
        store.put(
            "songs",
            LibrarySyncViewModel(
                LibraryRepository(InMemoryFileStorage()) { 1_000L },
                settings,
                SongService(settings, FakeWsSender(), songs),
            ),
        )
        store.put(
            "bibles",
            BibleSyncViewModel(
                LocalBibleRepository(InMemoryFileStorage(), now = { 0L }),
                settings,
                BibleDownloadService(settings, bibles),
            ),
        )
        assertTrue(songs.isActive && bibles.isActive)

        store.clear()

        songs.coroutineContext.job.join()
        bibles.coroutineContext.job.join()
        assertFalse(songs.isActive || bibles.isActive)
    }

    @Test
    fun aBibleResultCanBePutAway() = runVmTestUnconfined {
        val settings = AppSettings(InMemorySettingsStorage())
        val viewModel = BibleSyncViewModel(
            LocalBibleRepository(InMemoryFileStorage(), now = { 0L }),
            settings,
            BibleDownloadService(
                settings,
                client { if (it.endsWith(ApiConstants.BIBLE_TRANSLATIONS_ENDPOINT)) """["en_KJV.spb"]""" else "junk" },
            ),
        )
        try {
            viewModel.loadChoices()
            viewModel.choices.first { it.isNotEmpty() }
            viewModel.toggle("en_KJV.spb")
            viewModel.sync()
            viewModel.outcome.filterNotNull().first()

            viewModel.dismissOutcome()

            assertNull(viewModel.outcome.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun songsSharingANumberInABookAreListedByTitle() {
        val library = LibraryRepository(InMemoryFileStorage()) { 1_000L }
        listOf("Be Thou My Vision", "Amazing Grace").forEachIndexed { i, title ->
            library.upsertSong(LocalSong(id = "s$i", number = "7", title = title, bookName = "Hymns"))
        }
        val viewModel = LibraryViewModel(library)

        viewModel.setSongbook("Hymns")

        assertEquals(listOf("Amazing Grace", "Be Thou My Vision"), viewModel.visibleSongs().map { it.title })
    }
}
