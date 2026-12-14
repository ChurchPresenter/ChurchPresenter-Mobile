package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileButtonDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.MobileSegmentedDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.ControlState
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.composables.foundation.TRANSITION_MILLIS
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.foundation.collectIsKeyboardFocusedAsState
import com.church.presenter.churchpresentermobile.composables.foundation.controlState
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.foundation.stateFill
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A row of equal segments of which one is picked, from the Segmented control board.
 *
 * A 48dp track with 4dp padding; the selected segment is raised.
 *
 * @param options the segments, in order.
 * @param selectedIndex the picked segment's index.
 * @param onSelect called with a segment's index when it is picked.
 * @param modifier applied to the track; it fills the width on phones.
 * @param enabled whether any segment can be picked.
 */
@Composable
fun SegmentedButton(
    options: List<SegmentedOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(MobileSegmentedDefaults.TrackRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(MobileSegmentedDefaults.TrackHeight)
            .background(if (enabled) colors.inputBg else colors.disabledContainer, shape)
            .border(1.dp, if (enabled) colors.border else colors.disabledOutline, shape)
            .padding(MobileSegmentedDefaults.TrackPadding)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MobileSegmentedDefaults.Gap),
    ) {
        options.forEachIndexed { index, option ->
            Segment(
                option = option,
                selected = index == selectedIndex,
                enabled = enabled && option.enabled,
                onClick = { onSelect(index) },
            )
        }
    }
}

@Composable
private fun RowScope.Segment(option: SegmentedOption, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsKeyboardFocusedAsState()
    val state = controlState(enabled, loading = false, hovered = hovered, pressed = pressed, focused = focused)
    val shape = RoundedCornerShape(MobileSegmentedDefaults.SegmentRadius)
    val content = when {
        state == ControlState.Disabled -> colors.onDisabled
        selected -> colors.text
        else -> colors.muted
    }
    val rest = if (selected) colors.surfaceElevated else Color.Transparent
    val fill by animateColorAsState(
        if (selected) rest else stateFill(colors.inputBg, colors.text, state).takeIf { state.layered } ?: rest,
        tween(TRANSITION_MILLIS, easing = EaseOut),
    )
    Box(
        modifier = option.modifier
            .weight(1f)
            .fillMaxHeight()
            .then(if (selected) Modifier.shadow(AppTheme.elevation.level1, shape) else Modifier)
            .background(fill, shape)
            .then(if (selected && !colors.isDark) Modifier.border(1.dp, colors.border, shape) else Modifier)
            .then(
                if (state == ControlState.Focused) {
                    Modifier.focusRing(colors.focusRing, MobileSegmentedDefaults.SegmentRadius, inside = true)
                } else {
                    Modifier
                },
            )
            .selectable(selected, source, null, enabled, Role.RadioButton, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(MobileButtonDefaults.IconGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            option.icon?.let {
                TintedIcon(rememberVectorPainter(it), content, Modifier.size(MobileButtonDefaults.IconSize))
            }
            BasicText(
                text = option.label,
                style = AppTheme.typography.bodyMedium.copy(
                    color = content,
                    fontWeight = AppTheme.typography.labelMedium.fontWeight,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val ControlState.layered: Boolean get() = this == ControlState.Hovered || this == ControlState.Pressed
