package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.church.presenter.churchpresentermobile.composables.assertColorNear
import com.church.presenter.churchpresentermobile.composables.button.iconButtonRest
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.appColorsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The contrast a floating button needs with the page, and its icon with the button (WCAG 1.4.11). */
private const val READABLE = 4.5f
private const val VISIBLE_ICON = 3f

/**
 * The component boards list each hover and pressed color worked out; these check that the
 * ripple's state layer (the layer color at [StateAlpha] over the fill) reproduces them, so a change to
 * the rule or a token shows up here.
 */
class ButtonColorsTest {

    /** The looks the boards list a color for. */
    private enum class Look { Rest, Hovered, Pressed, Disabled }

    /** What the ripple's state layer draws for [state]: [layer] at [StateAlpha] over [fill]. */
    private fun layer(fill: Color, layer: Color, state: Look): Color = when (state) {
        Look.Hovered -> layer.copy(alpha = StateAlpha.HOVER).compositeOver(fill)
        Look.Pressed -> layer.copy(alpha = StateAlpha.PRESSED).compositeOver(fill)
        else -> fill
    }

    private val light = appColorsFor(isDark = false)
    private val dark = appColorsFor(isDark = true)

    private fun button(hierarchy: ButtonHierarchy, intent: ButtonIntent, state: Look, isDark: Boolean = false) =
        appColorsFor(isDark).let {
            val rest = it.buttonRest(hierarchy, intent)
            if (state == Look.Disabled) {
                it.disabledLook(rest, seeThrough = hierarchy == ButtonHierarchy.Tertiary)
            } else {
                // What the ripple's state layer draws: the layer color at 8% or 12% over the fill.
                rest.copy(container = layer(rest.container, rest.layer, state))
            }
        }

    @Test
    fun primaryDefaultMatchesTheBoard() {
        val rest = button(ButtonHierarchy.Primary, ButtonIntent.Default, Look.Rest)
        assertEquals(light.accent, rest.container)
        assertEquals(light.onAccent, rest.content)
        assertColorNear(
            Color(0xFF238146),
            button(ButtonHierarchy.Primary, ButtonIntent.Default, Look.Hovered).container,
        )
        assertColorNear(
            Color(0xFF2D864E),
            button(ButtonHierarchy.Primary, ButtonIntent.Default, Look.Pressed).container,
        )
        assertColorNear(
            Color(0xFF77D399),
            button(ButtonHierarchy.Primary, ButtonIntent.Default, Look.Pressed, isDark = true).container,
        )
    }

    @Test
    fun primaryCriticalIsTheStrongRed() {
        val rest = button(ButtonHierarchy.Primary, ButtonIntent.Critical, Look.Rest, isDark = true)
        assertEquals(dark.dangerStrong, rest.container)
        assertColorNear(
            Color(0xFFA53636),
            button(ButtonHierarchy.Primary, ButtonIntent.Critical, Look.Pressed).container,
        )
    }

    @Test
    fun secondaryNeutralIsTextPrimaryOnACard() {
        val rest = button(ButtonHierarchy.Secondary, ButtonIntent.Neutral, Look.Rest)
        assertEquals(light.surface, rest.container)
        assertEquals(light.text, rest.content)
        assertEquals(light.border, rest.edge)
        assertColorNear(
            Color(0xFFEDEDED),
            button(ButtonHierarchy.Secondary, ButtonIntent.Neutral, Look.Hovered).container,
        )
        assertColorNear(
            Color(0xFF35353C),
            button(ButtonHierarchy.Secondary, ButtonIntent.Neutral, Look.Pressed, isDark = true).container,
        )
    }

    @Test
    fun secondaryCriticalLayersItsRed() {
        assertEquals(light.danger, button(ButtonHierarchy.Secondary, ButtonIntent.Critical, Look.Rest).content)
        assertColorNear(
            Color(0xFFFCECEC),
            button(ButtonHierarchy.Secondary, ButtonIntent.Critical, Look.Hovered).container,
        )
    }

