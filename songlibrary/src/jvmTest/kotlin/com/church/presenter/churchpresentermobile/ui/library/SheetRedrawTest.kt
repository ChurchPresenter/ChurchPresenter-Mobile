package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.network.SongService
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.viewmodel.LibraryShareViewModel
import com.church.presenter.churchpresentermobile.viewmodel.LibrarySyncViewModel
import io.ktor.client.engine.mock.respond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * An open sheet or editor that is handed something new while it is on screen.
 *
 * Each part is changed on its own, because a sheet can follow one of them and still hold on to
 * another: the shell hands over new callbacks on every redraw, and the old ones act on a screen
 * that is gone.
 */
@OptIn(ExperimentalTestApi::class)
class SheetRedrawTest {

    private fun emptyLibrary() = LibraryRepository(InMemoryFileStorage()) { 1_000L }

    private fun settings() = AppSettings(InMemorySettingsStorage())

    private fun ComposeUiTest.closeSheet() =
        onNode(hasContentDescription("Close sheet") and hasClickAction())
            .performSemanticsAction(SemanticsActions.OnClick)

    private fun exported(): String =
        LibraryShareViewModel(libraryOf(songs = listOf(amazingGrace()))).exportText()

    private fun songSync(repository: LibraryRepository, book: String): LibrarySyncViewModel {
        val settings = settings()
        val body = """{"song-book":[{"book-name":"$book","song-total":1,
            "songs":[{"id":1,"number":"1","title":"Amazing Grace"}]}]}"""
        val lyrics = """{"title":"Amazing Grace","text":"Amazing grace, how sweet the sound"}"""
        val client = mockClient { path -> respond(if (path.endsWith("/songs")) body else lyrics) }
        return LibrarySyncViewModel(repository, settings, SongService(settings, FakeWsSender(), client))
    }

    @Test
    fun theShareSheetImportsIntoTheLibraryItNowShows() = runComposeUiTest {
        val first = emptyLibrary()
        val second = emptyLibrary()
        var viewModel by mutableStateOf(LibraryShareViewModel(first))
        var onMessage by mutableStateOf<(String) -> Unit>({})
        showScreen { ShareSheetContent(viewModel = viewModel, onMessage = onMessage) }

        onMessage = { }
        waitForIdle()
        click(LibraryTags.SHARE_IMPORT)
        viewModel = LibraryShareViewModel(second).apply { onFilePicked(exported(), "library.cpset") }
        awaitThat { exists(LibraryTags.SHARE_PREVIEW) }
        click(LibraryTags.shareResolve("confirm"))

        awaitThat { second.library.value.songs.size == 1 && exists(LibraryTags.SHARE_RESULT) }
        assertTrue(first.library.value.songs.isEmpty())
    }

    @Test
    fun theShareSheetClosesWithTheCallbackItWasLastGiven() = runComposeUiTest {
        val repository = emptyLibrary()
        var closed = ""
        var onDismiss by mutableStateOf({ closed = "old" })
        var onMessage by mutableStateOf<(String) -> Unit>({})
        showScreen { ShareSheet(repository = repository, onDismiss = onDismiss, onMessage = onMessage) }
        awaitThat { exists(LibraryTags.SHARE_EXPORT) }

        onMessage = { }
        waitForIdle()
        onDismiss = { closed = "new" }
        waitForIdle()
        closeSheet()

        awaitThat { closed.isNotEmpty() }
        assertEquals("new", closed)
    }

