package com.church.presenter.churchpresentermobile.composables.field

import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.model.FieldState
import com.church.presenter.churchpresentermobile.composables.model.fieldState
import com.church.presenter.churchpresentermobile.ui.theme.appColorsFor
import kotlin.test.Test
import kotlin.test.assertEquals

class FieldStateTest {

    private val light = appColorsFor(isDark = false)

    @Test
    fun priorityRunsDisabledReadOnlyProblemFocusHover() {
        assertEquals(FieldState.Disabled, fieldState(false, true, FieldState.Error, true, true))
        assertEquals(FieldState.ReadOnly, fieldState(true, true, FieldState.Error, true, true))
        assertEquals(FieldState.Error, fieldState(true, false, FieldState.Error, true, true))
        assertEquals(FieldState.Warning, fieldState(true, false, FieldState.Warning, true, true))
        assertEquals(FieldState.Focused, fieldState(true, false, null, true, true))
        assertEquals(FieldState.Hovered, fieldState(true, false, null, false, true))
        assertEquals(FieldState.Rest, fieldState(true, false, null, false, false))
    }

    @Test
    fun restHasTheThreeToOneBorder() {
        val rest = light.fieldColors(FieldState.Rest)
        assertEquals(light.inputBg, rest.fill)
        assertEquals(light.borderStrong, rest.border)
        assertEquals(light.muted, rest.placeholder)
    }

    @Test
    fun focusedFillsWhiteWithAThickAccentBorderAndLabel() {
        val focused = light.fieldColors(FieldState.Focused)
        assertEquals(light.surface, focused.fill)
        assertEquals(light.accent, focused.border)
        assertEquals(light.accent, focused.label)
        assertEquals(light.fieldColors(FieldState.Error).borderWidth, focused.borderWidth)
    }

    @Test
    fun errorRedsTheLabelButWarningLeavesItMuted() {
        val error = light.fieldColors(FieldState.Error)
        assertEquals(light.danger, error.label)
        assertEquals(light.danger, error.message)
        val warning = light.fieldColors(FieldState.Warning)
        assertEquals(light.muted, warning.label)
        assertEquals(light.warning, warning.border)
    }

    @Test
    fun readOnlyIsSeeThroughAndDisabledIsSolid() {
        assertEquals(Color.Transparent, light.fieldColors(FieldState.ReadOnly).fill)
        val disabled = light.fieldColors(FieldState.Disabled)
        assertEquals(light.disabledContainer, disabled.fill)
        assertEquals(light.onDisabled, disabled.value)
        assertEquals(light.secondary, light.fieldColors(FieldState.Hovered).border)
    }
}
