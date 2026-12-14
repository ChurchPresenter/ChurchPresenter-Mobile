package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What a clickable control is showing, from the design's States board. */
internal enum class ControlState { Rest, Hovered, Pressed, Focused, Loading, Disabled }

/** The board's priority: Disabled > Loading > Pressed > Focused > Hovered > Rest. */
internal fun controlState(
    enabled: Boolean,
    loading: Boolean,
    hovered: Boolean,
    pressed: Boolean,
    focused: Boolean,
): ControlState = when {
    !enabled -> ControlState.Disabled
    loading -> ControlState.Loading
    pressed -> ControlState.Pressed
    focused -> ControlState.Focused
    hovered -> ControlState.Hovered
    else -> ControlState.Rest
}

/** How strongly the content color is laid over a fill to show an interaction. */
internal object StateAlpha {
    /** Hovered: only with a pointer (tablet with mouse, trackpad or stylus hover). */
    const val HOVER = 0.08f

    /** Pressed: the main touch feedback, the ripple's strength. */
    const val PRESSED = 0.12f

    /** Dragged: Material's value; the boards draw no drag state. */
    const val DRAGGED = 0.16f
}

/**
 * The ripple every control in the module uses: Material3's, in [color], at the States
 * board's strengths. Keyboard focus draws no layer: it shows as the focus ring, which a
 * tap never brings.
 */
internal fun rippleFor(color: Color): RippleConfiguration = RippleConfiguration(
    color = color,
    rippleAlpha = RippleAlpha(
        draggedAlpha = StateAlpha.DRAGGED,
        focusedAlpha = 0f,
        hoveredAlpha = StateAlpha.HOVER,
        pressedAlpha = StateAlpha.PRESSED,
    ),
)

/**
 * The fill for [state]: the content color at 8% (hovered) or 12% (pressed) over [fill].
 * Every hover and pressed color on the boards is this mix, worked out.
 */
internal fun stateFill(fill: Color, content: Color, state: ControlState): Color = when (state) {
    ControlState.Hovered -> content.copy(alpha = StateAlpha.HOVER).compositeOver(fill)
    ControlState.Pressed -> content.copy(alpha = StateAlpha.PRESSED).compositeOver(fill)
    else -> fill
}

/** The background transition every control uses: 120ms ease-out. */
internal const val TRANSITION_MILLIS = 120
internal val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)

/**
 * Whether the control has focus the keyboard brought, which is when its focus ring shows.
 * A tap focuses a control and presses it in the same frame; focus that arrives that way is
 * not shown. Focus reached with Tab on a tablet keyboard shows, and keeps showing when
 * Space or Enter then presses the control. The same rule as the desktop app.
 */
@Composable
internal fun InteractionSource.collectIsKeyboardFocusedAsState(): State<Boolean> {
    val tracker = remember(this) { KeyboardFocusTracker() }
    LaunchedEffect(this) { interactions.collect { tracker.on(it, this) } }
    return tracker.visible
}

internal class KeyboardFocusTracker {
    private var focused by mutableStateOf(false)
    private var byPointer by mutableStateOf(false)
    private var focusThisFrame = false
    private var pressThisFrame = false

    val visible: State<Boolean> = derivedStateOf { focused && !byPointer }

    fun on(interaction: Interaction, scope: CoroutineScope) {
        when (interaction) {
            is FocusInteraction.Focus -> {
                focused = true
                if (pressThisFrame) byPointer = true
                focusThisFrame = true
                scope.launch { withFrameNanos {}; focusThisFrame = false }
            }
            is FocusInteraction.Unfocus -> {
                focused = false
                byPointer = false
            }
            is PressInteraction.Press -> {
                if (focusThisFrame) byPointer = true
                pressThisFrame = true
                scope.launch { withFrameNanos {}; pressThisFrame = false }
            }
        }
    }
}

/** The state [interactionSource] puts a control in, by the priority above. */
@Composable
internal fun rememberControlState(
    interactionSource: InteractionSource,
    enabled: Boolean,
): ControlState {
    val hovered = interactionSource.collectIsHoveredAsState().value
    val pressed = interactionSource.collectIsPressedAsState().value
    val focused = interactionSource.collectIsKeyboardFocusedAsState().value
    return controlState(enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
}

/** [stateFill] of [base] for [state], eased between states over [TRANSITION_MILLIS]. */
@Composable
internal fun animatedStateFill(base: Color, layer: Color, state: ControlState): Color =
    animateColorAsState(stateFill(base, layer, state), tween(TRANSITION_MILLIS, easing = EaseOut)).value
