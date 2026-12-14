package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import com.church.presenter.churchpresentermobile.composables.defaults.SelectionDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.collectIsKeyboardFocusedAsState
import com.church.presenter.churchpresentermobile.composables.foundation.controlState
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_remove_outlined
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * Pick several, from the Checkbox board: a 20dp box in a 48dp touch circle. With a
 * [label], the label toggles it too.
 *
 * @param checked whether it is ticked.
 * @param onCheckedChange called with the new value.
 * @param modifier applied to the control (and its label).
 * @param interactionSource drives the halo and the focus ring.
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
 * @param interactionSource drives the halo and the focus ring.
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
    val on = state != ToggleableState.Off
    val colors = AppTheme.colors.checkboxColors(on, enabled, error)
    val target = modifier.triStateToggleable(state, interactionSource, null, enabled, Role.Checkbox, onClick)
    MarkRow(label, enabled, interactionSource, target) {
        val shape = RoundedCornerShape(SelectionDefaults.BoxRadius)
        Box(
            Modifier
                .size(SelectionDefaults.Box)
                .background(colors.fill, shape)
                .border(SelectionDefaults.Border, colors.border, shape),
            contentAlignment = Alignment.Center,
        ) {
            val mark = when (state) {
                ToggleableState.On -> IconsRes.drawable.ic_check
                ToggleableState.Indeterminate -> IconsRes.drawable.ic_remove_outlined
                ToggleableState.Off -> null
            }
            mark?.let {
                val painter = rememberVectorPainter(vectorResource(it))
                TintedIcon(painter, colors.mark, Modifier.size(SelectionDefaults.Mark))
            }
        }
    }
}

/**
 * Pick one, from the Radio board: a 20dp ring with a dot when on, in a 48dp touch circle.
 *
 * @param selected whether it is the one picked.
 * @param onClick called when tapped.
 * @param modifier applied to the control (and its label).
 * @param interactionSource drives the halo and the focus ring.
 * @param label the text after the ring.
 * @param enabled whether it can be picked.
 */
@Composable
fun RadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    label: String? = null,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors.radioColors(selected, enabled)
    val target = modifier.selectable(selected, interactionSource, null, enabled, Role.RadioButton, onClick)
    MarkRow(label, enabled, interactionSource, target) {
        Box(
            Modifier
                .size(SelectionDefaults.Box)
                .border(SelectionDefaults.Border, colors.border, AppTheme.shapes.full),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(SelectionDefaults.Dot).background(colors.mark, AppTheme.shapes.full))
        }
    }
}

/** The 48dp circle a mark sits in, with its halo and focus ring, and the optional label. */
@Composable
private fun MarkRow(
    label: String?,
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    modifier: Modifier,
    mark: @Composable () -> Unit,
) {
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsKeyboardFocusedAsState()
    val state = controlState(enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
    val colors = AppTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(SelectionDefaults.Touch)
                .background(colors.halo(state), AppTheme.shapes.full)
                .focusRing(state, colors.focusRing, null, inside = true),
            contentAlignment = Alignment.Center,
        ) { mark() }
        label?.let {
            BasicText(
                text = it,
                modifier = Modifier.padding(start = SelectionDefaults.LabelGap),
                style = AppTheme.typography.bodyLarge.copy(color = if (enabled) colors.text else colors.onDisabled),
            )
        }
    }
}
