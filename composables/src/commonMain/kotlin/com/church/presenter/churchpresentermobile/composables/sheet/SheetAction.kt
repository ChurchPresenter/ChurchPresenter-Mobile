package com.church.presenter.churchpresentermobile.composables.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.church.presenter.churchpresentermobile.composables.defaults.BottomSheetDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.animatedStateFill
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberControlState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * One action in a [BottomSheet], from its action row: 56dp, a 22dp icon and the text.
 *
 * @param text what it does.
 * @param onClick called when it is tapped.
 * @param modifier applied to the row.
 * @param icon a 22dp icon before the text.
 * @param danger draws it in the danger color: delete, remove. Put it last.
 * @param enabled whether it can be tapped.
 * @param interactionSource drives the hover, pressed and focus looks.
 */
@Composable
fun SheetAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    danger: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = AppTheme.colors
    val state = rememberControlState(interactionSource, enabled)
    val fill = animatedStateFill(Color.Transparent, colors.text, state)
    val (ink, iconInk) = when {
        !enabled -> colors.onDisabled to colors.onDisabled
        danger -> colors.danger to colors.danger
        else -> colors.text to colors.secondary
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(BottomSheetDefaults.ActionHeight)
            .background(fill, AppTheme.shapes.radius12)
            .focusRing(state, colors.focusRing, AppTheme.radius.radius12, inside = true)
            .clickable(interactionSource, null, enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = BottomSheetDefaults.ActionPadding),
        horizontalArrangement = Arrangement.spacedBy(BottomSheetDefaults.ActionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { TintedIcon(rememberVectorPainter(it), iconInk, Modifier.size(BottomSheetDefaults.ActionIcon)) }
        BasicText(text, style = AppTheme.typography.bodyLarge.copy(color = ink, fontWeight = FontWeight.Medium))
    }
}
