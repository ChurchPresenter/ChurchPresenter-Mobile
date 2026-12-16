package com.church.presenter.churchpresentermobile.composables.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * One line of a menu, as the desktop app's MenuEntry: an [Item] to pick, a [Header] over a
 * group, or a [Divider] between groups.
 */
sealed interface MenuEntry {
    /**
     * A line that can be picked.
     *
     * @property key what the menu reports when this is picked.
     * @property label the line's text.
     * @property icon a 20dp icon before the label.
     * @property enabled whether the line can be picked.
     * @property danger draws it in the danger color: delete, disconnect. Put it last.
     * @property testTag names the line for a UI test, where its label may not resolve.
     */
    @Immutable
    data class Item(
        val key: String,
        val label: String,
        val icon: ImageVector? = null,
        val enabled: Boolean = true,
        val danger: Boolean = false,
        val testTag: String? = null,
    ) : MenuEntry

    /** A title over a group of items. */
    @Immutable
    data class Header(val title: String) : MenuEntry

    /** A line between groups of items. */
    data object Divider : MenuEntry
}

/** Whether this entry can be picked. */
internal fun MenuEntry.isPickable(): Boolean = this is MenuEntry.Item && enabled

/** The label of the item with [key], or null. */
internal fun List<MenuEntry>.labelOf(key: String?): String? =
    firstNotNullOfOrNull { (it as? MenuEntry.Item)?.takeIf { item -> item.key == key }?.label }
