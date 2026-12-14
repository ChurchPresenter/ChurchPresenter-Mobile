package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFieldDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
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
 * @param interactionSource drives the ripple and the focus ring.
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
    WithRipple(colors.text) {
        IconButton(
            onClick = onClick,
            modifier = modifier
                .then(rememberFocusRing(interactionSource, enabled, MobileFieldDefaults.TrailingButtonRadius))
                .size(MobileFieldDefaults.TrailingButtonSize),
            enabled = enabled,
            colors = IconButtonColors(Color.Transparent, colors.muted, Color.Transparent, colors.onDisabled),
            interactionSource = interactionSource,
            shape = RoundedCornerShape(MobileFieldDefaults.TrailingButtonRadius),
        ) {
            Icon(icon, contentDescription, Modifier.size(MobileFieldDefaults.IconSize))
        }
    }
}
