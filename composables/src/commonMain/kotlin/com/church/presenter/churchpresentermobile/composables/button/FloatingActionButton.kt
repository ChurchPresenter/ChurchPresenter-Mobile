package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.church.presenter.churchpresentermobile.composables.defaults.BadgeDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.MobileFabDefaults
import com.church.presenter.churchpresentermobile.composables.feedback.Badge
import com.church.presenter.churchpresentermobile.composables.foundation.ControlFrame
import com.church.presenter.churchpresentermobile.composables.foundation.ControlLook
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.floatingRest
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A 56dp floating button, from the Icon and floating buttons board.
 *
 * Floats at level 2; hovered rises to 3, pressed drops to 1, disabled is flat. Stacked
 * floating buttons sit 12dp apart, 16dp from the screen edge, above the tab bar.
 *
 * @param icon the icon, drawn at 24dp.
 * @param contentDescription what the button does, for a screen reader.
 * @param onClick called when the button is pressed.
 * @param modifier applied to the button.
 * @param interactionSource drives the hover, pressed and focus looks.
 * @param intent [ButtonIntent.Success] sends to the screen, [ButtonIntent.Warning] adds to the
 *   schedule, [ButtonIntent.Critical] clears or pauses, [ButtonIntent.Neutral] selects.
 * @param enabled whether the button can be pressed.
 * @param badge a count over the top-right corner; 0 shows none.
 */
@Composable
fun FloatingActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    intent: ButtonIntent = ButtonIntent.Success,
    enabled: Boolean = true,
    badge: Int = 0,
) {
    val elevation = AppTheme.elevation
    Box(modifier = modifier) {
        ControlFrame(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier.size(MobileFabDefaults.Size),
            look = ControlLook(
                rest = AppTheme.colors.floatingRest(intent),
                radius = MobileFabDefaults.Radius,
                shadow = elevation.level2,
                hoveredShadow = elevation.level3,
                pressedShadow = elevation.level1,
            ),
            enabled = enabled,
        ) { content ->
            TintedIcon(
                icon = rememberVectorPainter(icon),
                tint = content,
                modifier = Modifier.size(MobileFabDefaults.IconSize),
                description = contentDescription,
            )
        }
        Badge(
            count = badge,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = BadgeDefaults.Offset, y = -BadgeDefaults.Offset),
        )
    }
}
