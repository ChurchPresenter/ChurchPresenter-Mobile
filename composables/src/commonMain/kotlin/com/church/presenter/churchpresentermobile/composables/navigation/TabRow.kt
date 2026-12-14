package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.TabIndicatorScope
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.TabDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.model.TabItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import androidx.compose.material3.HorizontalDivider as MaterialHorizontalDivider
import androidx.compose.material3.Tab as MaterialTab

/**
 * Tabs inside a screen, from the Tabs board: Material3's [PrimaryTabRow] (or
 * [PrimaryScrollableTabRow]) restyled, 48dp with a hairline under it. Fixed tabs (2–4)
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
    val colors = AppTheme.colors
    val selected = tabs.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val indicator: @Composable TabIndicatorScope.() -> Unit = {
        TabRowDefaults.PrimaryIndicator(
            modifier = Modifier.tabIndicatorOffset(selected, matchContentSize = true),
            width = Dp.Unspecified,
            height = TabDefaults.Indicator,
            color = colors.accent,
            shape = RoundedCornerShape(topStart = TabDefaults.Indicator, topEnd = TabDefaults.Indicator),
        )
    }
    val divider: @Composable () -> Unit = {
        MaterialHorizontalDivider(thickness = TabDefaults.Hairline, color = colors.border)
    }
    val content: @Composable () -> Unit = {
        tabs.forEach { tab ->
            Tab(
                label = tab.label,
                selected = tab.key == selectedKey,
                onClick = { onSelect(tab.key) },
                icon = tab.icon,
                enabled = tab.enabled,
            )
        }
    }
    if (scrollable) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selected,
            modifier = modifier.fillMaxWidth(),
            containerColor = Color.Transparent,
            contentColor = colors.muted,
            edgePadding = TabDefaults.ScrollPadding,
            indicator = indicator,
            divider = divider,
            minTabWidth = 0.dp,
            tabs = content,
        )
    } else {
        PrimaryTabRow(
            selectedTabIndex = selected,
            modifier = modifier.fillMaxWidth(),
            containerColor = Color.Transparent,
            contentColor = colors.muted,
            indicator = indicator,
            divider = divider,
            tabs = content,
        )
    }
}

/**
 * One tab, from the Tabs board, on Material3's [MaterialTab]: a 14sp SemiBold label, muted at rest;
 * selected, primary; the
 * [TabRow] draws the 3dp indicator the width of the label.
 *
 * @param label the tab's text.
 * @param selected whether it is the tab on screen.
 * @param onClick called when it is tapped.
 * @param modifier applied to the tab.
 * @param icon a 20dp icon before the label.
 * @param enabled whether it can be picked.
 * @param interactionSource drives the ripple and the focus ring.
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
    WithRipple(colors.text, ripple = enabled) {
        MaterialTab(
            selected = selected,
            onClick = onClick,
            modifier = modifier
                .height(TabDefaults.Height)
                .then(rememberFocusRing(interactionSource, enabled, AppTheme.radius.radius08, inside = true)),
            enabled = enabled,
            selectedContentColor = colors.accent,
            unselectedContentColor = if (enabled) colors.muted else colors.onDisabled,
            interactionSource = interactionSource,
        ) {
            Row(
                modifier = Modifier.fillMaxHeight().padding(horizontal = TabDefaults.Padding),
                horizontalArrangement = Arrangement.spacedBy(TabDefaults.IconGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon?.let { Icon(it, null, Modifier.size(TabDefaults.IconSize)) }
                Text(
                    text = label,
                    style = AppTheme.typography.bodyMediumSemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
