package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.church.presenter.churchpresentermobile.composables.defaults.SelectionDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.collectIsKeyboardFocusedAsState
import com.church.presenter.churchpresentermobile.composables.foundation.controlState
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * An option that needs an icon or a line of explanation, from the Choice card board: an
 * icon tile, a title and description, and a radio (or checkbox, when [multi]) at the end.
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
 * @param interactionSource drives the card's pressed and focus looks.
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
 * @param interactionSource drives the tile's pressed and focus looks.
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
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsKeyboardFocusedAsState()
    val state = controlState(enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
    val colors = AppTheme.colors.choiceColors(selected, state)
    val fill by animateColorAsState(colors.fill, tween(TRANSITION_MILLIS, easing = EaseOut))
    val shape = RoundedCornerShape(SelectionDefaults.CardRadius)
    val target = if (multi) {
        Modifier.toggleable(selected, interactionSource, null, enabled, Role.Checkbox) { onClick() }
    } else {
        Modifier.selectable(selected, interactionSource, null, enabled, Role.RadioButton, onClick)
    }
    Box(
        modifier
            .focusRing(state, AppTheme.colors.focusRing, SelectionDefaults.CardRadius)
            .background(fill, shape)
            .border(colors.edgeWidth, colors.edge, shape)
            .then(target)
            .padding(SelectionDefaults.CardPadding),
    ) { content(colors) }
}

@Composable
private fun IconTile(icon: ImageVector, colors: ChoiceColors) {
    Box(
        Modifier
            .size(SelectionDefaults.IconTile)
            .background(colors.tile, RoundedCornerShape(SelectionDefaults.IconTileRadius)),
        contentAlignment = Alignment.Center,
    ) {
        TintedIcon(rememberVectorPainter(icon), colors.icon, Modifier.size(SelectionDefaults.IconSize))
    }
}

@Composable
private fun ChoiceText(title: String, description: String?, colors: ChoiceColors, align: TextAlign) {
    BasicText(title, style = AppTheme.typography.labelLarge.copy(color = colors.title, textAlign = align))
    description?.let {
        BasicText(it, style = AppTheme.typography.caption.copy(color = colors.description, textAlign = align))
    }
}

/** The card's radio or checkbox: it only shows the value, since the whole card is the target. */
@Composable
private fun ChoiceMark(selected: Boolean, multi: Boolean, enabled: Boolean) {
    val colors = if (multi) {
        AppTheme.colors.checkboxColors(selected, enabled, error = false)
    } else {
        AppTheme.colors.radioColors(selected, enabled)
    }
    val shape = if (multi) RoundedCornerShape(SelectionDefaults.BoxRadius) else AppTheme.shapes.full
    Box(
        Modifier
            .size(SelectionDefaults.Box)
            .background(colors.fill, shape)
            .border(SelectionDefaults.Border, colors.border, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected && !multi) Box(Modifier.size(SelectionDefaults.Dot).background(colors.mark, AppTheme.shapes.full))
        if (selected && multi) {
            TintedIcon(
                rememberVectorPainter(vectorResource(IconsRes.drawable.ic_check)),
                colors.mark,
                Modifier.size(SelectionDefaults.Mark),
            )
        }
    }
}
