package com.church.presenter.churchpresentermobile.composables.input

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.church.presenter.churchpresentermobile.composables.defaults.StepperDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_remove_outlined
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

/** [value] moved by [delta], kept inside [range]. */
internal fun stepped(value: Int, delta: Int, range: IntRange): Int = (value + delta).coerceIn(range.first, range.last)

/**
 * The wait before the [repeat]th repeat of a held button (counting from 0), from the
 * Stepper board: 400ms, then 80ms, then 40ms once it has been held 2s.
 */
internal fun holdDelay(repeat: Int): Long = when {
    repeat == 0 -> StepperDefaults.FIRST_REPEAT_MILLIS
    repeat * StepperDefaults.REPEAT_MILLIS + StepperDefaults.FIRST_REPEAT_MILLIS < StepperDefaults.FAST_AFTER_MILLIS ->
        StepperDefaults.REPEAT_MILLIS
    else -> StepperDefaults.FAST_REPEAT_MILLIS
}

/**
 * A whole number nudged down or up, from the Stepper board: −, the value, +, each button a
 * 48dp target. Holding a button repeats. The button at a limit is disabled.
 *
 * Use it for small ranges: lines per slide, copies, a delay in seconds.
 *
 * @param value the current value.
 * @param onValueChange called with the new value.
 * @param range the allowed values.
 * @param decreaseContentDescription what a screen reader says for −.
 * @param increaseContentDescription what a screen reader says for +.
 * @param modifier applied to the stepper.
 * @param step how much one press moves it.
 * @param enabled whether it can be changed.
 */
@Composable
fun Stepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    decreaseContentDescription: String,
    increaseContentDescription: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.height(StepperDefaults.Height),
        shape = AppTheme.shapes.radius12,
        color = if (enabled) colors.inputBg else colors.disabledContainer,
        border = BorderStroke(StepperDefaults.Edge, if (enabled) colors.borderStrong else colors.disabledOutline),
    ) {
        StepperRow(value, onValueChange, range, decreaseContentDescription, increaseContentDescription, step, enabled)
    }
}

@Suppress("LongParameterList")
@Composable
private fun StepperRow(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    decreaseContentDescription: String,
    increaseContentDescription: String,
    step: Int,
    enabled: Boolean,
) {
    val colors = AppTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton(IconsRes.drawable.ic_remove_outlined, decreaseContentDescription, enabled && value > range.first) {
            onValueChange(stepped(value, -step, range))
        }
        Box(
            Modifier
                .defaultMinSize(minWidth = StepperDefaults.ValueMinWidth)
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = value.toString(),
                color = if (enabled) colors.text else colors.onDisabled,
                style = AppTheme.typography.titleSmallSemiBold,
            )
        }
        StepButton(IconsRes.drawable.ic_add, increaseContentDescription, enabled && value < range.last) {
            onValueChange(stepped(value, step, range))
        }
    }
}

/** A Material3 [IconButton] that steps once on a tap and keeps stepping while held. */
@Composable
private fun StepButton(icon: DrawableResource, description: String, enabled: Boolean, onStep: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val step by rememberUpdatedState(onStep)
    val stillEnabled by rememberUpdatedState(enabled)
    val colors = AppTheme.colors
    WithRipple(colors.text) {
        IconButton(
            onClick = onStep,
            modifier = Modifier
                .then(rememberFocusRing(interactionSource, enabled, StepperDefaults.ButtonRadius, inside = true))
                .size(StepperDefaults.Button)
                .then(if (enabled) Modifier.holdToRepeat(interactionSource, { stillEnabled }) { step() } else Modifier),
            enabled = enabled,
            colors = IconButtonColors(Color.Transparent, colors.accent, Color.Transparent, colors.onDisabled),
            interactionSource = interactionSource,
            shape = RoundedCornerShape(StepperDefaults.ButtonRadius),
        ) {
            Icon(vectorResource(icon), description, Modifier.size(StepperDefaults.Icon))
        }
    }
}

/** Repeats [onRepeat] while the pointer is held, after the first [holdDelay]; the tap itself is the click's. */
private fun Modifier.holdToRepeat(
    interactionSource: MutableInteractionSource,
    stillEnabled: () -> Boolean,
    onRepeat: () -> Unit,
): Modifier = pointerInput(interactionSource) {
    coroutineScope {
        val scope = this
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            val job = scope.launch {
                var repeat = 0
                while (stillEnabled()) {
                    delay(holdDelay(repeat++))
                    if (stillEnabled()) onRepeat()
                }
            }
            waitForUpOrCancellation()
            job.cancel()
        }
    }
}
