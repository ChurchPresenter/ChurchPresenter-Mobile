package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.IncomingFile
import com.church.presenter.churchpresentermobile.IncomingFiles
import com.church.presenter.churchpresentermobile.SyncRequestHandler
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What opens over the library without the operator tapping it, and pickers closed without a choice. */
@OptIn(ExperimentalTestApi::class)
class LibraryArrivalsTest {

    @BeforeTest
    fun nothingWaiting() {
        IncomingFiles.take()
        SyncRequestHandler.consume()
    }

    @AfterTest
    fun leaveNothingWaiting() = nothingWaiting()

    private fun ComposeUiTest.openShare() {
        showLibrary(libraryOf(songs = listOf(amazingGrace())))
        click(LibraryTags.SHARE_CHIP)
        awaitThat { exists(LibraryTags.SHARE_IMPORT) }
    }

    @Test
    fun aFileHandedOverByAnotherAppIsPreviewed() = runComposeUiTest {
        val repository = libraryOf()
        showLibrary(repository)

        val lyrics = "In Christ alone my hope is found".encodeToByteArray()
        IncomingFiles.offer(listOf(IncomingFile("In Christ Alone.txt", lyrics)))

        awaitThat { exists(LibraryTags.SHARE_PREVIEW) }
        assertTrue(repository.library.value.songs.isEmpty(), "previewed, not imported")
        click(LibraryTags.shareResolve("confirm"))
        awaitThat { repository.library.value.songs.size == 1 }
    }

    @Test
    fun anotherTabCanAskForTheBibleHalfAndThenTheSongs() = runComposeUiTest {
        showLibrary(libraryOf(songs = listOf(amazingGrace())))

        SyncRequestHandler.request(SyncSection.BIBLE)

        awaitThat { exists(LibraryTags.BIBLE_SYNC_FIND) }
        assertEquals(null, SyncRequestHandler.requested.value, "taken, so it does not open again")
    }

    @Test
    fun closingThePickersWithoutAFileChangesNothing() = runComposeUiTest {
        openShare()

        click(LibraryTags.SHARE_IMPORT)
        click(LibraryTags.SHARE_IMPORT_MANY)
        click(LibraryTags.SHARE_EXPORT)
        waitForIdle()

        assertTrue(exists(LibraryTags.SHARE_IMPORT))
        assertFalse(exists(LibraryTags.SHARE_PREVIEW))
        assertFalse(exists(LibraryTags.SHARE_RESULT))
    }

    @Test
    fun theStorageChipOpensTheClearingSheet() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()))
        showLibrary(repository, bibles = biblesWith("King James Version"))
        click(LibraryTags.STORAGE_CHIP)
        awaitThat { exists(LibraryTags.CLEAR_ALL) }

        click(LibraryTags.CLEAR_ALL)
        click(LibraryTags.CLEAR_CONFIRM)

        awaitThat { repository.library.value.isEmpty && exists(LibraryTags.CLEAR_OUTCOME) }
    }

    @Test
    fun aDeleteCanBeTakenBack() = runComposeUiTest {
        val repository = libraryOf(songs = listOf(amazingGrace()))
        showLibrary(repository)
        click(LibraryTags.rowDelete("s1"))

        click(LibraryTags.DELETE_DISMISS)

        awaitThat { !exists(LibraryTags.DELETE_CONFIRM) }
        assertEquals(1, repository.library.value.songs.size)
    }

    /** Taps beside the open sheet. The scrim is Material's own, so its label is all there is to find it by. */
    private fun ComposeUiTest.closeSheet() =
        onNode(hasContentDescription("Close sheet") and hasClickAction())
            .performSemanticsAction(SemanticsActions.OnClick)

    @Test
    fun everySheetClosesAndCanBeOpenedAgain() = runComposeUiTest {
        showLibrary(libraryOf(songs = listOf(amazingGrace())))

        listOf(
            LibraryTags.SYNC_CHIP to LibraryTags.SYNC_BUTTON,
            LibraryTags.SHARE_CHIP to LibraryTags.SHARE_EXPORT,
            LibraryTags.STORAGE_CHIP to LibraryTags.CLEAR_ALL,
        ).forEach { (chip, landmark) ->
            repeat(2) {
                click(chip)
                awaitThat { exists(landmark) }
                closeSheet()
                awaitThat { !exists(landmark) }
            }
        }
    }

    @Test
    fun aSongbookPickedForTheListIsDroppedWhenItsLastSongGoes() = runComposeUiTest {
        val hymn = amazingGrace().copy(bookName = "Hymns")
        val chorus = song("s2", "7", "Shine Jesus Shine").copy(bookName = "Choruses")
        val repository = libraryOf(songs = listOf(hymn, chorus))
        showLibrary(repository)
        onNode(hasText("Hymns") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        awaitThat { !isShowing("Shine Jesus Shine") }

        repository.deleteSong(hymn.id)

        awaitThat { !isShowing("Amazing Grace") }
        assertFalse(exists(LibraryTags.row("s1")))
    }
}
