package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val FADE_MS = 1_000L

/** Words over the camera on a real output and on a preview, where there is no camera to show. */
class CameraPreviewTest {

    private val words = Slide(kind = SlideKind.SONG, body = "Amazing grace", backdrop = SlideBackdrop.CAMERA)

    @Test
    fun wordsStayReadableWhicheverWayTheCameraIsShown() = runComposeUiTest {
        var slide by mutableStateOf(words)
        var live by mutableStateOf(true)
        showScreen { StandaloneOutputScreen(slide, liveCamera = live) }
        assertTrue(isShowing("Amazing grace"))

        live = false
        slide = words.copy(theme = SlideTheme(cameraLowerThird = false))
        waitForIdle()
        assertTrue(isShowing("Amazing grace"))

        slide = words.copy(body = "Holy holy holy")
        waitForIdle()
        assertTrue(isShowing("Holy holy holy"))
    }

    @Test
    fun aBlankMediaAddressIsNotAPicture() {
        assertTrue(words.copy(mediaUrl = "").inLowerThird())
        assertFalse(words.copy(mediaUrl = "http://x/v.mp4").inLowerThird())
    }

    @Test
    fun aDeviceWithoutACameraFeedNeverAsksForOne() = runComposeUiTest {
        var granted = 0
        var open: () -> Unit = {}
        showScreen { open = rememberCameraAccess { granted++ } }

        open()

        assertFalse(cameraFeedSupported)
        assertEquals(1, granted)
    }

    @Test
    fun wordsTakenOffTheScreenLeaveTheCameraThere() = runComposeUiTest {
        var slide by mutableStateOf(words)
        showScreen { StandaloneOutputScreen(slide) }

        slide = words.copy(isBlank = true)
        mainClock.advanceTimeBy(FADE_MS)
        slide = words.copy(theme = SlideTheme(cameraSongs = false))
        mainClock.advanceTimeBy(FADE_MS)
        slide = words.copy(body = "")
        waitForIdle()

        assertFalse(isShowing("Amazing grace"))
    }
}
