package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.foundation.Indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonColors
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.SelectionDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Pick several, from the Checkbox board: Material3's checkbox, restyled. A 20dp box in a
 * 48dp touch circle. With a [label], the label toggles it too.
 *
 * @param checked whether it is ticked.
 * @param onCheckedChange called with the new value.
 * @param modifier applied to the control (and its label).
 * @param interactionSource drives the ripple and the focus ring.
 * @param label the text after the box.
 * @param enabled whether it can be ticked.
 * @param error reddens the border; put the message under the group.
 */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    label: String? = null,
    enabled: Boolean = true,
    error: Boolean = false,
) {
    TriStateCheckbox(
        state = ToggleableState(checked),
        onClick = { onCheckedChange(!checked) },
        modifier = modifier,
        interactionSource = interactionSource,
        label = label,
        enabled = enabled,
        error = error,
    )
}

/**
 * A checkbox that can also be part-ticked (a dash), for "select all" over a mixed group.
 *
 * @param state on, off or indeterminate.
 * @param onClick called when tapped; the caller decides the next state.
 * @param modifier applied to the control (and its label).
 * @param interactionSource drives the ripple and the focus ring.
 * @param label the text after the box.
 * @param enabled whether it can be tapped.
 * @param error reddens the border.
 */
@Composable
fun TriStateCheckbox(
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    label: String? = null,
    enabled: Boolean = true,
    error: Boolean = false,
) {
    val target =
        Modifier.triStateToggleable(state, interactionSource, markRipple(label), enabled, Role.Checkbox, onClick)
    MarkRow(label, enabled, interactionSource, modifier, target, SelectionDefaults.CheckboxRadius) {
        TriStateCheckbox(state, onClick = null, enabled = enabled, colors = boardCheckboxColors(error))
    }
}

/**
 * Pick one, from the Radio board: Material3's radio button, restyled. A 20dp ring with a dot
 * when on, in a 48dp touch circle.
 *
 * With a null [onClick] it only shows the value, 24dp and not a target of its own: for a
 * card or row that is itself the selectable target, as Material's does.
 *
 * @param selected whether it is the one picked.
 * @param onClick called when tapped; null when the surrounding card or row takes the tap.
 * @param modifier applied to the control (and its label).
 * @param interactionSource drives the ripple and the focus ring.
 * @param label the text after the ring.
 * @param enabled whether it can be picked.
 */
@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    label: String? = null,
    enabled: Boolean = true,
) {
    if (onClick == null) {
        RadioButton(
            selected = selected,
            onClick = null,
            modifier = modifier,
            enabled = enabled,
            colors = boardRadioColors(),
        )
        return
    }
    val target = Modifier.selectable(selected, interactionSource, markRipple(label), enabled, Role.RadioButton, onClick)
    MarkRow(label, enabled, interactionSource, modifier, target, markRadius = null) {
        RadioButton(selected = selected, onClick = null, enabled = enabled, colors = boardRadioColors())
    }
}

/** A bare mark ripples in its 48dp circle; with a label, the whole row is the target and ripples. */
@Composable
private fun markRipple(label: String?): Indication =
    if (label == null) ripple(bounded = false, radius = SelectionDefaults.Touch / 2) else ripple()

/**
 * The mark in its 48dp touch circle, and the optional label after it. The focus ring
 * hugs the 20dp mark with [markRadius] (null for the radio's circle), not the touch
 * circle. [target] carries the click; Material's mark inside only draws the value.
 */
@Composable
private fun MarkRow(
    label: String?,
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    modifier: Modifier,
    target: Modifier,
    markRadius: Dp?,
    mark: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    WithRipple(colors.text) {
        Row(modifier.then(target), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(SelectionDefaults.Touch)
                    .then(
                        rememberFocusRing(
                            interactionSource,
                            enabled,
                            markRadius,
                            height = SelectionDefaults.Mark,
                            width = SelectionDefaults.Mark,
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) { mark() }
            label?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(start = SelectionDefaults.LabelGap, end = SelectionDefaults.LabelEnd),
                    color = if (enabled) colors.text else colors.onDisabled,
                    style = AppTheme.typography.bodyLarge,
                )
            }
        }
    }
}

/** The Checkbox board's looks, from [checkboxColors], as Material3's colors. */
@Composable
internal fun boardCheckboxColors(error: Boolean): CheckboxColors {
    val colors = AppTheme.colors
    val on = colors.checkboxColors(on = true, enabled = true, error = error)
    val off = colors.checkboxColors(on = false, enabled = true, error = error)
    val onDisabled = colors.checkboxColors(on = true, enabled = false, error = error)
    val offDisabled = colors.checkboxColors(on = false, enabled = false, error = error)
    return CheckboxColors(
        checkedCheckmarkColor = on.mark,
        uncheckedCheckmarkColor = off.mark,
        checkedBoxColor = on.fill,
        uncheckedBoxColor = off.fill,
        disabledCheckedBoxColor = onDisabled.fill,
        disabledUncheckedBoxColor = offDisabled.fill,
        disabledIndeterminateBoxColor = onDisabled.fill,
        checkedBorderColor = on.border,
        uncheckedBorderColor = off.border,
        disabledBorderColor = onDisabled.border,
        disabledUncheckedBorderColor = offDisabled.border,
        disabledIndeterminateBorderColor = onDisabled.border,
        disabledCheckmarkColor = onDisabled.mark,
    )
}

/** The Radio board's looks, from [radioColors], as Material3's colors. */
@Composable
internal fun boardRadioColors(): RadioButtonColors {
    val colors = AppTheme.colors
    return RadioButtonColors(
        selectedColor = colors.radioColors(selected = true, enabled = true).border,
        unselectedColor = colors.radioColors(selected = false, enabled = true).border,
        disabledSelectedColor = colors.radioColors(selected = true, enabled = false).border,
        disabledUnselectedColor = colors.radioColors(selected = false, enabled = false).border,
    )
}
