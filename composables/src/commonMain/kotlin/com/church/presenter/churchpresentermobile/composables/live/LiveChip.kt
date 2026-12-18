package com.church.presenter.churchpresentermobile.composables.live

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.LiveDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.model.LiveState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * What the screen is showing, from the Live status board: a red dot and LIVE, or a gray
 * dot and BLANK, with the slide position. Tapping opens the live screen. Material3's
 * [AssistChip], restyled.
 *
 * @param state live or blank.
 * @param label the state's word, "Live" or "Blank"; drawn in capitals.
 * @param onClick called when the chip is tapped.
 * @param modifier applied to the chip.
 * @param position where in the item the screen is, such as "3/8".
 * @param interactionSource drives the ripple and the focus ring.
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
    WithRipple(colors.text) {
        AssistChip(
            onClick = onClick,
            label = {
                Text(
                    text = label.uppercase(),
                    color = if (live) colors.danger else colors.text,
                    style = AppTheme.typography.labelSmallBold,
                )
                position?.let {
                    Text(
                        text = it,
                        modifier = Modifier.padding(start = LiveDefaults.ChipGap),
                        color = colors.muted,
                        style = AppTheme.typography.labelSmall,
                    )
                }
            },
            modifier = modifier.height(LiveDefaults.ChipHeight).then(
                rememberFocusRing(
                    interactionSource,
                    true,
                    null,
                    height = LiveDefaults.ChipHeight,
                ),
            ),
            leadingIcon = {
                val dot = if (live) colors.live else colors.muted
                Box(Modifier.size(LiveDefaults.Dot).background(dot, AppTheme.shapes.full))
            },
            shape = AppTheme.shapes.full,
            colors = AssistChipDefaults.assistChipColors(containerColor = colors.surface, labelColor = colors.text),
            border = BorderStroke(1.dp, colors.border),
            interactionSource = interactionSource,
        )
    }
}
