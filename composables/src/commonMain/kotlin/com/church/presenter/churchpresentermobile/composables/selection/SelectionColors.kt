package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.foundation.StateAlpha
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.SelectionDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.stateFill
import com.church.presenter.churchpresentermobile.ui.theme.AppColors

/** A switch's track, its edge (null for none), and its knob. */
@Immutable
internal data class SwitchColors(val track: Color, val edge: Color?, val knob: Color)

/** The Switch board: off is an outlined field-color track, on is primary. */
internal fun AppColors.switchColors(checked: Boolean, enabled: Boolean): SwitchColors = when {
    !enabled && checked -> SwitchColors(onDisabled, null, disabledContainer)
    !enabled -> SwitchColors(disabledContainer, disabledOutline, onDisabled)
    checked -> SwitchColors(accent, null, onAccent)
    else -> SwitchColors(inputBg, borderStrong, muted)
}

/** A checkbox's or radio's box fill, border, and mark. */
@Immutable
internal data class MarkColors(val fill: Color, val border: Color, val mark: Color)

/** The Checkbox board: off is a card-colored box with the field border, on is filled primary. */
internal fun AppColors.checkboxColors(on: Boolean, enabled: Boolean, error: Boolean): MarkColors = when {
    !enabled && on -> MarkColors(onDisabled, onDisabled, disabledContainer)
    !enabled -> MarkColors(disabledContainer, disabledOutline, Color.Transparent)
    on -> MarkColors(accent, if (error) danger else accent, onAccent)
    else -> MarkColors(surface, if (error) danger else borderStrong, Color.Transparent)
}

/** The Radio board: a ring in the field border, primary with a dot when on. */
internal fun AppColors.radioColors(selected: Boolean, enabled: Boolean): MarkColors = when {
    !enabled -> MarkColors(Color.Transparent, if (selected) onDisabled else disabledOutline, onDisabled)
    selected -> MarkColors(Color.Transparent, accent, accent)
    else -> MarkColors(Color.Transparent, borderStrong, Color.Transparent)
}

/** The halo a pointer or a press puts behind a mark: text-primary at 8% or 12%. */
internal fun AppColors.halo(state: ControlState): Color = when (state) {
    ControlState.Hovered -> text.copy(alpha = StateAlpha.HOVER)
    ControlState.Pressed -> text.copy(alpha = StateAlpha.PRESSED)
    else -> Color.Transparent
}

/** A choice card's colors in one state. */
@Immutable
internal data class ChoiceColors(
    val fill: Color,
    val edge: Color,
    val edgeWidth: Dp,
    val title: Color,
    val description: Color,
    val tile: Color,
    val icon: Color,
)

/** The Choice card board: a card, or the primary container edged in primary when picked. */
internal fun AppColors.choiceColors(selected: Boolean, state: ControlState): ChoiceColors = when {
    state == ControlState.Disabled ->
        ChoiceColors(disabledContainer, disabledOutline, 1.dp, onDisabled, onDisabled, disabledContainer, onDisabled)
    selected ->
        ChoiceColors(
            fill = stateFill(accentTint, text, state),
            edge = accent,
            edgeWidth = SelectionDefaults.CardSelectedEdge,
            title = text,
            description = muted,
            tile = surface,
            icon = accent,
        )
    else -> ChoiceColors(stateFill(surface, text, state), border, 1.dp, text, muted, inputBg, accent)
}
