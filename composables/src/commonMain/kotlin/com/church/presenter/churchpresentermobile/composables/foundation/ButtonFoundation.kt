package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/** A floating button's colors at rest, from the Icon and floating buttons board. */
internal fun AppColors.floatingRest(intent: ButtonIntent): ControlColors = when (intent) {
    ButtonIntent.Default, ButtonIntent.Success -> ControlColors(accent, onAccent, null)
    ButtonIntent.Warning -> ControlColors(amber, amberStroke, null)
    ButtonIntent.Critical -> ControlColors(dangerFill, onDanger, null)
    ButtonIntent.Neutral -> ControlColors(surface, accent, border)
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

/** What a clickable control needs to draw itself. */
@Immutable
internal data class ControlLook(
    val rest: ControlColors,
    val radius: Dp?,
    val seeThrough: Boolean = false,
    val shadow: Dp = 0.dp,
    val hoveredShadow: Dp = shadow,
    val pressedShadow: Dp = shadow,
)

/**
 * The frame a clickable control is drawn in when Material3 has no component for it: a
 * Material3 [Surface] with its ripple in [ControlColors.layer] (see [rippleFor]), the solid
 * disabled colors, the edge, the focus ring for keyboard focus, and the shadow for floating
 * ones. [content] is drawn in the content color. Loading keeps the rest colors and stops
 * presses. With [clickable] false it draws the look with no click action of its own, for a
 * control whose target is larger than its look (a chip's 48dp touch area). The size is the
 * caller's: the board's, not Material's 48dp minimum.
 */
@Composable
internal fun ControlFrame(
    onClick: () -> Unit,
    interactionSource: MutableInteractionSource,
    modifier: Modifier,
    look: ControlLook,
    enabled: Boolean,
    loading: Boolean = false,
    role: Role = Role.Button,
    clickable: Boolean = true,
    content: @Composable (Color) -> Unit,
) {
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsKeyboardFocusedAsState()
    val state = controlState(enabled, loading, hovered, pressed, focused)
    val colors = if (state == ControlState.Disabled) AppTheme.colors.disabledLook(look.rest, look.seeThrough) else look.rest
    val shape = look.radius?.let { RoundedCornerShape(it) } ?: AppTheme.shapes.full
    val elevation = when (state) {
        ControlState.Disabled -> 0.dp
        ControlState.Pressed -> look.pressedShadow
        ControlState.Hovered -> look.hoveredShadow
        else -> look.shadow
    }
    val edge = (colors.edge ?: AppTheme.elevation.hairline.takeIf { elevation > 0.dp })?.let { BorderStroke(1.dp, it) }
    val frame = modifier.focusRing(state, AppTheme.colors.focusRing, look.radius)
    val inside: @Composable () -> Unit = { Box(contentAlignment = Alignment.Center) { content(colors.content) } }
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides Dp.Unspecified,
        LocalRippleConfiguration provides rippleFor(colors.layer),
    ) {
        if (clickable) {
            Surface(
                onClick = onClick,
                modifier = frame.semantics { this.role = role },
                enabled = enabled && !loading,
                shape = shape,
                color = colors.container,
                contentColor = colors.content,
                shadowElevation = elevation,
                border = edge,
                interactionSource = interactionSource,
                content = inside,
            )
        } else {
            Surface(frame, shape, colors.container, colors.content, shadowElevation = elevation, border = edge, content = inside)
        }
    }
}

/** [rest] while [loading] (colors unchanged, presses stopped), else the solid disabled look. */
internal fun AppColors.inactiveLook(rest: ControlColors, seeThrough: Boolean, loading: Boolean): ControlColors =
    if (loading) rest else disabledLook(rest, seeThrough)

/**
 * The keyboard focus ring for a Material3 control driven by [source], or no modifier while
 * it is not focused from the keyboard, or is disabled. [radius] is the control's corner.
 */
@Composable
internal fun rememberFocusRing(source: InteractionSource, enabled: Boolean, radius: Dp?, inside: Boolean = false): Modifier {
    val focused by source.collectIsKeyboardFocusedAsState()
    return if (enabled && focused) Modifier.focusRing(AppTheme.colors.focusRing, radius, inside) else Modifier
}

/**
 * Gives a Material3 control the module's ripple in [layer] (see [rippleFor]); with
 * [ripple] false, none, for a control that looks disabled but has no `enabled` of its own.
 */
@Composable
internal fun WithRipple(layer: Color, ripple: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalRippleConfiguration provides if (ripple) rippleFor(layer) else null, content = content)
}
