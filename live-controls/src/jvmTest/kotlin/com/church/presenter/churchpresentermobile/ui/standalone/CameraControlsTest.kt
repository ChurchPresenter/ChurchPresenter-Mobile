package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The switches that choose what goes over the camera, and the button that opens it full screen. */
@OptIn(ExperimentalTestApi::class)
class CameraControlsTest {

    private val slide = Slide(kind = SlideKind.SONG, body = "Amazing grace", backdrop = SlideBackdrop.CAMERA)

    @Test
    fun eachSwitchChangesItsOwnSetting() = runComposeUiTest {
        var theme by mutableStateOf(SlideTheme())
        setContent { CameraSwitches(theme) { change -> theme = change(theme) } }

        onNodeWithTag(StandaloneTags.CAMERA_SONGS).assertIsOn().performClick()
        onNodeWithTag(StandaloneTags.CAMERA_BIBLE).assertIsOn().performClick()
        onNodeWithTag(StandaloneTags.CAMERA_LOWER_THIRD).assertIsOn().performClick()
        waitForIdle()

        assertEquals(
            SlideTheme(cameraSongs = false, cameraBible = false, cameraLowerThird = false),
            theme,
        )
        onNodeWithTag(StandaloneTags.CAMERA_SONGS).assertIsOff()
    }

    @Test
    fun theFullScreenViewOpensFromItsButton() = runComposeUiTest {
        setContent { CameraFullScreenButton(slide) }
        assertTrue(onAllNodesWithText("Amazing grace").fetchSemanticsNodes().isEmpty())

        onNodeWithTag(StandaloneTags.CAMERA_FULL_SCREEN).performClick()
        waitForIdle()

        assertTrue(onAllNodesWithText("Amazing grace").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun aTapAnywhereClosesTheFullScreenView() = runComposeUiTest {
        setContent { CameraFullScreenButton(slide) }
        onNodeWithTag(StandaloneTags.CAMERA_FULL_SCREEN).performClick()
        waitForIdle()
        assertTrue(onAllNodesWithText("Amazing grace").fetchSemanticsNodes().isNotEmpty())

        onNode(hasClickAction() and hasAnyDescendant(hasText("Amazing grace")), useUnmergedTree = true).performClick()
        waitForIdle()

        assertTrue(onAllNodesWithText("Amazing grace").fetchSemanticsNodes().isEmpty())
    }
}
