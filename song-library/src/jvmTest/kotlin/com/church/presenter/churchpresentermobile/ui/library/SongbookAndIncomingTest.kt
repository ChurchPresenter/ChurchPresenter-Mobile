package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.IncomingFile
import com.church.presenter.churchpresentermobile.IncomingFiles
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The songbook chips, and the two effects that pick up files shared from another app. */
@OptIn(ExperimentalTestApi::class)
class SongbookAndIncomingTest {

    @AfterTest
    fun clearWaitingFiles() {
        IncomingFiles.take()
    }

    private fun file(name: String) = IncomingFile(name, name.encodeToByteArray())

    @Test
    fun noChipsWithoutSongbooks() = runComposeUiTest {
        setContent { SongbookChips(songbooks = emptyList(), selected = null, onSelect = {}) }

        onAllNodesWithTag(LibraryTags.songbook(null)).fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
    }

    @Test
    fun tappingAChipReportsItsBookAndAllReportsNone() = runComposeUiTest {
        var chosen: String? by mutableStateOf(null)
        setContent {
            SongbookChips(songbooks = listOf("Hymns", "Psalms"), selected = chosen, onSelect = { chosen = it })
        }

        onNodeWithTag(LibraryTags.songbook("Psalms")).performClick()
        waitForIdle()
        assertEquals("Psalms", chosen)
        onNodeWithTag(LibraryTags.songbook("Psalms")).assertIsSelected()

        onNodeWithTag(LibraryTags.songbook(null)).performClick()
        waitForIdle()
        assertEquals(null, chosen)
    }

    @Test
    fun aShareOpensTheSheetOnlyWhenSomethingArrives() = runComposeUiTest {
        var opened = 0
        setContent { IncomingShareEffect { opened++ } }
        waitForIdle()
        assertEquals(0, opened)

        IncomingFiles.offer(listOf(file("a.txt")))
        waitForIdle()

        assertEquals(1, opened)
    }

    @Test
    fun waitingFilesAreHandedOverOnceTheSheetIsFree() = runComposeUiTest {
        var busy by mutableStateOf(true)
        val received = mutableListOf<String>()
        IncomingFiles.offer(listOf(file("a.txt"), file("b.txt")))
        setContent { PreviewIncomingShare(busy) { files -> received += files.map { it.first } } }
        waitForIdle()
        assertTrue(received.isEmpty())

        busy = false
        waitForIdle()

        assertEquals(listOf("a.txt", "b.txt"), received)
        assertTrue(IncomingFiles.pending.value.isEmpty())
    }
}
