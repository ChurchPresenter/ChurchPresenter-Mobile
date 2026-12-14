package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.SwitchDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.animatedStateFill
import com.church.presenter.churchpresentermobile.composables.foundation.collectIsKeyboardFocusedAsState
import com.church.presenter.churchpresentermobile.composables.foundation.controlState
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** 56dp, or 72dp when there is a [description] line. */
internal fun toggleRowHeight(description: String?): Dp =
    if (description == null) SwitchDefaults.RowHeight else SwitchDefaults.RowHeightWithDescription

/**
 * A settings row whose whole width switches a setting, from the Switch and toggle row
 * board: 56dp, or 72dp with a description; the switch at the end. Group rows in a
 * [ListGroup][com.church.presenter.churchpresentermobile.composables.list.ListGroup].
 *
 * @param label what it switches.
 * @param checked whether it is on.
 * @param onCheckedChange called with the new value.
 * @param modifier applied to the row.
 * @param description a line under the label; when disabled, say why here.
 * @param enabled whether it can be switched.
 * @param interactionSource drives the row's hover, pressed and focus looks.
 */
@Composable
fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = AppTheme.colors
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsKeyboardFocusedAsState()
    val state = controlState(enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
    val fill = animatedStateFill(Color.Transparent, colors.text, state)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = toggleRowHeight(description))
            .background(fill)
            .focusRing(state, colors.focusRing, null, inside = true)
            .toggleable(checked, interactionSource, null, enabled, Role.Switch, onCheckedChange)
            .padding(horizontal = SwitchDefaults.RowPadding),
        horizontalArrangement = Arrangement.spacedBy(SwitchDefaults.RowGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(
                text = label,
                style = AppTheme.typography.bodyLarge.copy(
                    color = if (enabled) colors.text else colors.onDisabled,
                    fontWeight = FontWeight.Medium,
                ),
            )
            description?.let {
                BasicText(
                    text = it,
                    style = AppTheme.typography.caption.copy(color = if (enabled) colors.muted else colors.onDisabled),
                )
            }
        }
        // The row is the target: the switch only shows the value.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
