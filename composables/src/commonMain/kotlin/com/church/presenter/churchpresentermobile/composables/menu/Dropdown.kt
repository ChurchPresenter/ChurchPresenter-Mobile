package com.church.presenter.churchpresentermobile.composables.menu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.defaults.MobileMenuDefaults
import com.church.presenter.churchpresentermobile.composables.field.PickerField
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.composables.model.labelOf
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_more_vert
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/** A half turn: the chevron while the menu is open. */
private const val HALF_TURN = 180f

/**
 * A field that opens a list to pick one from, from the Dropdown menu board: Material3's
 * [ExposedDropdownMenuBox], restyled: read-only, with
 * a chevron that turns while the menu is open. The menu is as wide as the field.
 *
 * @param selectedKey the picked item's key, or null for none.
 * @param entries the menu's lines.
 * @param onSelect called with an item's key when it is picked.
 * @param label the field's label.
 * @param modifier applied to the field.
 * @param placeholder shown when nothing is picked.
 * @param enabled whether it can be opened.
 * @param interactionSource drives the field's hover look.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dropdown(
    selectedKey: String?,
    entries: List<MenuEntry>,
    onSelect: (String) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    var open by remember { mutableStateOf(false) }
    var fieldWidth by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val turn by animateFloatAsState(if (open) HALF_TURN else 0f, tween(TRANSITION_MILLIS, easing = EaseOut))
    ExposedDropdownMenuBox(
        expanded = open,
        onExpandedChange = { open = enabled && it },
    ) {
        PickerField(
            label = label,
            text = entries.labelOf(selectedKey),
            placeholder = placeholder,
            open = open,
            onOpen = null,
            // The caller's modifier sizes the field; Material's box around it only wraps.
            modifier = modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled)
                .onSizeChanged { fieldWidth = with(density) { it.width.toDp() } },
            enabled = enabled,
            interactionSource = interactionSource,
            trailing = {
                Icon(
                    vectorResource(IconsRes.drawable.ic_keyboard_arrow_down),
                    null,
                    Modifier.size(MobileMenuDefaults.ChevronSize).rotate(turn),
                )
            },
        )
        ExposedDropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            // The field's width, but never narrower than the board's menu.
            modifier = Modifier
                .widthIn(min = maxOf(fieldWidth, MobileMenuDefaults.MinWidth), max = MobileMenuDefaults.MaxWidth)
                .heightIn(max = MobileMenuDefaults.MaxHeight),
            matchAnchorWidth = false,
            shape = AppTheme.shapes.radius12,
            containerColor = AppTheme.colors.surface,
            tonalElevation = 0.dp,
            shadowElevation = AppTheme.elevation.level3,
            border = menuEdge(),
        ) {
            MenuColumn {
                MenuLines(entries, selectedKey) {
                    open = false
                    onSelect(it)
                }
            }
        }
    }
}

/**
 * The ⋮ button with its action menu, from the Dropdown menu board.
 *
 * @param entries the actions; a danger item goes last, after a divider.
 * @param onSelect called with an item's key when it is picked.
 * @param contentDescription what a screen reader says for the button: "More actions".
 * @param modifier applied to the button.
 * @param icon the button's icon.
 * @param enabled whether it can be opened.
 */
@Composable
fun OverflowMenu(
    entries: List<MenuEntry>,
    onSelect: (String) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = vectorResource(IconsRes.drawable.ic_more_vert),
    enabled: Boolean = true,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(icon, contentDescription, onClick = { open = true }, enabled = enabled)
        Menu(open, { open = false }, minWidth = MobileMenuDefaults.MinWidth) {
            MenuLines(entries, selectedKey = null) {
                open = false
                onSelect(it)
            }
        }
    }
}

/** [entries] as [MenuItem], [MenuHeader] and [MenuDivider] lines. */
@Composable
internal fun MenuLines(entries: List<MenuEntry>, selectedKey: String?, onPick: (String) -> Unit) {
    entries.forEach { entry ->
        when (entry) {
            is MenuEntry.Item -> MenuItem(
                text = entry.label,
                onClick = { onPick(entry.key) },
                modifier = entry.testTag?.let { Modifier.testTag(it) } ?: Modifier,
                icon = entry.icon,
                selected = entry.key == selectedKey,
                danger = entry.danger,
                enabled = entry.enabled,
            )
            is MenuEntry.Header -> MenuHeader(entry.title)
            MenuEntry.Divider -> MenuDivider()
        }
    }
}
