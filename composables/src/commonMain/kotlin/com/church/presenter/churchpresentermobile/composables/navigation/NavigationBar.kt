package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileNavigationBarDefaults
import com.church.presenter.churchpresentermobile.composables.feedback.Badge
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import androidx.compose.material3.NavigationBar as MaterialNavigationBar

/**
 * The phone's bottom tab bar, from the Navigation board: at most five destinations of
 * equal width, each an icon in a pill over its label: Material3's [MaterialNavigationBar] and
 * [NavigationBarItem], restyled.
 *
 * A tablet (600dp and wider) shows the same destinations in a [NavigationRail].
 *
 * @param items the destinations, in order.
 * @param selectedKey the [NavigationItem.key] of the destination on screen.
 * @param onSelect called with a destination's key when it is tapped.
 * @param modifier applied to the bar; the caller adds the gesture inset below it.
 */
@Composable
fun NavigationBar(
    items: List<NavigationItem>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val edge = colors.border
    MaterialNavigationBar(
        modifier = modifier
            .height(MobileNavigationBarDefaults.Height)
            .drawBehind { drawLine(edge, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) },
        containerColor = colors.surface,
        contentColor = colors.muted,
        tonalElevation = 0.dp,
        windowInsets = WindowInsets(0),
    ) {
        val itemColors = boardNavigationBarItemColors()
        items.forEach { item ->
            val source = remember { MutableInteractionSource() }
            WithRipple(colors.text, ripple = item.enabled) {
                NavigationBarItem(
                    selected = item.key == selectedKey,
                    onClick = { onSelect(item.key) },
                    icon = { NavigationIcon(item, MobileNavigationBarDefaults.IconSize) },
                    modifier = rememberFocusRing(source, item.enabled, null, inside = true).badgeCount(item.badge),
                    enabled = item.enabled,
                    label = { NavigationLabel(item.label) },
                    colors = itemColors,
                    interactionSource = source,
                )
            }
        }
    }
}

/** A destination's icon with its count badge: the tab bar's and the compact rail's. */
@Composable
internal fun NavigationIcon(item: NavigationItem, size: Dp) {
    BadgedBox(badge = { Badge(item.badge) }) {
        Icon(item.icon, null, Modifier.size(size))
    }
}

/**
 * Puts a destination's [count] back in what a screen reader says: Material clears the icon
 * slot's semantics when there is a label, and the badge sits in that slot.
 */
internal fun Modifier.badgeCount(count: Int): Modifier =
    if (count > 0) semantics { text = AnnotatedString(count.toString()) } else this

/** A destination's one-line label under its pill. */
@Composable
internal fun NavigationLabel(label: String) {
    Text(label, style = AppTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
}
