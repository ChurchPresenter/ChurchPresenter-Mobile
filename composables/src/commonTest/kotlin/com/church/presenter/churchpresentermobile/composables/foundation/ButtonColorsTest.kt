package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.assertColorNear
import com.church.presenter.churchpresentermobile.composables.button.iconButtonRest
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.appColorsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * The component boards list each hover and pressed color worked out; these check that the
 * ripple's state layer (the layer color at [StateAlpha] over the fill) reproduces them, so a change to the rule or a token shows up here.
 */
class ButtonColorsTest {

    private val light = appColorsFor(isDark = false)
    private val dark = appColorsFor(isDark = true)

    private fun button(hierarchy: ButtonHierarchy, intent: ButtonIntent, state: ControlState, isDark: Boolean = false) =
        appColorsFor(isDark).let {
            val rest = it.buttonRest(hierarchy, intent)
            if (state == ControlState.Disabled) {
                it.disabledLook(rest, seeThrough = hierarchy == ButtonHierarchy.Tertiary)
            } else {
                // What the ripple's state layer draws: the layer color at 8% or 12% over the fill.
                rest.copy(container = stateFill(rest.container, rest.layer, state))
            }
        }

    @Test
    fun primaryDefaultMatchesTheBoard() {
        val rest = button(ButtonHierarchy.Primary, ButtonIntent.Default, ControlState.Rest)
        assertEquals(light.accent, rest.container)
        assertEquals(light.onAccent, rest.content)
        assertColorNear(
            Color(0xFF238146),
            button(ButtonHierarchy.Primary, ButtonIntent.Default, ControlState.Hovered).container,
        )
        assertColorNear(
            Color(0xFF2D864E),
            button(ButtonHierarchy.Primary, ButtonIntent.Default, ControlState.Pressed).container,
        )
        assertColorNear(
            Color(0xFF77D399),
            button(ButtonHierarchy.Primary, ButtonIntent.Default, ControlState.Pressed, isDark = true).container,
        )
    }

    @Test
    fun primaryCriticalIsTheStrongRed() {
        val rest = button(ButtonHierarchy.Primary, ButtonIntent.Critical, ControlState.Rest, isDark = true)
        assertEquals(dark.dangerStrong, rest.container)
        assertColorNear(
            Color(0xFFA53636),
            button(ButtonHierarchy.Primary, ButtonIntent.Critical, ControlState.Pressed).container,
        )
    }

    @Test
    fun secondaryNeutralIsTextPrimaryOnACard() {
        val rest = button(ButtonHierarchy.Secondary, ButtonIntent.Neutral, ControlState.Rest)
        assertEquals(light.surface, rest.container)
        assertEquals(light.text, rest.content)
        assertEquals(light.border, rest.edge)
        assertColorNear(
            Color(0xFFEDEDED),
            button(ButtonHierarchy.Secondary, ButtonIntent.Neutral, ControlState.Hovered).container,
        )
        assertColorNear(
            Color(0xFF35353C),
            button(ButtonHierarchy.Secondary, ButtonIntent.Neutral, ControlState.Pressed, isDark = true).container,
        )
    }

    @Test
    fun secondaryCriticalLayersItsRed() {
        assertEquals(light.danger, button(ButtonHierarchy.Secondary, ButtonIntent.Critical, ControlState.Rest).content)
        assertColorNear(
            Color(0xFFFCECEC),
            button(ButtonHierarchy.Secondary, ButtonIntent.Critical, ControlState.Hovered).container,
        )
    }

    @Test
    fun tertiaryIsSeeThroughAndTintsOnPress() {
        val rest = button(ButtonHierarchy.Tertiary, ButtonIntent.Neutral, ControlState.Rest)
        assertEquals(Color.Transparent, rest.container)
        assertEquals(light.secondary, rest.content)
        val pressed = button(ButtonHierarchy.Tertiary, ButtonIntent.Default, ControlState.Pressed)
        assertColorNear(light.accent.copy(alpha = StateAlpha.PRESSED), pressed.container)
    }

    @Test
    fun warningAndSuccessIntentsHaveTheirOwnInk() {
        assertEquals(light.warning, button(ButtonHierarchy.Tertiary, ButtonIntent.Warning, ControlState.Rest).content)
        assertEquals(light.accent, button(ButtonHierarchy.Secondary, ButtonIntent.Success, ControlState.Rest).content)
        assertEquals(light.amber, button(ButtonHierarchy.Primary, ButtonIntent.Warning, ControlState.Rest).container)
        assertEquals(light.text, button(ButtonHierarchy.Primary, ButtonIntent.Neutral, ControlState.Rest).container)
    }

    @Test
    fun disabledIsSolidAndTheSameForEveryIntent() {
        ButtonIntent.entries.forEach { intent ->
            val filled = button(ButtonHierarchy.Primary, intent, ControlState.Disabled)
            assertEquals(light.disabledContainer, filled.container, "$intent")
            assertEquals(light.onDisabled, filled.content, "$intent")
            assertEquals(light.disabledOutline, filled.edge, "$intent")
        }
        val text = button(ButtonHierarchy.Tertiary, ButtonIntent.Critical, ControlState.Disabled)
        assertEquals(Color.Transparent, text.container)
        assertNull(text.edge)
    }

    @Test
    fun floatingIntentsMatchTheBoard() {
        assertEquals(light.amberStroke, light.floatingRest(ButtonIntent.Warning).content)
        assertEquals(light.dangerFill, light.floatingRest(ButtonIntent.Critical).container)
        assertEquals(dark.dangerFill, dark.floatingRest(ButtonIntent.Critical).container)
        assertEquals(light.accent, light.floatingRest(ButtonIntent.Success).container)
        assertEquals(light.accent, light.floatingRest(ButtonIntent.Default).container)
        val neutral = light.floatingRest(ButtonIntent.Neutral)
        assertEquals(light.accent, neutral.content)
        assertNotNull(neutral.edge)
        assertColorNear(Color(0xFFECF4EF), light.layered(neutral, ControlState.Hovered).container)
        assertColorNear(
            Color(0xFFCE9B47),
            light.layered(light.floatingRest(ButtonIntent.Warning), ControlState.Pressed).container,
        )
    }

    @Test
    fun iconButtonsLayerTextPrimaryUnderTheirIcon() {
        val tile = light.iconButtonRest(IconButtonStyle.Tile)
        assertColorNear(Color(0xFFEDEDED), light.layered(tile, ControlState.Hovered).container)
        val plain = light.iconButtonRest(IconButtonStyle.Plain)
        assertEquals(light.secondary, plain.content)
        assertEquals(light.text, plain.layer)
        assertEquals(light.accent, light.iconButtonRest(IconButtonStyle.Accent).content)
    }

    /** [rest] with the ripple's state layer for [state] over its fill. */
    private fun AppColors.layered(rest: ControlColors, state: ControlState) =
        rest.copy(container = stateFill(rest.container, rest.layer, state))
}
