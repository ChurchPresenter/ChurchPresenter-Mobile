package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_videocam
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.model.SlideVerticalAlign

/** How much of the screen's height the lower third takes. */
internal const val LOWER_THIRD = 1f / 3f

/** Whether the operator has switched this kind of words off the camera feed. */
internal fun Slide.hiddenOnCamera(): Boolean = backdrop == SlideBackdrop.CAMERA && when (kind) {
    SlideKind.SONG -> !theme.cameraSongs
    SlideKind.BIBLE -> !theme.cameraBible
    else -> false
}

/** Whether the words belong in a band along the bottom. A video or page slide is never banded. */
internal fun Slide.inLowerThird(): Boolean =
    backdrop == SlideBackdrop.CAMERA && theme.cameraLowerThird && mediaUrl.isNullOrBlank()

/** This slide as the lower third lays it out: centred in the band, shrunk until it fits. */
internal fun Slide.forLowerThird(): Slide =
    if (inLowerThird()) {
        copy(theme = theme.copy(autoFitText = true, verticalAlign = SlideVerticalAlign.MIDDLE))
    } else {
        this
    }

/**
 * The camera, and the shade that keeps words readable over it — over the whole picture, or only
 * behind the lower third. No shade without words, so a blanked screen is the clean picture.
 *
 * @param live False for a preview, which shows a camera mark rather than taking the camera.
 */
@Composable
internal fun CameraBackdrop(slide: Slide, live: Boolean) {
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        if (live) {
            CameraFeedView(Modifier.fillMaxSize())
        } else {
            Icon(
                vectorResource(IconsRes.drawable.ic_videocam),
                contentDescription = null,
                tint = Color.White.copy(alpha = STAND_IN_ALPHA),
                modifier = Modifier.fillMaxSize(STAND_IN_FRACTION),
            )
        }
        val shaded = !slide.isHidden && !slide.hiddenOnCamera() && slide.body.isNotBlank()
        if (shaded) {
            val band = if (slide.inLowerThird()) {
                Modifier.fillMaxWidth().fillMaxHeight(LOWER_THIRD).align(Alignment.BottomCenter)
            } else {
                Modifier.fillMaxSize()
            }
            Box(band.background(Color.Black.copy(alpha = slide.theme.backdropDim.alpha)))
        }
    }
}

private const val STAND_IN_ALPHA = 0.35f
private const val STAND_IN_FRACTION = 0.3f
