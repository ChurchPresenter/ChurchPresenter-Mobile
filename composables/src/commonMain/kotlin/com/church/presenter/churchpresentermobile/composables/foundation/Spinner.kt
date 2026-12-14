package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.progressSemantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.SpinnerDefaults

/**
 * A 270° arc turning once every 0.8s, in the [color] of the content it replaces.
 *
 * @param description read by a screen reader, such as "Saving…".
 * @param stroke the arc's width.
 * @param track the full circle behind the arc; transparent on a fill.
 */
@Composable
internal fun Spinner(
    color: Color,
    diameter: Dp,
    description: String?,
    stroke: Dp = SpinnerDefaults.Stroke,
    track: Color = Color.Transparent,
) {
    val turn by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = SpinnerDefaults.FULL_TURN,
        animationSpec = infiniteRepeatable(
            tween(SpinnerDefaults.TURN_MILLIS, easing = LinearEasing),
            RepeatMode.Restart,
        ),
    )
    Canvas(
        Modifier
            .size(diameter)
            .progressSemantics()
            .then(description?.let { text -> Modifier.semantics { contentDescription = text } } ?: Modifier)
            .rotate(turn),
    ) {
        val width = stroke.toPx()
        if (track.alpha > 0f) {
            drawArc(track, 0f, SpinnerDefaults.FULL_TURN, false, Offset(width / 2, width / 2),
                Size(size.width - width, size.height - width), style = Stroke(width))
        }
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = SpinnerDefaults.SWEEP,
            useCenter = false,
            topLeft = Offset(width / 2, width / 2),
            size = Size(size.width - width, size.height - width),
            style = Stroke(width, cap = StrokeCap.Round),
        )
    }
}
