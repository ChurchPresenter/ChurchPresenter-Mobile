package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A control's fill, content color, and edge (null for none). [layer] is the color laid over
 * the fill when hovered or pressed: the content color, except where the design layers
 * text-primary under a quieter icon (icon buttons).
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
 * [rest] in [state]: hover and press lay the content color over the fill, and a disabled
 * control turns to the solid disabled colors whatever its intent. [seeThrough] keeps a
 * text-only control's fill transparent when disabled.
 */
internal fun AppColors.inState(rest: ControlColors, state: ControlState, seeThrough: Boolean): ControlColors =
    when (state) {
        ControlState.Disabled -> if (seeThrough) {
            ControlColors(Color.Transparent, onDisabled, null)
        } else {
            ControlColors(disabledContainer, onDisabled, disabledOutline)
        }
        else -> rest.copy(container = stateFill(rest.container, rest.layer, state))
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
 * The frame every clickable control is drawn in: the state from [interactionSource], its
 * colors, the edge, the focus ring for keyboard focus, and the shadow for floating ones.
 * [content] is drawn in the state's content color. A button has no selected state. With
 * [clickable] false it draws the look with no click action of its own, for a control whose
 * target is larger than its look (a chip's 48dp touch area) or a part inside it.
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
    val colors = AppTheme.colors.inState(look.rest, state, look.seeThrough)
    val container by animateColorAsState(colors.container, tween(TRANSITION_MILLIS, easing = EaseOut))
    val shape = look.radius?.let { RoundedCornerShape(it) } ?: AppTheme.shapes.full
    val elevation = when (state) {
        ControlState.Disabled -> 0.dp
        ControlState.Pressed -> look.pressedShadow
        ControlState.Hovered -> look.hoveredShadow
        else -> look.shadow
    }
    val hairline = AppTheme.elevation.hairline.takeIf { elevation > 0.dp }
    val edge = colors.edge ?: hairline
    Box(
        modifier = modifier
            .then(
                if (state == ControlState.Focused) {
                    Modifier.focusRing(AppTheme.colors.focusRing, look.radius)
                } else {
                    Modifier
                },
            )
            .then(if (elevation > 0.dp) Modifier.shadow(elevation, shape) else Modifier)
            .background(container, shape)
            .then(edge?.let { Modifier.border(1.dp, it, shape) } ?: Modifier)
            .then(
                if (clickable) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled && !loading,
                        role = role,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(colors.content)
    }
}
