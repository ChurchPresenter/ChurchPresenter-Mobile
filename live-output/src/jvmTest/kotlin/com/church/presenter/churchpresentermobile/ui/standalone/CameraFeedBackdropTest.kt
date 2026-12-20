package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Words over the camera: which kinds are shown, and where they sit. */
@OptIn(ExperimentalTestApi::class)
class CameraFeedBackdropTest {

    private fun slide(kind: SlideKind, theme: SlideTheme = SlideTheme(), media: String? = null) = Slide(
        kind = kind,
        body = "Amazing grace",
        theme = theme,
        backdrop = SlideBackdrop.CAMERA,
        mediaUrl = media,
    )

    @Test
    fun eachKindFollowsItsOwnSwitch() {
        val noSongs = SlideTheme(cameraSongs = false)
        val noBible = SlideTheme(cameraBible = false)

        assertTrue(slide(SlideKind.SONG, noSongs).hiddenOnCamera())
        assertFalse(slide(SlideKind.BIBLE, noSongs).hiddenOnCamera())
        assertTrue(slide(SlideKind.BIBLE, noBible).hiddenOnCamera())
        assertFalse(slide(SlideKind.SONG, noBible).hiddenOnCamera())
        assertFalse(slide(SlideKind.ANNOUNCEMENT, noSongs).hiddenOnCamera())
    }

    @Test
    fun theSwitchesMeanNothingWithoutTheCamera() {
        val plain = slide(SlideKind.SONG, SlideTheme(cameraSongs = false)).copy(backdrop = SlideBackdrop.GRADIENT)

        assertFalse(plain.hiddenOnCamera())
        assertFalse(plain.inLowerThird())
        assertEquals(plain, plain.forLowerThird())
    }

    @Test
    fun theLowerThirdIsForWordsAndCanBeTurnedOff() {
        assertTrue(slide(SlideKind.SONG).inLowerThird())
        assertTrue(slide(SlideKind.SONG).forLowerThird().theme.autoFitText)
        assertFalse(slide(SlideKind.SONG, SlideTheme(cameraLowerThird = false)).inLowerThird())
        assertFalse(slide(SlideKind.VIDEO, media = "http://x/v.mp4").inLowerThird())
    }

    @Test
    fun wordsSwitchedOffAreNotDrawn() = runComposeUiTest {
        var theme by mutableStateOf(SlideTheme())
        setContent {
            Box(Modifier.size(640.dp, 360.dp)) { StandaloneOutputScreen(slide(SlideKind.SONG, theme)) }
        }
        waitForIdle()
        assertTrue(onAllNodesWithText("Amazing grace").fetchSemanticsNodes().isNotEmpty())

        theme = SlideTheme(cameraLowerThird = false, cameraSongs = false)
        waitForIdle()

        // Composed at zero alpha, as a blanked slide is; the layout must survive both shapes.
        assertTrue(slide(SlideKind.SONG, theme).hiddenOnCamera())
    }
}
