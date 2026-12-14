package com.church.presenter.churchpresentermobile.composables.sheet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.church.presenter.churchpresentermobile.composables.defaults.MobileBottomSheetDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * One action in a [BottomSheet], from its action row: Material3's [ListItem], 56dp, a 22dp
 * icon and the text.
 *
 * @param text what it does.
 * @param onClick called when it is tapped.
 * @param modifier applied to the row.
 * @param icon a 22dp icon before the text.
 * @param danger draws it in the danger color: delete, remove. Put it last.
 * @param enabled whether it can be tapped.
 * @param interactionSource drives the ripple and the focus ring.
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
    val (ink, iconInk) = when {
        !enabled -> colors.onDisabled to colors.onDisabled
        danger -> colors.danger to colors.danger
        else -> colors.text to colors.secondary
    }
    WithRipple(colors.text) {
        ListItem(
            headlineContent = { Text(text, style = AppTheme.typography.bodyLargeMedium) },
            modifier = modifier
                .fillMaxWidth()
                .height(MobileBottomSheetDefaults.ActionHeight)
                .clip(AppTheme.shapes.radius12)
                .then(rememberFocusRing(interactionSource, enabled, AppTheme.radius.radius12, inside = true))
                .clickable(interactionSource, ripple(), enabled, role = Role.Button, onClick = onClick),
            leadingContent = icon?.let { { Icon(it, null, Modifier.size(MobileBottomSheetDefaults.ActionIcon)) } },
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = ink,
                leadingIconColor = iconInk,
                disabledHeadlineColor = ink,
                disabledLeadingIconColor = iconInk,
            ),
        )
    }
}