    @Test
    fun tertiaryIsSeeThroughAndTintsOnPress() {
        val rest = button(ButtonHierarchy.Tertiary, ButtonIntent.Neutral, Look.Rest)
        assertEquals(Color.Transparent, rest.container)
        assertEquals(light.secondary, rest.content)
        val pressed = button(ButtonHierarchy.Tertiary, ButtonIntent.Default, Look.Pressed)
        assertColorNear(light.accent.copy(alpha = StateAlpha.PRESSED), pressed.container)
    }

    @Test
    fun warningAndSuccessIntentsHaveTheirOwnInk() {
        assertEquals(light.warning, button(ButtonHierarchy.Tertiary, ButtonIntent.Warning, Look.Rest).content)
        assertEquals(light.accent, button(ButtonHierarchy.Secondary, ButtonIntent.Success, Look.Rest).content)
        assertEquals(light.amber, button(ButtonHierarchy.Primary, ButtonIntent.Warning, Look.Rest).container)
        assertEquals(light.text, button(ButtonHierarchy.Primary, ButtonIntent.Neutral, Look.Rest).container)
    }

    @Test
    fun disabledIsSolidAndTheSameForEveryIntent() {
        ButtonIntent.entries.forEach { intent ->
            val filled = button(ButtonHierarchy.Primary, intent, Look.Disabled)
            assertEquals(light.disabledContainer, filled.container, "$intent")
            assertEquals(light.onDisabled, filled.content, "$intent")
            assertEquals(light.disabledOutline, filled.edge, "$intent")
        }
        val text = button(ButtonHierarchy.Tertiary, ButtonIntent.Critical, Look.Disabled)
        assertEquals(Color.Transparent, text.container)
        assertNull(text.edge)
    }

    @Test
    fun floatingIntentsMatchTheBoard() {
        assertEquals(light.warning, light.floatingRest(ButtonIntent.Warning).container)
        assertEquals(light.background, light.floatingRest(ButtonIntent.Warning).content)
        assertEquals(light.dangerFill, light.floatingRest(ButtonIntent.Critical).container)
        assertEquals(dark.dangerFill, dark.floatingRest(ButtonIntent.Critical).container)
        assertEquals(light.accent, light.floatingRest(ButtonIntent.Success).container)
        assertEquals(light.accent, light.floatingRest(ButtonIntent.Default).container)
        val neutral = light.floatingRest(ButtonIntent.Neutral)
        assertEquals(light.text, neutral.container)
        assertEquals(light.background, neutral.content)
        assertNull(neutral.edge)
    }

    @Test
    fun aFloatingButtonStandsOutFromThePageInBothThemes() {
        listOf(light, dark).forEach { colors ->
            ButtonIntent.entries.forEach { intent ->
                val rest = colors.floatingRest(intent)
                assertTrue(contrast(rest.container, colors.background) >= READABLE, "$intent on the page")
                assertTrue(contrast(rest.content, rest.container) >= VISIBLE_ICON, "$intent icon on its button")
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (darker, lighter) = listOf(a.luminance(), b.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun iconButtonsLayerTextPrimaryUnderTheirIcon() {
        val tile = light.iconButtonRest(IconButtonStyle.Tile)
        assertColorNear(Color(0xFFEDEDED), light.layered(tile, Look.Hovered).container)
        val plain = light.iconButtonRest(IconButtonStyle.Plain)
        assertEquals(light.secondary, plain.content)
        assertEquals(light.text, plain.layer)
        assertEquals(light.accent, light.iconButtonRest(IconButtonStyle.Accent).content)
    }

    /** [rest] with the ripple's state layer for [state] over its fill. */
    private fun AppColors.layered(rest: ControlColors, state: Look) =
        rest.copy(container = layer(rest.container, rest.layer, state))
}
