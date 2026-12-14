package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.church.presenter.churchpresentermobile.composables.defaults.SelectionDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * An option that needs an icon or a line of explanation, from the Choice card board, on
 * Material3's [OutlinedCard]: an icon tile, a title and description, and a radio (or checkbox, when
 * [multi]) at the end.
 * The whole card is the target.
 *
 * @param title the option's name.
 * @param selected whether it is picked.
 * @param onClick called when tapped.
 * @param modifier applied to the card.
 * @param description a line explaining it; when disabled, say why here.
 * @param icon shown in a 40dp tile at the start.
 * @param multi several can be picked: a checkbox instead of a radio.
 * @param enabled whether it can be picked.
 * @param interactionSource drives the ripple and the focus ring.
 */
@Composable
fun ChoiceCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    multi: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    ChoiceFrame(selected, onClick, modifier, multi, enabled, interactionSource) { colors ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(SelectionDefaults.CardGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let { IconTile(it, colors) }
            Column(Modifier.weight(1f)) { ChoiceText(title, description, colors, TextAlign.Start) }
            ChoiceMark(selected, multi, enabled)
        }
    }
}

/**
 * A [ChoiceCard] with its content stacked and centered, from the Option tile board: three
 * to a row on phones.
 *
 * @param title the option's name.
 * @param selected whether it is picked.
 * @param onClick called when tapped.
 * @param modifier applied to the tile.
 * @param description a line under the title.
 * @param icon shown in a 40dp tile at the top.
 * @param multi several can be picked.
 * @param enabled whether it can be picked.
 * @param interactionSource drives the ripple and the focus ring.
 */
@Composable
fun OptionTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    multi: Boolean = false,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    ChoiceFrame(selected, onClick, modifier, multi, enabled, interactionSource) { colors ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SelectionDefaults.LabelGap),
        ) {
            icon?.let { IconTile(it, colors) }
            ChoiceText(title, description, colors, TextAlign.Center)
        }
    }
}

/** Material3's [OutlinedCard] in the board's colors; the whole card picks, with the ripple. */
@Composable
private fun ChoiceFrame(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    multi: Boolean,
    enabled: Boolean,
    interactionSource: MutableInteractionSource,
    content: @Composable (ChoiceColors) -> Unit,
) {
    val colors = AppTheme.colors.choiceColors(selected, enabled)
    val shape = RoundedCornerShape(SelectionDefaults.CardRadius)
    val target = if (multi) {
        Modifier.toggleable(selected, interactionSource, ripple(), enabled, Role.Checkbox) { onClick() }
    } else {
        Modifier.selectable(selected, interactionSource, ripple(), enabled, Role.RadioButton, onClick)
    }
    WithRipple(AppTheme.colors.text) {
        OutlinedCard(
            modifier = modifier
                .then(rememberFocusRing(interactionSource, enabled, SelectionDefaults.CardRadius))
                .clip(shape)
                .then(target),
            shape = shape,
            colors = CardDefaults.outlinedCardColors(containerColor = colors.fill, contentColor = colors.title),
            border = BorderStroke(colors.edgeWidth, colors.edge),
        ) {
            Box(Modifier.padding(SelectionDefaults.CardPadding)) { content(colors) }
        }
    }
}

@Composable
private fun IconTile(icon: ImageVector, colors: ChoiceColors) {
    Box(
        Modifier
            .size(SelectionDefaults.IconTile)
            .background(colors.tile, RoundedCornerShape(SelectionDefaults.IconTileRadius)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(SelectionDefaults.IconSize), tint = colors.icon)
    }
}

@Composable
private fun ChoiceText(title: String, description: String?, colors: ChoiceColors, align: TextAlign) {
    Text(title, color = colors.title, style = AppTheme.typography.labelLarge, textAlign = align)
    description?.let { Text(it, color = colors.description, style = AppTheme.typography.caption, textAlign = align) }
}

/** The card's Material3 radio or checkbox: it only shows the value, since the whole card is the target. */
@Composable
private fun ChoiceMark(selected: Boolean, multi: Boolean, enabled: Boolean) {
    if (multi) {
        Checkbox(
            checked = selected,
            onCheckedChange = null,
            enabled = enabled,
            colors = boardCheckboxColors(error = false),
        )
    } else {
        RadioButton(selected = selected, onClick = null, enabled = enabled, colors = boardRadioColors())
    }
}
