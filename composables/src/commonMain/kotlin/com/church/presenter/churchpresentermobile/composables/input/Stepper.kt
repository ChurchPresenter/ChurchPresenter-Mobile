package com.church.presenter.churchpresentermobile.composables.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.church.presenter.churchpresentermobile.composables.defaults.StepperDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.foundation.ControlFrame
import com.church.presenter.churchpresentermobile.composables.foundation.ControlLook
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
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
    val shape = AppTheme.shapes.radius12
    Row(
        modifier = modifier
            .height(StepperDefaults.Height)
            .background(if (enabled) colors.inputBg else colors.disabledContainer, shape)
            .border(StepperDefaults.Edge, if (enabled) colors.borderStrong else colors.disabledOutline, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton(IconsRes.drawable.ic_remove_outlined, decreaseContentDescription, enabled && value > range.first) {
            onValueChange(stepped(value, -step, range))
        }
        Box(
            Modifier
                .defaultMinSize(minWidth = StepperDefaults.ValueMinWidth)
                .semantics { liveRegion = LiveRegionMode.Polite },
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = value.toString(),
                style = AppTheme.typography.titleSmall.copy(
                    color = if (enabled) colors.text else colors.onDisabled,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
        StepButton(IconsRes.drawable.ic_add, increaseContentDescription, enabled && value < range.last) {
            onValueChange(stepped(value, step, range))
        }
    }
}

@Composable
private fun StepButton(icon: DrawableResource, description: String, enabled: Boolean, onStep: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val step by rememberUpdatedState(onStep)
    val stillEnabled by rememberUpdatedState(enabled)
    val colors = AppTheme.colors
    ControlFrame(
        onClick = onStep,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(StepperDefaults.Button)
            .then(if (enabled) Modifier.holdToRepeat(interactionSource, { stillEnabled }) { step() } else Modifier),
        look = ControlLook(
            rest = ControlColors(Color.Transparent, colors.accent, null, layer = colors.text),
            radius = StepperDefaults.ButtonRadius,
            seeThrough = true,
        ),
        enabled = enabled,
    ) { tint ->
        TintedIcon(rememberVectorPainter(vectorResource(icon)), tint, Modifier.size(StepperDefaults.Icon), description)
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
