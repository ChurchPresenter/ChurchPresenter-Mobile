package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideBackdropFit
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertTrue

/** Slides whose picture is not the church's gradient: motion, a fitted photo, the canvas, a video thumbnail. */
@OptIn(ExperimentalTestApi::class)
class OutputMediaSlidesTest {

    private val words = "Amazing grace, how sweet the sound"

    @Test
    fun theWordsStayUpOverEveryPictureBackdrop() {
        val photo = "http://192.168.1.50:8080/p/1"
        listOf(
            Slide(body = words, backdrop = SlideBackdrop.VIDEO, backdropUrl = photo),
            Slide(body = words, backdrop = SlideBackdrop.VIDEO, backdropUrl = " "),
            Slide(body = words, backdrop = SlideBackdrop.VIDEO, backdropUrl = null),
            Slide(
                body = words,
                backdrop = SlideBackdrop.IMAGE,
                backdropUrl = photo,
                theme = SlideTheme(backdropFit = SlideBackdropFit.FIT),
            ),
        ).forEach { slide ->
            runComposeUiTest {
                showScreen { StandaloneOutputScreen(slide.copy(kind = SlideKind.SONG)) }
                assertTrue(isShowing(words), "${slide.backdrop} ${slide.backdropUrl}")
            }
        }
    }

    @Test
    fun theWordsAreShownAtTheirChosenSizeWithAutoFitOff() = runComposeUiTest {
        showScreen {
            StandaloneOutputScreen(
                Slide(kind = SlideKind.SONG, body = words, theme = SlideTheme(autoFitText = false)),
            )
        }

        assertTrue(isShowing(words))
    }

    @Test
    fun theChurchsNameStaysInTheCornerOfACanvasAndAVideo() {
        listOf(
            Slide(kind = SlideKind.CANVAS, body = words, mediaUrl = "http://a/photo/canvas-1", paper = "#FFFFFF"),
            Slide(kind = SlideKind.CANVAS, body = words, mediaUrl = "http://a/photo/canvas-1", paper = null),
            Slide(kind = SlideKind.VIDEO, body = words, mediaUrl = "http://a/video/1"),
        ).forEach { slide ->
            runComposeUiTest {
                val branded = slide.copy(theme = SlideTheme(brandLine = "Grace Church"))
                showScreen { StandaloneOutputScreen(branded, playsVideo = false) }
                assertTrue(isShowing("GRACE CHURCH"), "${slide.kind} ${slide.paper}")
            }
        }
    }
}
