package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.testutil.FakeAudioOutput
import com.church.presenter.churchpresentermobile.testutil.musicLibrary
import com.church.presenter.churchpresentermobile.testutil.pickedSong
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.viewmodel.MusicState
import com.church.presenter.churchpresentermobile.viewmodel.MusicViewModel
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MusicControlsTest {

    @Test
    fun theListAndItsButtonsDriveThePlayer() = runComposeUiTest {
        val output = FakeAudioOutput()
        val vm = MusicViewModel(musicLibrary(), output, presenter = null)
        setContent { MusicControls(vm) }
        fun count(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().size
        fun press(tag: String) {
            onNodeWithTag(tag).performClick()
            waitForIdle()
        }
        assertEquals(0, count(LocalPhotosTags.MUSIC_PLAY))
        assertEquals(0, count(LocalPhotosTags.MUSIC_VOLUME))

        runOnIdle { vm.addFiles(listOf(pickedSong("one.mp3"), pickedSong("two.mp3"))) }
        waitUntil { count(LocalPhotosTags.track("t1.mp3")) == 1 }

        press(LocalPhotosTags.track("t1.mp3"))
        assertEquals("/music/t1.mp3", output.played.last())
        press(LocalPhotosTags.MUSIC_PLAY)
        assertEquals(MusicState.PAUSED, vm.state.value)
        press(LocalPhotosTags.MUSIC_STOP)
        assertEquals(MusicState.STOPPED, vm.state.value)
        press(LocalPhotosTags.trackRemove("t0.mp3"))
        assertEquals(listOf("two"), vm.tracks.value.map { it.title })
    }

    @Test
    fun theControlsDriveWhicheverPlayerTheyAreGiven() = runComposeUiTest {
        val outputs = List(2) { FakeAudioOutput() }
        val players = outputs.map { MusicViewModel(musicLibrary(), it, presenter = null) }
        var shown by mutableStateOf(players[0])
        setContent { MusicControls(shown) }
        runOnIdle { players.forEach { it.addFiles(listOf(pickedSong("one.mp3"), pickedSong("two.mp3"))) } }
        awaitThat { exists(LocalPhotosTags.track("t1.mp3")) }
        click(LocalPhotosTags.MUSIC_PLAY)
        awaitThat { exists(LocalPhotosTags.MUSIC_STOP) }

        shown = players[1]
        awaitThat { !exists(LocalPhotosTags.MUSIC_STOP) }
        click(LocalPhotosTags.track("t1.mp3"))
        tagged(LocalPhotosTags.MUSIC_VOLUME).performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }
        waitForIdle()

        assertEquals(listOf("/music/t0.mp3"), outputs[0].played)
        assertEquals(listOf("/music/t1.mp3"), outputs[1].played)
        assertEquals(0.5f, outputs[1].level)
        assertEquals(1f, outputs[0].level)
    }

    @Test
    fun addingWhereNothingCanBePickedLeavesThePlaylistEmpty() = runComposeUiTest {
        val vm = MusicViewModel(musicLibrary(), FakeAudioOutput(), presenter = null)
        setContent { MusicControls(vm) }

        click(LocalPhotosTags.MUSIC_ADD)
        waitForIdle()

        assertEquals(emptyList(), vm.tracks.value)
    }
}
