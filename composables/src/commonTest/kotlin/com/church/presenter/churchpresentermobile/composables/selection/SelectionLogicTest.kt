package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.assertColorNear
import com.church.presenter.churchpresentermobile.composables.defaults.SelectionDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.MobileSwitchDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.foundation.StateAlpha
import com.church.presenter.churchpresentermobile.ui.theme.appColorsFor
import kotlin.test.Test
import kotlin.test.assertEquals

class SelectionLogicTest {

    private val light = appColorsFor(isDark = false)
    private val dark = appColorsFor(isDark = true)

    @Test
    fun aSwitchIsAnOutlinedFieldWhenOffAndPrimaryWhenOn() {
        assertEquals(SwitchLook(light.inputBg, light.borderStrong, light.muted), light.switchColors(false, true))
        assertEquals(SwitchLook(dark.accent, null, dark.onAccent), dark.switchColors(true, true))
        assertEquals(
            SwitchLook(light.disabledContainer, light.disabledOutline, light.onDisabled),
            light.switchColors(false, false),
        )
        assertEquals(SwitchLook(light.onDisabled, null, light.disabledContainer), light.switchColors(true, false))
    }

    @Test
    fun theKnobGrowsWhenOnAndMoreWhilePressed() {
        assertEquals(MobileSwitchDefaults.KnobOff, knobSize(checked = false, pressed = false))
        assertEquals(MobileSwitchDefaults.KnobOn, knobSize(checked = true, pressed = false))
        assertEquals(MobileSwitchDefaults.KnobPressed, knobSize(checked = false, pressed = true))
        assertEquals(MobileSwitchDefaults.KnobPressed, knobSize(checked = true, pressed = true))
    }

    @Test
    fun aCheckboxFillsWhenOnAndAnErrorReddensItsBorder() {
        assertEquals(
            MarkColors(light.surface, light.borderStrong, Color.Transparent),
            light.checkboxColors(false, true, false),
        )
        assertEquals(MarkColors(light.accent, light.accent, light.onAccent), light.checkboxColors(true, true, false))
        assertEquals(light.danger, light.checkboxColors(false, true, true).border)
        assertEquals(light.danger, light.checkboxColors(true, true, true).border)
        assertEquals(
            MarkColors(dark.onDisabled, dark.onDisabled, dark.disabledContainer),
            dark.checkboxColors(true, false, true),
        )
        assertEquals(dark.disabledOutline, dark.checkboxColors(false, false, false).border)
    }

    @Test
    fun aRadioIsARingThatTurnsPrimaryWithADot() {
        assertEquals(
            MarkColors(Color.Transparent, light.borderStrong, Color.Transparent),
            light.radioColors(false, true),
        )
        assertEquals(MarkColors(Color.Transparent, light.accent, light.accent), light.radioColors(true, true))
        assertEquals(light.onDisabled, light.radioColors(true, false).border)
        assertEquals(light.disabledOutline, light.radioColors(false, false).border)
    }

    @Test
    fun theHaloShowsOnlyForHoverAndPress() {
        assertColorNear(light.text.copy(alpha = StateAlpha.HOVER), light.halo(ControlState.Hovered))
        assertColorNear(dark.text.copy(alpha = StateAlpha.PRESSED), dark.halo(ControlState.Pressed))
        assertEquals(Color.Transparent, light.halo(ControlState.Rest))
        assertEquals(Color.Transparent, light.halo(ControlState.Focused))
    }

    @Test
    fun aPickedChoiceCardIsThePrimaryContainerEdgedInPrimary() {
        val rest = light.choiceColors(selected = false, state = ControlState.Rest)
        assertEquals(light.surface, rest.fill)
        assertEquals(light.border, rest.edge)
        assertEquals(1.dp, rest.edgeWidth)
        assertEquals(light.inputBg, rest.tile)
        val picked = light.choiceColors(selected = true, state = ControlState.Rest)
        assertEquals(light.accentTint, picked.fill)
        assertEquals(light.accent, picked.edge)
        assertEquals(SelectionDefaults.CardSelectedEdge, picked.edgeWidth)
        assertEquals(light.surface, picked.tile)
        val disabled = dark.choiceColors(selected = true, state = ControlState.Disabled)
        assertEquals(dark.disabledContainer, disabled.fill)
        assertEquals(dark.onDisabled, disabled.title)
        val pressed = light.choiceColors(selected = false, state = ControlState.Pressed)
        assertColorNear(light.text.copy(alpha = StateAlpha.PRESSED).compositeOver(light.surface), pressed.fill)
    }

    @Test
    fun aToggleRowIsTallerWithADescription() {
        assertEquals(MobileSwitchDefaults.RowHeight, toggleRowHeight(null))
        assertEquals(MobileSwitchDefaults.RowHeightWithDescription, toggleRowHeight("Shown on the stage display"))
    }

    @Test
    fun aSliderSnapsToItsStopsAndStaysInRange() {
        assertEquals(0.37f, snap(0.37f, 0f..1f, steps = 0))
        assertEquals(1f, snap(4f, 0f..1f, steps = 0))
        assertEquals(0f, snap(-1f, 0f..1f, steps = 0))
        // Three stops between 0 and 100: 0, 25, 50, 75, 100.
        assertEquals(25f, snap(30f, 0f..100f, steps = 3))
        assertEquals(50f, snap(40f, 0f..100f, steps = 3))
        assertEquals(100f, snap(99f, 0f..100f, steps = 3))
    }

    @Test
    fun aValueSitsAlongTheTrackAsAFraction() {
        assertEquals(0.5f, fractionOf(15f, 10f..20f))
        assertEquals(0f, fractionOf(5f, 10f..20f))
        assertEquals(1f, fractionOf(25f, 10f..20f))
        assertEquals(0f, fractionOf(3f, 3f..3f))
    }

    @Test
    fun keysMoveAStopAPercentOrATenth() {
        assertEquals(25f, keyStep(0f..100f, steps = 3, page = false))
        assertEquals(1f, keyStep(0f..100f, steps = 0, page = false))
        assertEquals(10f, keyStep(0f..100f, steps = 3, page = true))
    }
}
