package com.church.presenter.churchpresentermobile.composables.live

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.church.presenter.churchpresentermobile.composables.defaults.LiveDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.foundation.ControlFrame
import com.church.presenter.churchpresentermobile.composables.foundation.ControlLook
import com.church.presenter.churchpresentermobile.composables.model.LiveState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * What the screen is showing, from the Live status board: a red dot and LIVE, or a gray
 * dot and BLANK, with the slide position. Tapping opens the live screen.
 *
 * @param state live or blank.
 * @param label the state's word, "Live" or "Blank"; drawn in capitals.
 * @param onClick called when the chip is tapped.
 * @param modifier applied to the chip.
 * @param position where in the item the screen is, such as "3/8".
 * @param interactionSource drives the pressed look.
 */
@Composable
fun LiveChip(
    state: LiveState,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    position: String? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = AppTheme.colors
    val live = state == LiveState.Live
    ControlFrame(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.height(LiveDefaults.ChipHeight),
        look = ControlLook(ControlColors(colors.surface, colors.text, colors.border), radius = null),
        enabled = true,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = LiveDefaults.ChipPadding),
            horizontalArrangement = Arrangement.spacedBy(LiveDefaults.ChipGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dot = if (live) colors.live else colors.muted
            Box(Modifier.size(LiveDefaults.Dot).background(dot, AppTheme.shapes.full))
            BasicText(
                text = label.uppercase(),
                style = AppTheme.typography.labelSmall.copy(
                    color = if (live) colors.danger else colors.text,
                    fontWeight = FontWeight.Bold,
                ),
            )
            position?.let { BasicText(it, style = AppTheme.typography.labelSmall.copy(color = colors.muted)) }
        }
    }
}