    @Test
    fun aWipeTellsTheSenderTheSheetWasLastGiven() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()))
        val bibles = biblesWith("King James Version")
        val settings = settings()
        val old = FakeWsSender()
        val new = FakeWsSender()
        var closed = ""
        var sender by mutableStateOf(old)
        var onDismiss by mutableStateOf({ closed = "old" })
        showScreen { ClearContentSheet(repository, bibles, settings, sender, onDismiss) }
        awaitThat { exists(LibraryTags.CLEAR_SONGS) }

        sender = new
        waitForIdle()
        onDismiss = { closed = "new" }
        waitForIdle()
        click(LibraryTags.CLEAR_SONGS)
        click(LibraryTags.CLEAR_CONFIRM)
        awaitThat { exists(LibraryTags.CLEAR_OUTCOME) && new.calls.isNotEmpty() }
        click(LibraryTags.CLEAR_BIBLES)
        click(LibraryTags.CLEAR_CONFIRM)
        awaitThat { exists(LibraryTags.CLEAR_NONE) && new.calls.size == 2 }
        closeSheet()

        awaitThat { closed == "new" }
        assertTrue(old.calls.isEmpty())
    }

    @Test
    fun theSongCopyFollowsItsViewModelAndItsWayOut() = runComposeUiTest {
        val first = emptyLibrary()
        val second = emptyLibrary()
        val settings = settings()
        val sender = FakeWsSender()
        var closed = ""
        var viewModel by mutableStateOf(songSync(first, "Hymns"))
        var onDone by mutableStateOf({ closed = "old" })
        showScreen { SongSyncSection(first, settings, sender, onDone, viewModel) }
        click(LibraryTags.syncScope(1))
        awaitThat { exists(LibraryTags.syncBook("Hymns")) }

        onDone = { closed = "new" }
        waitForIdle()
        viewModel = songSync(second, "Choruses")
        waitForIdle()
        click(LibraryTags.syncScope(1))
        awaitThat { exists(LibraryTags.syncBook("Choruses")) && !exists(LibraryTags.syncBook("Hymns")) }
        click(LibraryTags.syncBook("Choruses"))
        click(LibraryTags.syncBook("Choruses"))
        click(LibraryTags.SYNC_BUTTON)
        awaitThat { exists(LibraryTags.SYNC_OUTCOME) }
        click(LibraryTags.SYNC_BUTTON)

        assertEquals("new", closed)
        assertEquals(1, second.library.value.songs.size)
        assertTrue(first.library.value.songs.isEmpty())
    }

    @Test
    fun theCopySheetShowsTheNewAddressFormAndClosesTheNewWay() = runComposeUiTest {
        val repository = emptyLibrary()
        val bibles = biblesWith("King James Version")
        val settings = settings()
        var closed = ""
        var sender by mutableStateOf(FakeWsSender())
        var form by mutableStateOf<@Composable () -> Unit>({ Text("old form") })
        var onDismiss by mutableStateOf({ closed = "old" })
        showScreen { SyncSheet(repository, bibles, settings, sender, form, onDismiss = onDismiss) }
        awaitThat { isShowing("old form") }

        sender = FakeWsSender()
        waitForIdle()
        form = { Text("new form") }
        awaitThat { isShowing("new form") }
        onDismiss = { closed = "new" }
        waitForIdle()
        closeSheet()

        awaitThat { closed == "new" }
    }

    @Test
    fun aConfirmedDeleteUsesTheCallbackLastGiven() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()))
        val bibles = biblesWith("King James Version")
        val settings = settings()
        val sender = FakeWsSender()
        val overlays = LibraryOverlays()
        val deleted = mutableListOf<String>()
        var onDelete by mutableStateOf<(String, Boolean) -> Unit>({ _, _ -> deleted += "old" })
        showScreen {
            LibrarySheets(overlays, repository, bibles, settings, sender, addressForm = {}, onDelete = onDelete)
        }
        overlays.pendingDelete = "s1" to true
        awaitThat { exists(LibraryTags.DELETE_CONFIRM) }

        onDelete = { id, isSong -> deleted += "$id song=$isSong" }
        waitForIdle()
        overlays.pendingDelete = "n1" to false
        waitForIdle()
        click(LibraryTags.DELETE_CONFIRM)

        assertEquals(listOf("n1 song=false"), deleted)
        awaitThat { overlays.pendingDelete == null && !exists(LibraryTags.DELETE_CONFIRM) }
    }

    @Test
    fun theSongEditorDrawsTheNewOutputAndDiscardsTheNewWay() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()))
        var closed = ""
        var output by mutableStateOf<@Composable (Slide) -> Unit>({ Text("old output") })
        var onClose by mutableStateOf({ closed = "old" })
        showScreen { SongEditorScreen(repository, songId = "s1", onClose = onClose, output = output) }
        awaitThat { isShowing("Amazing Grace") }
        type(LibraryTags.FIELD_TITLE, "Something else")

        output = { Text("new output") }
        awaitThat { isShowing("new output") }
        click(LibraryTags.CANCEL)
        awaitThat { exists(LibraryTags.DISCARD) }
        onClose = { closed = "new" }
        waitForIdle()
        click(LibraryTags.DISCARD)

        assertEquals("new", closed)
    }

    @Test
    fun theNoticeEditorDiscardsTheNewWay() = runComposeUiTest {
        val repository = emptyLibrary()
        var closed = ""
        var onClose by mutableStateOf({ closed = "old" })
        showScreen { AnnouncementEditorScreen(repository, announcementId = null, onClose = onClose) }
        awaitThat { exists(LibraryTags.FIELD_BODY) }
        type(LibraryTags.FIELD_BODY, "Working bee")
        click(LibraryTags.CANCEL)
        awaitThat { exists(LibraryTags.DISCARD) }

        onClose = { closed = "new" }
        waitForIdle()
        click(LibraryTags.DISCARD)

        assertEquals("new", closed)
    }

    @Test
    fun aSecondFileReplacesThePreviewOfTheFirst() = runComposeUiTest {
        val mine = amazingGrace().copy(title = "My arrangement")
        val viewModel = LibraryShareViewModel(libraryOf(songs = listOf(mine)))
        showScreen { ShareSheetContent(viewModel = viewModel, onMessage = {}) }
        viewModel.onFilePicked("In Christ alone my hope is found", "In Christ Alone.txt")
        awaitThat { exists(LibraryTags.shareResolve("confirm")) }

        viewModel.onFilePicked(exported(), "library.cpset")
        awaitThat { exists(LibraryTags.shareResolve("replace")) && !exists(LibraryTags.shareResolve("confirm")) }
        viewModel.onFilePicked("In Christ alone my hope is found", "In Christ Alone.txt")

        awaitThat { exists(LibraryTags.shareResolve("confirm")) && !exists(LibraryTags.shareResolve("replace")) }
    }

    @Test
    fun aNoticeCanBeKeptAfterAskingToLeave() = runComposeUiTest {
        var closed = false
        showScreen { AnnouncementEditorScreen(emptyLibrary(), announcementId = null, onClose = { closed = true }) }
        awaitThat { exists(LibraryTags.FIELD_BODY) }
        type(LibraryTags.FIELD_BODY, "Working bee")
        click(LibraryTags.CANCEL)
        awaitThat { exists(LibraryTags.KEEP_EDITING) }

        click(LibraryTags.KEEP_EDITING)

        awaitThat { !exists(LibraryTags.DISCARD) }
        assertTrue(isShowing("Working bee") && !closed)
    }
}
