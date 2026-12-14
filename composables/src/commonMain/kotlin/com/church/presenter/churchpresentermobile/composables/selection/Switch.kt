package com.church.presenter.churchpresentermobile.composables.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import com.church.presenter.churchpresentermobile.composables.defaults.SwitchDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.collectIsKeyboardFocusedAsState
import com.church.presenter.churchpresentermobile.composables.foundation.controlState
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/** The knob's diameter: 16dp off, 24dp on, 28dp while pressed. */
internal fun knobSize(checked: Boolean, pressed: Boolean) = when {
    pressed -> SwitchDefaults.KnobPressed
    checked -> SwitchDefaults.KnobOn
    else -> SwitchDefaults.KnobOff
}

/**
 * An instant on/off setting, from the Switch board: a 52×32dp track in a 48dp-tall touch
 * area. In a settings list, use [ToggleRow] so the whole row is the target.
 *
 * @param checked whether it is on.
 * @param onCheckedChange called with the new value.
 * @param modifier applied to the touch area.
 * @param interactionSource drives the halo, the pressed knob and the focus ring.
 * @param enabled whether it can be switched.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
) {
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsKeyboardFocusedAsState()
    val state = controlState(enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
    val colors = AppTheme.colors.switchColors(checked, enabled)
    val knob by animateDpAsState(
        knobSize(checked, state == ControlState.Pressed),
        tween(TRANSITION_MILLIS, easing = EaseOut),
    )
    val track by animateColorAsState(colors.track, tween(TRANSITION_MILLIS, easing = EaseOut))
    val travel by animateFloatAsState(if (checked) 1f else 0f, tween(TRANSITION_MILLIS, easing = EaseOut))
    val halo = AppTheme.colors.halo(state)
    val check = rememberVectorPainter(vectorResource(IconsRes.drawable.ic_check))
    Box(
        modifier = modifier
            .size(SwitchDefaults.TrackWidth, SwitchDefaults.TouchHeight)
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(checked, interactionSource, null, enabled, Role.Switch, onCheckedChange)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(SwitchDefaults.TrackWidth, SwitchDefaults.TrackHeight)
                .focusRing(state, AppTheme.colors.focusRing, null),
        ) {
            Canvas(Modifier.size(SwitchDefaults.TrackWidth, SwitchDefaults.TrackHeight)) {
                val radius = CornerRadius(size.height / 2)
                drawRoundRect(track, cornerRadius = radius)
                colors.edge?.let { edge ->
                    val w = SwitchDefaults.Edge.toPx()
                    drawRoundRect(
                        color = edge,
                        topLeft = Offset(w / 2, w / 2),
                        size = Size(size.width - w, size.height - w),
                        cornerRadius = CornerRadius(size.height / 2 - w / 2),
                        style = Stroke(w),
                    )
                }
                val inset = size.height / 2
                val x = inset + (size.width - inset * 2) * travel
                val center = Offset(x, size.height / 2)
                drawCircle(halo, knob.toPx() / 2 + SwitchDefaults.Halo.toPx(), center)
                drawCircle(colors.knob, knob.toPx() / 2, center)
            }
            if (checked) {
                Box(
                    Modifier.align(Alignment.CenterEnd).size(SwitchDefaults.TrackHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    val tint = if (enabled) AppTheme.colors.accent else colors.track
                    TintedIcon(check, tint, Modifier.size(SwitchDefaults.Check))
                }
            }
        }
    }
}
