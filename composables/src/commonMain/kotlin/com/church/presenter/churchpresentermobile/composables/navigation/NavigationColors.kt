package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.foundation.stateFill
import com.church.presenter.churchpresentermobile.ui.theme.AppColors

/** A destination's fill and content color, shared by the tab bar's pill and the rail's row. */
internal data class NavigationColors(val fill: Color, val content: Color)

internal fun AppColors.navigationColors(selected: Boolean, state: ControlState, restContent: Color): NavigationColors {
    val content = when {
        state == ControlState.Disabled -> onDisabled
        selected -> accent
        else -> restContent
    }
    val base = if (selected) accentTint else Color.Transparent
    return NavigationColors(stateFill(base, text, state).takeIf { state != ControlState.Disabled } ?: base, content)
}
