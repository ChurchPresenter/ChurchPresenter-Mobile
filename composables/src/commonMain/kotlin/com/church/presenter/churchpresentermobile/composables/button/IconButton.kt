package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.church.presenter.churchpresentermobile.composables.defaults.MobileIconButtonDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.foundation.ControlFrame
import com.church.presenter.churchpresentermobile.composables.foundation.ControlLook
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

internal fun AppColors.iconButtonRest(style: IconButtonStyle): ControlColors = when (style) {
    IconButtonStyle.Plain -> ControlColors(Color.Transparent, secondary, null, layer = text)
    IconButtonStyle.Accent -> ControlColors(Color.Transparent, accent, null)
    IconButtonStyle.Tile -> ControlColors(surface, secondary, border, layer = text)
    IconButtonStyle.Ink -> ControlColors(text, background, null)
}

/**
 * A 48dp button showing only an icon, from the Icon and floating buttons board.
 *
 * @param icon the icon, drawn at 24dp.
 * @param contentDescription what the button does, for a screen reader: the only label it has.
 * @param onClick called when the button is pressed.
 * @param modifier applied to the button.
 * @param interactionSource drives the hover, pressed and focus looks.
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
    ControlFrame(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.size(MobileIconButtonDefaults.Size),
        look = ControlLook(
            rest = AppTheme.colors.iconButtonRest(style),
            radius = MobileIconButtonDefaults.Radius,
            seeThrough = style == IconButtonStyle.Plain || style == IconButtonStyle.Accent,
        ),
        enabled = enabled,
    ) { content ->
        TintedIcon(
            icon = rememberVectorPainter(icon),
            tint = content,
            modifier = Modifier.size(MobileIconButtonDefaults.IconSize),
            description = contentDescription,
        )
    }
}
