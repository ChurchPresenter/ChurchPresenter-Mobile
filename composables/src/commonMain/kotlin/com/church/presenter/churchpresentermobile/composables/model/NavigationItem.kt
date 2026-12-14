package com.church.presenter.churchpresentermobile.composables.model

import androidx.compose.ui.graphics.vector.ImageVector

/**
 * One destination in a [com.church.presenter.churchpresentermobile.composables.navigation.NavigationBar]
 * or [com.church.presenter.churchpresentermobile.composables.navigation.NavigationRail].
 *
 * Keyed by a String, like the desktop's NavigationList, so a screen names its own
 * destinations without a type parameter.
 *
 * @property key what [onSelect][com.church.presenter.churchpresentermobile.composables.navigation.NavigationBar]
 *   hands back when this item is picked.
 * @property label the visible name, also read by a screen reader.
 * @property icon the destination's icon.
 * @property badge a count shown over the icon; 0 or less shows none.
 * @property enabled whether it can be picked. Prefer hiding a destination to disabling it.
 */
data class NavigationItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val badge: Int = 0,
    val enabled: Boolean = true,
)
