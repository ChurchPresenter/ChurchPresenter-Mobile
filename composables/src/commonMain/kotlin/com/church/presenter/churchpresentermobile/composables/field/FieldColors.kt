package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.model.FieldState
import com.church.presenter.churchpresentermobile.ui.theme.AppColors

/** A field's colors in one state. */
@Immutable
internal data class FieldColors(
    val fill: Color,
    val border: Color,
    val borderWidth: Dp,
    val value: Color,
    val label: Color,
    val placeholder: Color,
    val message: Color,
    val icon: Color,
)

/** The Text field board's state table. */
internal fun AppColors.fieldColors(state: FieldState): FieldColors {
    val rest = FieldColors(inputBg, borderStrong, 1.dp, text, muted, muted, muted, muted)
    return when (state) {
        FieldState.Rest -> rest
        FieldState.Hovered -> rest.copy(border = secondary)
        FieldState.Focused -> rest.copy(fill = surface, border = accent, borderWidth = 2.dp, label = accent)
        FieldState.Error -> rest.copy(border = danger, borderWidth = 2.dp, label = danger, message = danger)
        FieldState.Warning -> rest.copy(border = warning, borderWidth = 2.dp, message = warning)
        FieldState.ReadOnly -> rest.copy(fill = Color.Transparent, border = border)
        FieldState.Disabled -> FieldColors(
            disabledContainer,
            disabledOutline,
            1.dp,
            onDisabled,
            onDisabled,
            onDisabled,
            onDisabled,
            onDisabled,
        )
    }
}

/** What sits at the end of a search field. */
internal enum class SearchTrailing { Spinner, Clear, Filter }
