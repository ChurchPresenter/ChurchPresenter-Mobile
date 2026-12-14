package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileSwitchDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** 56dp, or 72dp when there is a [description] line. */
internal fun toggleRowHeight(description: String?): Dp =
    if (description == null) MobileSwitchDefaults.RowHeight else MobileSwitchDefaults.RowHeightWithDescription

/**
 * A settings row whose whole width switches a setting, from the Switch and toggle row
 * board, on Material3's [ListItem]: 56dp, or 72dp with a description; the switch at the end. Group rows in a
 * [ListGroup][com.church.presenter.churchpresentermobile.composables.list.ListGroup].
 *
 * @param label what it switches.
 * @param checked whether it is on.
 * @param onCheckedChange called with the new value.
 * @param modifier applied to the row.
 * @param description a line under the label; when disabled, say why here.
 * @param enabled whether it can be switched.
 * @param interactionSource drives the ripple and the focus ring.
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
    val text = if (enabled) colors.text else colors.onDisabled
    WithRipple(colors.text) {
        ListItem(
            headlineContent = {
                Text(label, style = AppTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            },
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = toggleRowHeight(description))
                .then(rememberFocusRing(interactionSource, enabled, null, inside = true))
                .toggleable(checked, interactionSource, ripple(), enabled, Role.Switch, onCheckedChange),
            supportingContent = description?.let { { Text(it, style = AppTheme.typography.caption) } },
            // The row is the target: the switch only shows the value.
            trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = text,
                supportingColor = if (enabled) colors.muted else colors.onDisabled,
            ),
        )
    }
}
