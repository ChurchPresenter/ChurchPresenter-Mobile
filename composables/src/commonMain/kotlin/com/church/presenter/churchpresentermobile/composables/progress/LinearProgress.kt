package com.church.presenter.churchpresentermobile.composables.progress

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.ProgressDefaults
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** The bar's fill for [status], from the Progress board. */
internal fun AppColors.progressFill(status: ProgressStatus): Color = when (status) {
    ProgressStatus.Running, ProgressStatus.Finished -> accent
    ProgressStatus.Failed -> dangerStrong
    ProgressStatus.Paused -> muted
}

/** How much of the bar to fill: all of it when finished, otherwise [progress] within 0–1. */
internal fun filledFraction(progress: Float?, status: ProgressStatus): Float? =
    if (status == ProgressStatus.Finished) 1f else progress?.coerceIn(0f, 1f)

/**
 * A 6dp progress bar, from the Progress board: Material3's [LinearProgressIndicator], restyled.
 *
 * @param progress 0–1, or null while the total is unknown: Material's indeterminate sweep.
 * @param status what the bar's color says: running, finished, failed or paused.
 * @param modifier applied to the bar, which fills the width.
 */
@Composable
fun LinearProgress(progress: Float?, status: ProgressStatus, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val fill = colors.progressFill(status)
    val fraction = filledFraction(progress, status)
    val bar = modifier
        .fillMaxWidth()
        .height(ProgressDefaults.TrackHeight)
        .border(1.dp, colors.border, AppTheme.shapes.full)
    if (fraction == null) {
        LinearProgressIndicator(bar, fill, colors.inputBg, StrokeCap.Round, gapSize = 0.dp)
    } else {
        LinearProgressIndicator(
            progress = { fraction },
            modifier = bar,
            color = fill,
            trackColor = colors.inputBg,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}
