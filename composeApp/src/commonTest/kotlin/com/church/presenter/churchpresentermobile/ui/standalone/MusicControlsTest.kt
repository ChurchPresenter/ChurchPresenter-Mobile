package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.testutil.FakeAudioOutput
import com.church.presenter.churchpresentermobile.testutil.musicLibrary
import com.church.presenter.churchpresentermobile.testutil.pickedSong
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
        assertEquals(0, count(StandaloneTags.MUSIC_PLAY))
        assertEquals(0, count(StandaloneTags.MUSIC_VOLUME))

        runOnIdle { vm.addFiles(listOf(pickedSong("one.mp3"), pickedSong("two.mp3"))) }
        waitUntil { count(StandaloneTags.track("t1.mp3")) == 1 }

        press(StandaloneTags.track("t1.mp3"))
        assertEquals("/music/t1.mp3", output.played.last())
        press(StandaloneTags.MUSIC_PLAY)
        assertEquals(MusicState.PAUSED, vm.state.value)
        press(StandaloneTags.MUSIC_STOP)
        assertEquals(MusicState.STOPPED, vm.state.value)
        press(StandaloneTags.trackRemove("t0.mp3"))
        assertEquals(listOf("two"), vm.tracks.value.map { it.title })
    }
}
