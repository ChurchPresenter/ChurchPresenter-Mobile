package com.church.presenter.churchpresentermobile.composables.chip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ChipColors
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileChipDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * A toggle chip, from the Chips board: Material3's [androidx.compose.material3.FilterChip],
 * restyled. Several can be on, and a check shows when on.
 *
 * 32dp visible in a 48dp touch area.
 *
 * @param label the chip's text.
 * @param selected whether it is on.
 * @param onSelectedChange called with the new value when it is tapped.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the ripple and the focus ring.
 * @param icon a 16dp icon before the label; the check takes its place when on.
 * @param color a content-type tint, for a kind chip.
 * @param enabled whether it can be tapped.
 * @param dropdown draws a trailing chevron: tapping opens a menu to pick from.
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
    dropdown: Boolean = false,
) {
    val rest = AppTheme.colors.chipRest(selected, color)
    val off = AppTheme.colors.chipRest(false, color)
    val on = AppTheme.colors.chipRest(true, color)
    val disabled = disabledChip()
    WithRipple(rest.layer) {
        FilterChip(
            selected = selected,
            onClick = { onSelectedChange(!selected) },
            label = { ChipLabel(label) },
            modifier = modifier.then(
                rememberFocusRing(
                    interactionSource,
                    enabled,
                    null,
                    height = MobileChipDefaults.Height,
                ),
            ),
            enabled = enabled,
            leadingIcon = (if (selected) vectorResource(IconsRes.drawable.ic_check) else icon)?.let { chipIcon(it) },
            trailingIcon = dropdownChevron(dropdown),
            shape = AppTheme.shapes.full,
            colors = SelectableChipColors(
                containerColor = off.container,
                labelColor = off.content,
                leadingIconColor = off.content,
                trailingIconColor = off.content,
                disabledContainerColor = disabled.container,
                disabledLabelColor = disabled.content,
                disabledLeadingIconColor = disabled.content,
                disabledTrailingIconColor = disabled.content,
                selectedContainerColor = on.container,
                disabledSelectedContainerColor = disabled.container,
                selectedLabelColor = on.content,
                selectedLeadingIconColor = on.content,
                selectedTrailingIconColor = on.content,
            ),
            border = chipEdge(rest, enabled),
            interactionSource = interactionSource,
        )
    }
}

/**
 * A chip that does one thing, from the Chips board: insert a verse, apply a preset. Material3's
 * [AssistChip], restyled.
 *
 * @param label the chip's text.
 * @param onClick called when it is tapped.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the ripple and the focus ring.
 * @param icon a 16dp icon before the label.
 * @param color a content-type tint, for a kind chip.
 * @param enabled whether it can be tapped.
 * @param dropdown draws a trailing chevron: tapping opens a menu to pick from.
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
    dropdown: Boolean = false,
) {
    val rest = AppTheme.colors.chipRest(false, color)
    WithRipple(rest.layer) {
        AssistChip(
            onClick = onClick,
            label = { ChipLabel(label) },
            modifier = modifier.then(
                rememberFocusRing(
                    interactionSource,
                    enabled,
                    null,
                    height = MobileChipDefaults.Height,
                ),
            ),
            enabled = enabled,
            leadingIcon = icon?.let { chipIcon(it) },
            trailingIcon = dropdownChevron(dropdown),
            shape = AppTheme.shapes.full,
            colors = chipColors(rest),
            border = chipEdge(rest, enabled),
            interactionSource = interactionSource,
        )
    }
}

/**
 * Something the operator added, from the Chips board: a chosen songbook, a song tag. Material3's
 * [androidx.compose.material3.InputChip], restyled. Its × removes it.
 *
 * @param label the chip's text.
 * @param onRemove called by the ×.
 * @param removeContentDescription what a screen reader says for the ×: "Remove Hymns".
 * @param modifier applied to the chip.
 * @param interactionSource drives the chip's ripple and focus ring.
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
    val rest = AppTheme.colors.chipRest(false, color)
    val colors = chipColors(rest)
    WithRipple(rest.layer, ripple = onClick != null) {
        InputChip(
            selected = false,
            onClick = onClick ?: {},
            label = { ChipLabel(label) },
            modifier = modifier.then(
                rememberFocusRing(
                    interactionSource,
                    enabled && onClick != null,
                    null,
                    height = MobileChipDefaults.Height,
                ),
            ),
            enabled = enabled,
            leadingIcon = icon?.let { chipIcon(it) },
            trailingIcon = { RemoveButton(removeContentDescription, onRemove, enabled, rest.layer) },
            shape = AppTheme.shapes.full,
            colors = SelectableChipColors(
                containerColor = colors.containerColor,
                labelColor = colors.labelColor,
                leadingIconColor = colors.leadingIconContentColor,
                trailingIconColor = colors.trailingIconContentColor,
                disabledContainerColor = colors.disabledContainerColor,
                disabledLabelColor = colors.disabledLabelColor,
                disabledLeadingIconColor = colors.disabledLeadingIconContentColor,
                disabledTrailingIconColor = colors.disabledTrailingIconContentColor,
                selectedContainerColor = colors.containerColor,
                disabledSelectedContainerColor = colors.disabledContainerColor,
                selectedLabelColor = colors.labelColor,
                selectedLeadingIconColor = colors.leadingIconContentColor,
                selectedTrailingIconColor = colors.trailingIconContentColor,
            ),
            border = chipEdge(rest, enabled),
            interactionSource = interactionSource,
        )
    }
}

/** The ×: a Material3 [IconButton] the size the board draws, inside the chip. */
@Composable
private fun RemoveButton(description: String, onRemove: () -> Unit, enabled: Boolean, layer: Color) {
    WithRipple(layer) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            IconButton(onClick = onRemove, modifier = Modifier.size(MobileChipDefaults.RemoveSize), enabled = enabled) {
                Icon(
                    vectorResource(IconsRes.drawable.ic_close),
                    description,
                    Modifier.size(MobileChipDefaults.RemoveIconSize),
                )
            }
        }
    }
}

@Composable
private fun ChipLabel(label: String) {
    Text(label, style = AppTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

private fun chipIcon(icon: ImageVector): @Composable () -> Unit = {
    Icon(icon, null, Modifier.size(MobileChipDefaults.IconSize))
}

/** The solid disabled look every chip shares. */
@Composable
private fun disabledChip(): ControlColors {
    val colors = AppTheme.colors
    return ControlColors(colors.disabledContainer, colors.onDisabled, colors.disabledOutline)
}

/** A chip's colors from its [rest] look, with the solid disabled ones. */
@Composable
private fun chipColors(rest: ControlColors): ChipColors {
    val disabled = disabledChip()
    return ChipColors(
        containerColor = rest.container,
        labelColor = rest.content,
        leadingIconContentColor = rest.content,
        trailingIconContentColor = rest.content,
        disabledContainerColor = disabled.container,
        disabledLabelColor = disabled.content,
        disabledLeadingIconContentColor = disabled.content,
        disabledTrailingIconContentColor = disabled.content,
    )
}

/** The board's 1dp edge: the rest edge, or the disabled outline. */
@Composable
private fun chipEdge(rest: ControlColors, enabled: Boolean): BorderStroke? =
    (if (enabled) rest.edge else disabledChip().edge)?.let { BorderStroke(1.dp, it) }

/** The ▾ after a chip's label when tapping it opens a menu, or nothing. */
@Composable
private fun dropdownChevron(dropdown: Boolean): (@Composable () -> Unit)? =
    if (dropdown) chipIcon(vectorResource(IconsRes.drawable.ic_keyboard_arrow_down)) else null
