package com.church.presenter.churchpresentermobile.composables.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.CircularProgressDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.SpinnerDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_pause
import com.church.presenter.churchpresentermobile.icons.ic_priority_high
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

/** A spinner size's diameter and stroke, from the Circular progress board. */
internal fun spinnerMetrics(size: SpinnerSize): Pair<Dp, Dp> = when (size) {
    SpinnerSize.Small -> CircularProgressDefaults.Small to CircularProgressDefaults.SmallStroke
    SpinnerSize.Inline -> CircularProgressDefaults.Inline to CircularProgressDefaults.InlineStroke
    SpinnerSize.Regular -> CircularProgressDefaults.Regular to CircularProgressDefaults.LargeStroke
    SpinnerSize.Large -> CircularProgressDefaults.Large to CircularProgressDefaults.LargeStroke
}

/** The mark inside a determinate ring, if its status has one. */
internal fun statusMark(status: ProgressStatus): DrawableResource? = when (status) {
    ProgressStatus.Running -> null
    ProgressStatus.Finished -> IconsRes.drawable.ic_check
    ProgressStatus.Failed -> IconsRes.drawable.ic_priority_high
    ProgressStatus.Paused -> IconsRes.drawable.ic_pause
}

/**
 * The one spinner, from the Circular progress board: a 270° arc turning once every 0.8s.
 *
 * Show it only after 300ms of waiting and keep it at least 500ms, and give it a
 * [contentDescription] ("Connecting…") when the wait may be long.
 *
 * @param modifier applied to the spinner.
 * @param size one of the four sizes.
 * @param color the arc on a fill: the fill's content color, with no track. Null draws
 *   primary on the control-outline track.
 * @param contentDescription what a screen reader says.
 */
@Composable
fun ProgressSpinner(
    modifier: Modifier = Modifier,
    size: SpinnerSize = SpinnerSize.Inline,
    color: Color? = null,
    contentDescription: String? = null,
) {
    val (diameter, stroke) = spinnerMetrics(size)
    Box(modifier) {
        Spinner(
            color = color ?: AppTheme.colors.accent,
            diameter = diameter,
            description = contentDescription,
            stroke = stroke,
            track = if (color == null) AppTheme.colors.controlOutline else Color.Transparent,
        )
    }
}

/**
 * A 56dp ring for work that can be measured, from the Circular progress board: the
 * percent inside while running, a check when finished, "!" when failed, a pause mark when
 * paused. Colors follow [LinearProgress]'s.
 *
 * @param progress 0–1.
 * @param status what the ring says.
 * @param modifier applied to the ring.
 */
@Composable
fun CircularProgress(progress: Float, status: ProgressStatus, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val fill = colors.progressFill(status)
    val fraction = filledFraction(progress, status) ?: 0f
    val track = colors.controlOutline
    Box(
        modifier
            .size(CircularProgressDefaults.Ring)
            .progressSemantics(fraction),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val width = CircularProgressDefaults.RingStroke.toPx()
            val inset = Offset(width / 2, width / 2)
            val ring = Size(size.width - width, size.height - width)
            drawArc(track, 0f, SpinnerDefaults.FULL_TURN, false, inset, ring, style = Stroke(width))
            drawArc(
                color = fill,
                startAngle = CircularProgressDefaults.TWELVE_O_CLOCK,
                sweepAngle = SpinnerDefaults.FULL_TURN * fraction,
                useCenter = false,
                topLeft = inset,
                size = ring,
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
        val mark = statusMark(status)
        if (mark == null) {
            BasicText(
                text = "${(fraction * PERCENT).toInt()}%",
                style = AppTheme.typography.labelMedium.copy(color = colors.text, fontWeight = FontWeight.Bold),
            )
        } else {
            TintedIcon(
                rememberVectorPainter(vectorResource(mark)),
                fill,
                Modifier.size(CircularProgressDefaults.MarkSize),
            )
        }
    }
}

private const val PERCENT = 100
