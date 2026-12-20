package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.present.SlideshowState
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SlideshowControlsTest {

    @Test
    fun theButtonsFollowTheShow() = runComposeUiTest {
        var state by mutableStateOf(SlideshowState.STOPPED)
        var seconds = 0
        var shuffle = false
        setContent {
            SlideshowControls(
                state = state,
                seconds = 10,
                shuffle = false,
                canStart = true,
                onStart = { state = SlideshowState.PLAYING },
                onPause = { state = SlideshowState.PAUSED },
                onResume = { state = SlideshowState.PLAYING },
                onStop = { state = SlideshowState.STOPPED },
                onSeconds = { seconds = it },
                onShuffle = { shuffle = it },
            )
        }
        fun stopButtons() = onAllNodesWithTag(LocalPhotosTags.SLIDESHOW_STOP).fetchSemanticsNodes().size
        fun press(tag: String) {
            onNodeWithTag(tag).performClick()
            waitForIdle()
        }
        assertEquals(0, stopButtons())

        press(LocalPhotosTags.SLIDESHOW_PLAY)
        assertEquals(SlideshowState.PLAYING, state)
        press(LocalPhotosTags.SLIDESHOW_PLAY)
        assertEquals(SlideshowState.PAUSED, state)
        press(LocalPhotosTags.SLIDESHOW_PLAY)
        assertEquals(SlideshowState.PLAYING, state)
        press(LocalPhotosTags.SLIDESHOW_STOP)
        assertEquals(SlideshowState.STOPPED, state)

        press(LocalPhotosTags.slideshowSeconds(30))
        press(LocalPhotosTags.SLIDESHOW_SHUFFLE)
        assertEquals(30, seconds)
        assertEquals(true, shuffle)
    }

    @Test
    fun nothingToStartUntilThereIsAScreen() = runComposeUiTest {
        setContent {
            SlideshowControls(SlideshowState.STOPPED, 10, false, false, {}, {}, {}, {}, {}, {})
        }

        assertEquals(0, onAllNodesWithTag(LocalPhotosTags.SLIDESHOW_PLAY).fetchSemanticsNodes().size)
    }
}
