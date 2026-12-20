package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.SLIDE_TRANSITION_MS
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.model.SlideTransition
import com.church.presenter.churchpresentermobile.model.VideoCue
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val VIDEO = "video"

/** An output while the operator changes what is on it. */
class OutputChangingTest {

    private fun ComposeUiTest.left(words: String) = onNodeWithText(words).getBoundsInRoot().left

    @Test
    fun theNextSlideSlidesInAndTheLastOneLeaves() = runComposeUiTest {
        val theme = SlideTheme(transition = SlideTransition.SLIDE)
        var slide by mutableStateOf(Slide(body = "First verse", theme = theme))
        showScreen { StandaloneOutputScreen(slide, showClock = false) }
        val settled = left("First verse")

        mainClock.autoAdvance = false
        slide = Slide(body = "Other verse", theme = theme)
        mainClock.advanceTimeBy(SLIDE_TRANSITION_MS / 4L)
        assertTrue(left("Other verse") > left("First verse"), "the next slide comes from the right")

        mainClock.autoAdvance = true
        waitForIdle()
        assertFalse(isShowing("First verse"))
        assertEquals(settled, left("Other verse"), "both lines are the same length, so they rest in one place")
    }

    @Test
    fun whereNothingCanPlayAVideoItStaysBlackThroughEveryChange() = runComposeUiTest {
        val tagged = Modifier.testTag(VIDEO)
        var url by mutableStateOf("http://phone/v1.mp4")
        var cue by mutableStateOf<VideoCue?>(null)
        var modifier by mutableStateOf(tagged.size(40.dp))
        var muted by mutableStateOf(true)
        var onPhone by mutableStateOf(false)
        showScreen { OutputVideoView(url, cue, modifier, muted, onPhone) }

        val changes = listOf(
            { url = "http://phone/v2.mp4" },
            { cue = VideoCue(playing = true) },
            { modifier = tagged.fillMaxSize() },
            { muted = false },
            { onPhone = true },
        )
        changes.forEach { change ->
            change()
            waitForIdle()
            assertEquals(Color.Black, onNodeWithTag(VIDEO).captureToImage().toPixelMap()[1, 1])
        }
    }
}
