package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileIconButtonDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.disabledLook
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

internal fun AppColors.iconButtonRest(style: IconButtonStyle): ControlColors = when (style) {
    IconButtonStyle.Plain -> ControlColors(Color.Transparent, secondary, null, layer = text)
    IconButtonStyle.Accent -> ControlColors(Color.Transparent, accent, null)
    IconButtonStyle.Critical -> ControlColors(Color.Transparent, danger, null)
    IconButtonStyle.Tile -> ControlColors(surface, secondary, border, layer = text)
}

/**
 * A 48dp button showing only an icon, from the Icon and floating buttons board: Material3's
 * [IconButton], or [OutlinedIconButton] for the Tile style, restyled to the board.
 *
 * @param icon the icon, drawn at 24dp.
 * @param contentDescription what the button does, for a screen reader: the only label it has.
 * @param onClick called when the button is pressed.
 * @param modifier applied to the button.
 * @param interactionSource drives the ripple and the focus ring.
 * @param style [IconButtonStyle.Plain] (gear, menu), [IconButtonStyle.Accent] (back) or
 *   [IconButtonStyle.Tile] (header settings, cast).
 * @param enabled whether the button can be pressed.
 */
@Composable
fun IconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    style: IconButtonStyle = IconButtonStyle.Plain,
    enabled: Boolean = true,
) {
    val rest = AppTheme.colors.iconButtonRest(style)
    val tile = style == IconButtonStyle.Tile
    val inactive = AppTheme.colors.disabledLook(rest, seeThrough = !tile)
    val colors = IconButtonColors(rest.container, rest.content, inactive.container, inactive.content)
    val shape = RoundedCornerShape(MobileIconButtonDefaults.Radius)
    val frame = modifier
        .then(rememberFocusRing(interactionSource, enabled, MobileIconButtonDefaults.Radius))
        .size(MobileIconButtonDefaults.Size)
    val glyph: @Composable () -> Unit = {
        Icon(icon, contentDescription, Modifier.size(MobileIconButtonDefaults.IconSize))
    }
    WithRipple(rest.layer) {
        if (tile) {
            val edge = BorderStroke(1.dp, (if (enabled) rest.edge else inactive.edge) ?: AppTheme.colors.border)
            OutlinedIconButton(onClick, frame, enabled, shape, colors, edge, interactionSource, glyph)
        } else {
            IconButton(onClick, frame, enabled, colors, interactionSource, shape, glyph)
        }
    }
}
