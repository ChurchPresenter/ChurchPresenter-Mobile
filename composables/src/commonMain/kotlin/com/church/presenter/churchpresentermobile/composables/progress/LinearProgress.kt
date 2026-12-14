package com.church.presenter.churchpresentermobile.composables.progress

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * A 6dp progress bar, from the Progress board.
 *
 * @param progress 0–1, or null while the total is unknown: a 30% segment then slides across.
 * @param status what the bar's color says: running, finished, failed or paused.
 * @param modifier applied to the bar, which fills the width.
 */
@Composable
fun LinearProgress(progress: Float?, status: ProgressStatus, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val fill = colors.progressFill(status)
    val fraction = filledFraction(progress, status)
    val slide = if (fraction == null) {
        val value by rememberInfiniteTransition().animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(ProgressDefaults.INDETERMINATE_MILLIS, easing = FastOutSlowInEasing),
                RepeatMode.Restart,
            ),
        )
        value
    } else {
        0f
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .height(ProgressDefaults.TrackHeight)
            .then(if (fraction != null) Modifier.progressSemantics(fraction) else Modifier.progressSemantics()),
    ) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(colors.inputBg, cornerRadius = radius)
        drawRoundRect(colors.border, cornerRadius = radius, style = Stroke(1.dp.toPx()))
        val (start, width) = if (fraction != null) {
            0f to size.width * fraction
        } else {
            val segment = size.width * ProgressDefaults.INDETERMINATE_SEGMENT
            (slide * (size.width + segment) - segment) to segment
        }
        val left = start.coerceAtLeast(0f)
        val right = (start + width).coerceAtMost(size.width)
        if (right > left) drawRoundRect(fill, Offset(left, 0f), Size(right - left, size.height), radius)
    }
}
