package com.church.presenter.churchpresentermobile.composables.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * One tab in a [TabRow][com.church.presenter.churchpresentermobile.composables.navigation.TabRow].
 *
 * @property key what the row reports when this tab is picked.
 * @property label the tab's text.
 * @property icon an optional 20dp icon before the label.
 * @property enabled whether it can be picked.
 */
@Immutable
data class TabItem(
    val key: String,
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
)
