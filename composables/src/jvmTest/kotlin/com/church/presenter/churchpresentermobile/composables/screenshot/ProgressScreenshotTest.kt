package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.model.UploadOverlayLabels
import com.church.presenter.churchpresentermobile.composables.progress.CircularProgress
import com.church.presenter.churchpresentermobile.composables.progress.LinearProgress
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.progress.UploadOverlay
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlin.test.Test

/** Bars, rings, spinners and the upload card, in each status. */
class ProgressScreenshotTest {

    @Test
    fun bars() {
        screenshot("linear-progress__statuses", width = PHONE, prepare = spinning) {
            Sheet {
                ProgressStatus.entries.forEach { LinearProgress(0.6f, it) }
                LinearProgress(null, ProgressStatus.Running)
            }
        }
    }

    @Test
    fun rings() {
        screenshot("circular-progress__statuses") {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
                ProgressStatus.entries.forEach { CircularProgress(0.42f, it) }
            }
        }
        screenshot("progress-spinner__sizes", prepare = spinning) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
                SpinnerSize.entries.forEach { ProgressSpinner(size = it) }
            }
        }
    }

    @Test
    fun uploads() {
        val labels = UploadOverlayLabels("Retry", "Cancel")
        // The overlay covers its screen, so each status is its own golden.
        ProgressStatus.entries.forEach { status ->
            screenshot("upload-overlay__${status.name.lowercase()}", surface = WINDOW, prepare = spinning) {
                UploadOverlay(
                    "Uploading pictures",
                    0.6f,
                    status,
                    labels,
                    {},
                    {},
                    detail = "3 of 5",
                    fileName = "IMG_2041.jpg",
                )
            }
        }
    }

    private companion object {
        val WINDOW = DpSize(360.dp, 480.dp)
    }
}
