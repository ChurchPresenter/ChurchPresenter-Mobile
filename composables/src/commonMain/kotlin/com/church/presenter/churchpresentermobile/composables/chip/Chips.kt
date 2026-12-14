package com.church.presenter.churchpresentermobile.composables.chip

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileChipDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.foundation.ControlFrame
import com.church.presenter.churchpresentermobile.composables.foundation.ControlLook
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * A toggle chip, from the Chips board: several can be on, and a check shows when on.
 *
 * 32dp visible in a 48dp touch area.
 *
 * @param label the chip's text.
 * @param selected whether it is on.
 * @param onSelectedChange called with the new value when it is tapped.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the hover, pressed and focus looks.
 * @param icon a 16dp icon before the label; the check takes its place when on.
 * @param color a content-type tint, for a kind chip.
 * @param enabled whether it can be tapped.
 */
@Composable
fun FilterChip(
    label: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    icon: ImageVector? = null,
    color: ChipColor = ChipColor.Neutral,
    enabled: Boolean = true,
) {
    ChipFrame(
        rest = AppTheme.colors.chipRest(selected, color),
        onClick = { onSelectedChange(!selected) },
        interactionSource = interactionSource,
        modifier = modifier,
        enabled = enabled,
        role = Role.Checkbox,
        toggled = selected,
    ) { content ->
        ChipContent(label, if (selected) vectorResource(IconsRes.drawable.ic_check) else icon, content)
    }
}

/**
 * A chip that does one thing, from the Chips board: insert a verse, apply a preset.
 *
 * @param label the chip's text.
 * @param onClick called when it is tapped.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the hover, pressed and focus looks.
 * @param icon a 16dp icon before the label.
 * @param color a content-type tint, for a kind chip.
 * @param enabled whether it can be tapped.
 */
@Composable
fun ActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    icon: ImageVector? = null,
    color: ChipColor = ChipColor.Neutral,
    enabled: Boolean = true,
) {
    ChipFrame(AppTheme.colors.chipRest(false, color), onClick, interactionSource, modifier, enabled) { content ->
        ChipContent(label, icon, content)
    }
}

/**
 * Something the operator added, from the Chips board: a chosen songbook, a song tag. Its ×
 * removes it, with its own 48dp touch area.
 *
 * @param label the chip's text.
 * @param onRemove called by the ×.
 * @param removeContentDescription what a screen reader says for the ×: "Remove Hymns".
 * @param modifier applied to the chip.
 * @param interactionSource drives the chip's hover, pressed and focus looks.
 * @param icon a 16dp icon before the label.
 * @param onClick called when the chip itself is tapped; null makes only the × tappable.
 * @param color a content-type tint, for a kind chip.
 * @param enabled whether it can be tapped.
 */
@Composable
fun InputChip(
    label: String,
    onRemove: () -> Unit,
    removeContentDescription: String,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    color: ChipColor = ChipColor.Neutral,
    enabled: Boolean = true,
) {
    ChipFrame(
        rest = AppTheme.colors.chipRest(false, color),
        onClick = onClick ?: {},
        interactionSource = interactionSource,
        modifier = modifier,
        enabled = enabled,
        clickable = onClick != null,
        endPadding = MobileChipDefaults.RemoveEndPadding,
    ) { content ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChipContent(label, icon, content)
            RemoveButton(removeContentDescription, onRemove, enabled, content)
        }
    }
}

@Composable
private fun RemoveButton(description: String, onRemove: () -> Unit, enabled: Boolean, content: Color) {
    ControlFrame(
        onClick = onRemove,
        interactionSource = remember { MutableInteractionSource() },
        modifier = Modifier.size(MobileChipDefaults.RemoveSize),
        look = ControlLook(ControlColors(Color.Transparent, content, null), radius = null, seeThrough = true),
        enabled = enabled,
    ) { tint ->
        TintedIcon(
            icon = rememberVectorPainter(vectorResource(IconsRes.drawable.ic_close)),
            tint = tint,
            modifier = Modifier.size(MobileChipDefaults.RemoveIconSize),
            description = description,
        )
    }
}

@Composable
private fun ChipFrame(
    rest: ControlColors,
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    modifier: Modifier,
    enabled: Boolean,
    role: Role = Role.Button,
    toggled: Boolean? = null,
    clickable: Boolean = true,
    endPadding: Dp = MobileChipDefaults.Padding,
    content: @Composable (Color) -> Unit,
) {
    // The 48dp touch area takes the tap; the 32dp chip inside only draws its state.
    val target = when {
        !clickable -> Modifier
        toggled != null -> Modifier.toggleable(toggled, interactionSource, null, enabled, role) { onClick() }
        else -> Modifier.clickable(interactionSource, null, enabled, role = role, onClick = onClick)
    }
    Box(modifier.heightIn(min = MobileChipDefaults.TouchHeight).then(target), contentAlignment = Alignment.Center) {
        ControlFrame(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = Modifier.height(MobileChipDefaults.Height),
            look = ControlLook(rest, radius = null),
            enabled = enabled,
            clickable = false,
        ) { tint ->
            Box(Modifier.padding(start = MobileChipDefaults.IconSidePadding, end = endPadding)) { content(tint) }
        }
    }
}

@Composable
private fun ChipContent(label: String, icon: ImageVector?, tint: Color) {
    Row(
        modifier = Modifier.padding(
            start = if (icon == null) MobileChipDefaults.LabelExtraPadding else MobileChipDefaults.None,
        ),
        horizontalArrangement = Arrangement.spacedBy(MobileChipDefaults.IconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { TintedIcon(rememberVectorPainter(it), tint, Modifier.size(MobileChipDefaults.IconSize)) }
        BasicText(
            text = label,
            style = AppTheme.typography.labelMedium.copy(color = tint),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
