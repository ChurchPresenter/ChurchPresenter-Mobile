package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.TabDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.animatedStateFill
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberControlState
import com.church.presenter.churchpresentermobile.composables.model.TabItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Tabs inside a screen, from the Tabs board: 48dp with a hairline under it. Fixed tabs (2–4)
 * share the width; [scrollable] tabs (5+, or long labels) scroll.
 *
 * Tabs switch between sections of content; for a view or setting use the segmented button.
 *
 * @param tabs the tabs, in order.
 * @param selectedKey the tab on screen.
 * @param onSelect called with a tab's key when it is picked.
 * @param modifier applied to the row.
 * @param scrollable lets the tabs scroll instead of sharing the width.
 */
@Composable
fun TabRow(
    tabs: List<TabItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
) {
    val border = AppTheme.colors.border
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(TabDefaults.Height)
            .drawBehind {
                val y = size.height - TabDefaults.Hairline.toPx() / 2
                drawLine(border, Offset(0f, y), Offset(size.width, y), TabDefaults.Hairline.toPx())
            }
            .then(
                if (scrollable) {
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = TabDefaults.ScrollPadding)
                } else {
                    Modifier
                },
            )
            .selectableGroup(),
    ) {
        tabs.forEach { tab ->
            Tab(
                label = tab.label,
                selected = tab.key == selectedKey,
                onClick = { onSelect(tab.key) },
                modifier = if (scrollable) Modifier else Modifier.weight(1f),
                icon = tab.icon,
                enabled = tab.enabled,
            )
        }
    }
}

/**
 * One tab, from the Tabs board: a 14sp SemiBold label, muted at rest; selected, primary with
 * a 3dp indicator the width of the label.
 *
 * @param label the tab's text.
 * @param selected whether it is the tab on screen.
 * @param onClick called when it is tapped.
 * @param modifier applied to the tab.
 * @param icon a 20dp icon before the label.
 * @param enabled whether it can be picked.
 * @param interactionSource drives the hover, pressed and focus looks.
 */
@Composable
fun Tab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val colors = AppTheme.colors
    val state = rememberControlState(interactionSource, enabled)
    val ink = when {
        !enabled -> colors.onDisabled
        selected -> colors.accent
        else -> colors.muted
    }
    val fill = animatedStateFill(Color.Transparent, colors.text, state)
    val shape = RoundedCornerShape(topStart = TabDefaults.LayerRadius, topEnd = TabDefaults.LayerRadius)
    val density = LocalDensity.current
    var labelWidth by remember { mutableStateOf(0.dp) }
    Box(
        modifier = modifier
            .height(TabDefaults.Height)
            .background(fill, shape)
            .focusRing(state, colors.focusRing, null, inside = true)
            .selectable(selected, interactionSource, null, enabled, Role.Tab, onClick)
            .padding(horizontal = TabDefaults.Padding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.onSizeChanged { labelWidth = with(density) { it.width.toDp() } },
            horizontalArrangement = Arrangement.spacedBy(TabDefaults.IconGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let { TintedIcon(rememberVectorPainter(it), ink, Modifier.size(TabDefaults.IconSize)) }
            BasicText(
                text = label,
                style = AppTheme.typography.bodyMedium.copy(color = ink, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .width(labelWidth)
                    .height(TabDefaults.Indicator)
                    .background(
                        ink,
                        RoundedCornerShape(topStart = TabDefaults.Indicator, topEnd = TabDefaults.Indicator),
                    ),
            )
        }
    }
}
