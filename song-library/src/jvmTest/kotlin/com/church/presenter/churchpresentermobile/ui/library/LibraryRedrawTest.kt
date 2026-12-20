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
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.ContentOrigin
import com.church.presenter.churchpresentermobile.model.LibraryData
import com.church.presenter.churchpresentermobile.model.LocalAnnouncement
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The library's screens drawn a second time with something different.
 *
 * The shell redraws them on every tab switch, rotation and settings save, handing over new callbacks
 * each time. One that kept the first would open the wrong editor, or close nothing.
 */
@OptIn(ExperimentalTestApi::class)
class LibraryRedrawTest {

    private val notice = LocalAnnouncement(id = "n1", title = "Working bee", body = "Saturday")

    private fun settings(host: String) = AppSettings(InMemorySettingsStorage()).apply { this.host = host }

    @Test
    fun theListUsesTheCallbacksItWasLastGiven() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()), notices = listOf(notice))
        val bibles = biblesWith("King James Version")
        val sender = FakeWsSender()
        val edited = mutableListOf<String>()
        var pass by mutableStateOf(1)
        showScreen {
            val now = pass
            LibraryScreen(
                repository = repository,
                bibles = bibles,
                settings = settings("10.0.0.$now"),
                sender = sender,
                onEditSong = { edited += "song $it in $now" },
                onEditAnnouncement = { edited += "notice $it in $now" },
                addressForm = { Text("form $now") },
            )
        }
        pass = 2
        waitForIdle()

        click(LibraryTags.rowEdit("s1"))
        click(LibraryTags.rowEdit("n1"))
        click(LibraryTags.SYNC_CHIP)

        assertEquals(listOf("song s1 in 2", "notice n1 in 2"), edited)
        awaitThat { isShowing("form 2") }
    }

    @Test
    fun anotherLibraryReplacesTheOneInTheEditor() = runComposeUiTest {
        var songId by mutableStateOf<String?>("s1")
        var closed = ""
        val repository = libraryOf(songs = listOf(amazingGrace(), song("s2", "7", "In Christ Alone")))
        showScreen {
            val now = songId
            SongEditorScreen(
                repository = repository,
                songId = now,
                onClose = { closed = "closed $now" },
                output = { Text("output for $now") },
            )
        }
        awaitThat { isShowing("Amazing Grace") }

        songId = "s2"

        awaitThat { isShowing("In Christ Alone") }
        click(LibraryTags.CANCEL)
        assertEquals("closed s2", closed)
    }

    @Test
    fun anotherNoticeReplacesTheOneInTheEditor() = runComposeUiTest {
        var id by mutableStateOf<String?>("n1")
        var closed = ""
        val repository = libraryOf(notices = listOf(notice, notice.copy(id = "n2", title = "Picnic")))
        showScreen {
            val now = id
            AnnouncementEditorScreen(repository, announcementId = now, onClose = { closed = "closed $now" })
        }
        awaitThat { isShowing("Working bee") }

        id = "n2"

        awaitThat { isShowing("Picnic") }
        click(LibraryTags.CANCEL)
        assertEquals("closed n2", closed)
    }

    @Test
    fun aRowFollowsTheSongItShows() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()), notices = listOf(notice))
        showLibrary(repository)
        assertTrue(isShowing("Amazing Grace"))

        repository.upsertSong(amazingGrace().copy(title = "How Sweet the Sound", author = "John Newton"))
        repository.upsertAnnouncement(notice.copy(title = "", body = "Bring gloves"))

        awaitThat { isShowing("How Sweet the Sound") && isShowing("John Newton") && isShowing("Bring gloves") }
        assertFalse(isShowing("Working bee"))
    }

    @Test
    fun eachCallbackCanChangeOnItsOwn() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()), notices = listOf(notice))
        val bibles = biblesWith("King James Version")
        val settings = settings("10.0.0.1")
        val sender = FakeWsSender()
        val edited = mutableListOf<String>()
        var onSong by mutableStateOf<(String?) -> Unit>({ edited += "old song" })
        var onNotice by mutableStateOf<(String?) -> Unit>({ edited += "old notice" })
        var form by mutableStateOf<@Composable () -> Unit>({ Text("old form") })
        showScreen { LibraryScreen(repository, bibles, settings, sender, onSong, onNotice, form) }

        onSong = { edited += "new song" }
        waitForIdle()
        click(LibraryTags.rowEdit("s1"))
        click(LibraryTags.rowEdit("n1"))
        onNotice = { edited += "new notice" }
        waitForIdle()
        click(LibraryTags.rowEdit("n1"))
        form = { Text("new form") }
        waitForIdle()
        click(LibraryTags.SYNC_CHIP)

        assertEquals(listOf("new song", "old notice", "new notice"), edited)
        awaitThat { isShowing("new form") }
    }

    private fun ComposeUiTest.press(label: String) =
        onNode(hasText(label) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)

    @Test
    fun anEmptyLibrarysTwoWaysInFollowTheLatestCallbacks() = runComposeUiTest {
        val written = mutableListOf<String>()
        var onSong by mutableStateOf<(String?) -> Unit>({ written += "old" })
        val repository = libraryOf()
        val bibles = biblesWith("King James Version")
        val settings = settings("10.0.0.1")
        val sender = FakeWsSender()
        showScreen { LibraryScreen(repository, bibles, settings, sender, onSong, {}, { Text("form") }) }

        onSong = { written += "new" }
        waitForIdle()
        press("Write one myself")
        press("Copy from your computer")

        assertEquals(listOf("new"), written)
        awaitThat { isShowing("form") && exists(LibraryTags.SYNC_BUTTON) }
    }

    @Test
    fun aRowsOriginFollowsTheSong() = runComposeUiTest {
        // Put in whole, as a copy does: saving to the repository would mark the song as edited here.
        val copied = amazingGrace().copy(origin = ContentOrigin.DESKTOP)
        val files = InMemoryFileStorage()
        val repository = LibraryRepository(files)
        repository.replaceAll(LibraryData(songs = listOf(copied)))
        showLibrary(repository)
        assertTrue(exists(LibraryTags.rowOrigin("s1")))

        repository.upsertSong(copied.copy(title = "Edited here", origin = ContentOrigin.LOCAL_OVERRIDE))
        awaitThat { isShowing("Edited here") }
        assertTrue(exists(LibraryTags.rowOrigin("s1")))
        repository.deleteSong("s1")
        repository.upsertSong(amazingGrace())

        awaitThat { isShowing("Amazing Grace") && !exists(LibraryTags.rowOrigin("s1")) }
    }
}
