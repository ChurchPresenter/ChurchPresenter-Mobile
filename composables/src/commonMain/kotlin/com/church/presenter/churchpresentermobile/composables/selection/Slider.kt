package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileSliderDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A value in a range, from the Slider board: Material3's [androidx.compose.material3.Slider]
 * with the board's thumb and track. A 4dp track in a 48dp-tall touch area, a 20dp thumb that
 * grows to 24dp while dragged, with a value bubble above it. Material does the dragging,
 * snapping to [steps], the arrow and Page keys, and what a screen reader hears.
 *
 * @param value the current value.
 * @param onValueChange called with the new value as the thumb moves.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the ripple and the focus ring.
 * @param valueRange the ends of the track.
 * @param steps stops between the ends to snap to, drawn as dots; 0 for continuous.
 * @param enabled whether it can be moved.
 * @param valueLabel the text in the bubble while dragging; null shows none.
 * @param onValueChangeFinished called when the finger lifts.
 */
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    valueLabel: ((Float) -> String)? = null,
    onValueChangeFinished: () -> Unit = {},
) {
    val colors = boardSliderColors()
    // Material's state-based Slider: the state follows the caller's value, like its
    // deprecated value overload did.
    val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
    state.value = value
    WithRipple(AppTheme.colors.text) {
        Slider(
            state = state,
            onValueChange = onValueChange,
            modifier = modifier.fillMaxWidth().height(MobileSliderDefaults.TouchHeight),
            enabled = enabled,
            onValueChangeFinished = onValueChangeFinished,
            colors = colors,
            interactionSource = interactionSource,
            thumb = { SliderThumb(value, interactionSource, enabled, valueLabel) },
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    modifier = Modifier.height(MobileSliderDefaults.Track),
                    enabled = enabled,
                    colors = colors,
                    drawStopIndicator = null,
                    drawTick = { offset, color -> drawCircle(color, MobileSliderDefaults.Tick.toPx() / 2, offset) },
                    thumbTrackGapSize = 0.dp,
                    trackInsideCornerSize = MobileSliderDefaults.Track / 2,
                )
            },
        )
    }
}

/**
 * The board's thumb: a primary dot in a card-colored ring, 20dp, 24dp while held, with
 * Material's ripple as its halo, the focus ring, and the value bubble while held.
 */
@Composable
private fun SliderThumb(
    value: Float,
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
    valueLabel: ((Float) -> String)?,
) {
    val colors = AppTheme.colors
    val dragged by interactionSource.collectIsDraggedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val held = enabled && (dragged || pressed)
    val size by animateDpAsState(
        if (held) MobileSliderDefaults.ThumbPressed else MobileSliderDefaults.Thumb,
        tween(TRANSITION_MILLIS, easing = EaseOut),
    )
    val ink = if (enabled) colors.accent else colors.onDisabled
    Box(
        Modifier
            .size(MobileSliderDefaults.ThumbPressed)
            .indication(
                interactionSource,
                ripple(bounded = false, radius = MobileSliderDefaults.Thumb / 2 + MobileSliderDefaults.Halo),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .then(rememberFocusRing(interactionSource, enabled, null))
                .background(colors.surface, AppTheme.shapes.full)
                .padding(MobileSliderDefaults.ThumbRing)
                .background(ink, AppTheme.shapes.full),
        )
        if (held && valueLabel != null) {
            Text(
                text = valueLabel(value),
                modifier = Modifier
                    .wrapContentSize(unbounded = true)
                    .offset(y = -MobileSliderDefaults.BubbleRise)
                    .background(colors.accent, AppTheme.shapes.radius08)
                    .padding(
                        horizontal = MobileSliderDefaults.BubblePaddingX,
                        vertical = MobileSliderDefaults.BubblePaddingY,
                    ),
                color = colors.onAccent,
                style = AppTheme.typography.labelSmallBold,
            )
        }
    }
}

/** The Slider board's track and tick colors as Material3's; the thumb is drawn by [SliderThumb]. */
@Composable
private fun boardSliderColors(): SliderColors {
    val colors = AppTheme.colors
    return SliderColors(
        thumbColor = colors.accent,
        activeTrackColor = colors.accent,
        activeTickColor = colors.onAccent.copy(alpha = MobileSliderDefaults.TICK_ALPHA).compositeOver(colors.accent),
        inactiveTrackColor = colors.controlOutline,
        inactiveTickColor = colors.muted,
        disabledThumbColor = colors.onDisabled,
        disabledActiveTrackColor = colors.onDisabled,
        disabledActiveTickColor = colors.disabledContainer,
        disabledInactiveTrackColor = colors.disabledOutline,
        disabledInactiveTickColor = colors.onDisabled,
    )
}

/**
 * A slider with its label and value above it, from the Slider board's slider row.
 *
 * @param label what the slider sets.
 * @param value the current value.
 * @param onValueChange called with the new value.
 * @param valueText the value as shown at the end of the label line: "80%".
 * @param modifier applied to the row.
 * @param valueRange the ends of the track.
 * @param steps stops between the ends.
 * @param enabled whether it can be moved.
 */
@Composable
fun SliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueText: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MobileSliderDefaults.RowGap)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, Modifier.weight(1f), color = colors.muted, style = AppTheme.typography.labelMedium)
            Text(
                text = valueText,
                color = if (enabled) colors.text else colors.onDisabled,
                style = AppTheme.typography.labelMedium,
            )
        }
        Slider(value, onValueChange, valueRange = valueRange, steps = steps, enabled = enabled)
    }
}
