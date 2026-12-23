package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A control's fill, content color, and edge (null for none). [layer] is its ripple's color:
 * the content color, except where the design layers text-primary under a quieter icon
 * (icon buttons).
 */
@Immutable
internal data class ControlColors(
    val container: Color,
    val content: Color,
    val edge: Color?,
    val layer: Color = content,
)

/** A standard button's colors at rest, from the Standard button board. */
internal fun AppColors.buttonRest(hierarchy: ButtonHierarchy, intent: ButtonIntent): ControlColors =
    when (hierarchy) {
        ButtonHierarchy.Primary -> when (intent) {
            ButtonIntent.Critical -> ControlColors(dangerStrong, onDanger, null)
            ButtonIntent.Warning -> ControlColors(amber, amberStroke, null)
            ButtonIntent.Neutral -> ControlColors(text, background, null)
            ButtonIntent.Default, ButtonIntent.Success -> ControlColors(accent, onAccent, null)
        }
        ButtonHierarchy.Secondary -> ControlColors(surface, secondaryInk(intent), border)
        ButtonHierarchy.Tertiary -> ControlColors(Color.Transparent, inkFor(intent), null)
    }

/**
 * A floating button's colors at rest. It floats over the page with nothing around it, so its fill is
 * at least 4.5:1 on the background in both themes.
 */
internal fun AppColors.floatingRest(intent: ButtonIntent): ControlColors = when (intent) {
    ButtonIntent.Default, ButtonIntent.Success -> ControlColors(accent, onAccent, null)
    ButtonIntent.Warning -> ControlColors(warning, background, null)
    ButtonIntent.Critical -> ControlColors(dangerFill, onDanger, null)
    ButtonIntent.Neutral -> ControlColors(text, background, null)
}

/** A secondary button's text: like a tertiary one's, but Neutral is text-primary on its card. */
private fun AppColors.secondaryInk(intent: ButtonIntent): Color =
    if (intent == ButtonIntent.Neutral) text else inkFor(intent)

/** A tertiary button's text. */
private fun AppColors.inkFor(intent: ButtonIntent): Color = when (intent) {
    ButtonIntent.Critical -> danger
    ButtonIntent.Neutral -> secondary
    ButtonIntent.Warning -> warning
    ButtonIntent.Default, ButtonIntent.Success -> accent
}

/**
 * [rest] when disabled: the solid disabled colors whatever its intent, never see-through.
 * [seeThrough] keeps a text-only control's fill transparent.
 */
internal fun AppColors.disabledLook(rest: ControlColors, seeThrough: Boolean): ControlColors =
    if (seeThrough) {
        ControlColors(Color.Transparent, onDisabled, null, rest.layer)
    } else {
        ControlColors(disabledContainer, onDisabled, disabledOutline, rest.layer)
    }

/** [rest] while [loading] (colors unchanged, presses stopped), else the solid disabled look. */
internal fun AppColors.inactiveLook(rest: ControlColors, seeThrough: Boolean, loading: Boolean): ControlColors =
    if (loading) rest else disabledLook(rest, seeThrough)

/**
 * The keyboard focus ring for a Material3 control driven by [source], or no modifier while
 * it is not focused from the keyboard, or is disabled. [radius] is the control's corner;
 * [height] and [width] are its drawn size inside a larger touch target (see [focusRing]).
 */
@Composable
internal fun rememberFocusRing(
    source: InteractionSource,
    enabled: Boolean,
    radius: Dp?,
    inside: Boolean = false,
    height: Dp? = null,
    width: Dp? = null,
): Modifier {
    val focused by source.collectIsKeyboardFocusedAsState()
    return if (enabled && focused) {
        Modifier.focusRing(AppTheme.colors.focusRing, radius, inside, height, width)
    } else {
        Modifier
    }
}

/**
 * Gives a Material3 control the module's ripple in [layer] (see [rippleFor]); with
 * [ripple] false, none, for a control that looks disabled but has no `enabled` of its own.
 */
@Composable
internal fun WithRipple(layer: Color, ripple: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalRippleConfiguration provides if (ripple) rippleFor(layer) else null,
        content = content,
    )
}
