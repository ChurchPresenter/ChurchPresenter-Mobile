package com.church.presenter.churchpresentermobile.composables.progress

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.CircularProgressDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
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
 * The one spinner, from the Circular progress board: Material3's indeterminate
 * [CircularProgressIndicator], in the board's sizes and colors.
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
 * A 56dp ring for work that can be measured, from the Circular progress board: Material3's
 * determinate [CircularProgressIndicator], restyled, with the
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
    // One node for a screen reader: the ring's value, with the percent or mark it shows.
    Box(
        modifier.size(CircularProgressDefaults.Ring).progressSemantics(fraction),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxSize().clearAndSetSemantics {},
            color = fill,
            strokeWidth = CircularProgressDefaults.RingStroke,
            trackColor = colors.controlOutline,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
        )
        val mark = statusMark(status)
        if (mark == null) {
            Text(
                text = "${(fraction * PERCENT).toInt()}%",
                color = colors.text,
                style = AppTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
        } else {
            Icon(vectorResource(mark), null, Modifier.size(CircularProgressDefaults.MarkSize), tint = fill)
        }
    }
}

private const val PERCENT = 100
