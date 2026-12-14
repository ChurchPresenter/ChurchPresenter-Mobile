package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFieldDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.foundation.ControlFrame
import com.church.presenter.churchpresentermobile.composables.foundation.ControlLook
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The 40dp button inside the end of a [TextField]: clear, show password. Smaller than an
 * [IconButton][com.church.presenter.churchpresentermobile.composables.button.IconButton] so
 * it sits within the 52dp field; the field around it makes up the 48dp touch area.
 *
 * @param icon the icon, 20dp.
 * @param contentDescription what it does, for a screen reader.
 * @param onClick called when it is pressed.
 * @param modifier applied to the button.
 * @param enabled whether it can be pressed.
 * @param interactionSource drives the hover, pressed and focus looks.
 */
@Composable
fun FieldIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    ControlFrame(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.size(MobileFieldDefaults.TrailingButtonSize),
        look = ControlLook(
            rest = ControlColors(Color.Transparent, colors.muted, null, layer = colors.text),
            radius = MobileFieldDefaults.TrailingButtonRadius,
            seeThrough = true,
        ),
        enabled = enabled,
    ) { content ->
        TintedIcon(
            icon = rememberVectorPainter(icon),
            tint = content,
            modifier = Modifier.size(MobileFieldDefaults.IconSize),
            description = contentDescription,
        )
    }
}
