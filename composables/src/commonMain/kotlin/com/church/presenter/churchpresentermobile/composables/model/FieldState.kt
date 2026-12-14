package com.church.presenter.churchpresentermobile.composables.model

/** What a text field is showing, from the Text field board. Validation outranks focus. */
enum class FieldState { Rest, Hovered, Focused, Error, Warning, ReadOnly, Disabled }

/**
 * Disabled > Read-only > Error > Warning > Focused > Hovered > Rest.
 *
 * @param problem [FieldState.Error], [FieldState.Warning], or null when the value is fine.
 */
internal fun fieldState(
    enabled: Boolean,
    readOnly: Boolean,
    problem: FieldState?,
    focused: Boolean,
    hovered: Boolean,
): FieldState = when {
    !enabled -> FieldState.Disabled
    readOnly -> FieldState.ReadOnly
    problem != null -> problem
    focused -> FieldState.Focused
    hovered -> FieldState.Hovered
    else -> FieldState.Rest
}
