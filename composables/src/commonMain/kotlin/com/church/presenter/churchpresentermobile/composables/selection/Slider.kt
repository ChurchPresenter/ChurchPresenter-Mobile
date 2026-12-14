package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import com.church.presenter.churchpresentermobile.composables.defaults.MobileSliderDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.foundation.collectIsKeyboardFocusedAsState
import com.church.presenter.churchpresentermobile.composables.foundation.controlState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlin.math.roundToInt

/**
 * [raw] within [range], snapped to the nearest of [steps] evenly spaced stops between its
 * ends (0 for continuous).
 */
internal fun snap(raw: Float, range: ClosedFloatingPointRange<Float>, steps: Int): Float {
    val clamped = raw.coerceIn(range.start, range.endInclusive)
    if (steps <= 0) return clamped
    val span = range.endInclusive - range.start
    val segments = steps + 1
    val index = ((clamped - range.start) / span * segments).roundToInt()
    return range.start + span * index / segments
}

/** Where [value] sits along [range], 0–1. */
internal fun fractionOf(value: Float, range: ClosedFloatingPointRange<Float>): Float {
    val span = range.endInclusive - range.start
    return if (span == 0f) 0f else ((value - range.start) / span).coerceIn(0f, 1f)
}

/** One arrow-key step: a stop when there are [steps], otherwise 1% of the range; Page keys 10%. */
internal fun keyStep(range: ClosedFloatingPointRange<Float>, steps: Int, page: Boolean): Float {
    val span = range.endInclusive - range.start
    return when {
        page -> span * MobileSliderDefaults.PAGE_FRACTION
        steps > 0 -> span / (steps + 1)
        else -> span * MobileSliderDefaults.ARROW_FRACTION
    }
}

/**
 * A value in a range, from the Slider board: a 4dp track in a 48dp-tall touch area, a 20dp
 * thumb that grows to 24dp while dragged, with a value bubble above it.
 *
 * @param value the current value.
 * @param onValueChange called with the new value as the thumb moves.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the halo and the focus ring.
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
    val colors = AppTheme.colors
    var dragging by remember { mutableStateOf(false) }
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsKeyboardFocusedAsState()
    val state = controlState(enabled, loading = false, hovered = hovered, pressed = dragging, focused = focused)
    val thumb by animateDpAsState(
        if (dragging) MobileSliderDefaults.ThumbPressed else MobileSliderDefaults.Thumb,
        tween(TRANSITION_MILLIS, easing = EaseOut),
    )
    val change by rememberUpdatedState(onValueChange)
    val fraction = fractionOf(value, valueRange)
    val active = if (enabled) colors.accent else colors.onDisabled
    val inactive = if (enabled) colors.controlOutline else colors.disabledOutline
    val halo = colors.halo(state)
    val ring = colors.focusRing.takeIf { state == ControlState.Focused }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(MobileSliderDefaults.TouchHeight)
            .hoverable(interactionSource, enabled)
            .focusable(enabled, interactionSource)
            .sliderInput(value, valueRange, steps, enabled) { change(it) }
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(valueRange, steps) {
                            detectTapGestures { change(snap(valueAt(it.x, size.width, valueRange), valueRange, steps)) }
                        }
                        .pointerInput(valueRange, steps) {
                            detectDragGestures(
                                onDragStart = { dragging = true },
                                onDragEnd = {
                                    dragging = false
                                    onValueChangeFinished()
                                },
                                onDragCancel = { dragging = false },
                            ) { pointer, _ ->
                                change(snap(valueAt(pointer.position.x, size.width, valueRange), valueRange, steps))
                            }
                        }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        val width = maxWidth
        Canvas(Modifier.fillMaxWidth().height(MobileSliderDefaults.TouchHeight)) {
            val track = MobileSliderDefaults.Track.toPx()
            val inset = MobileSliderDefaults.ThumbPressed.toPx() / 2
            val usable = size.width - inset * 2
            val y = size.height / 2
            val x = inset + usable * fraction
            val radius = CornerRadius(track / 2)
            drawRoundRect(inactive, Offset(inset, y - track / 2), Size(usable, track), radius)
            drawRoundRect(active, Offset(inset, y - track / 2), Size(x - inset, track), radius)
            for (stop in 1..steps) {
                val sx = inset + usable * stop / (steps + 1)
                val dot = if (sx <= x) {
                    colors.onAccent.copy(alpha = MobileSliderDefaults.TICK_ALPHA).compositeOver(active)
                } else {
                    colors.muted
                }
                drawCircle(dot, MobileSliderDefaults.Tick.toPx() / 2, Offset(sx, y))
            }
            val center = Offset(x, y)
            drawCircle(halo, thumb.toPx() / 2 + MobileSliderDefaults.Halo.toPx(), center)
            ring?.let {
                val gap = MobileSliderDefaults.FocusGap.toPx()
                val stroke = MobileSliderDefaults.FocusRing.toPx()
                drawCircle(it, thumb.toPx() / 2 + gap + stroke / 2, center, style = Stroke(stroke))
            }
            drawCircle(colors.surface, thumb.toPx() / 2, center)
            drawCircle(active, thumb.toPx() / 2 - MobileSliderDefaults.ThumbRing.toPx(), center)
        }
        if (dragging && valueLabel != null) {
            val inset = MobileSliderDefaults.ThumbPressed / 2
            val x = inset + (width - inset * 2) * fraction
            BasicText(
                text = valueLabel(value),
                modifier = Modifier
                    .offset(x = x - MobileSliderDefaults.BubbleHalfWidth, y = -MobileSliderDefaults.BubbleRise)
                    .background(colors.accent, AppTheme.shapes.radius08)
                    .padding(horizontal = MobileSliderDefaults.BubblePaddingX, vertical = MobileSliderDefaults.BubblePaddingY),
                style = AppTheme.typography.labelSmall.copy(color = colors.onAccent, fontWeight = FontWeight.Bold),
            )
        }
    }
}

/** The slider's semantics and its arrow and Page keys. */
private fun Modifier.sliderInput(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    enabled: Boolean,
    change: (Float) -> Unit,
): Modifier = this
    .semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange, steps)
        if (enabled) {
            setProgress { target ->
                change(snap(target, valueRange, steps))
                true
            }
        } else {
            disabled()
        }
    }
    .onKeyEvent { event ->
        if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
        val delta = when (event.key) {
            Key.DirectionRight, Key.DirectionUp -> keyStep(valueRange, steps, page = false)
            Key.DirectionLeft, Key.DirectionDown -> -keyStep(valueRange, steps, page = false)
            Key.PageUp -> keyStep(valueRange, steps, page = true)
            Key.PageDown -> -keyStep(valueRange, steps, page = true)
            else -> return@onKeyEvent false
        }
        change(snap(value + delta, valueRange, steps))
        true
    }

private fun valueAt(x: Float, width: Int, range: ClosedFloatingPointRange<Float>): Float {
    val fraction = if (width == 0) 0f else (x / width).coerceIn(0f, 1f)
    return range.start + (range.endInclusive - range.start) * fraction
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
            BasicText(label, Modifier.weight(1f), style = AppTheme.typography.labelMedium.copy(color = colors.muted))
            BasicText(
                text = valueText,
                style = AppTheme.typography.labelMedium.copy(color = if (enabled) colors.text else colors.onDisabled),
            )
        }
        Slider(value, onValueChange, valueRange = valueRange, steps = steps, enabled = enabled)
    }
}
