package com.church.presenter.churchpresentermobile.composables.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileButtonDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.MobileSegmentedDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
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
    val track = RoundedCornerShape(MobileSegmentedDefaults.TrackRadius)
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .height(MobileSegmentedDefaults.TrackHeight)
            .background(if (enabled) colors.inputBg else colors.disabledContainer, track)
            .border(1.dp, if (enabled) colors.border else colors.disabledOutline, track)
            .padding(MobileSegmentedDefaults.TrackPadding),
        space = MobileSegmentedDefaults.Gap,
    ) {
        options.forEachIndexed { index, option ->
            Segment(option, selected = index == selectedIndex, enabled = enabled && option.enabled) { onSelect(index) }
        }
    }
}

/** One segment: Material3's [SegmentedButton], as the board's raised card when selected. */
@Composable
private fun SingleChoiceSegmentedButtonRowScope.Segment(
    option: SegmentedOption,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val source = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(MobileSegmentedDefaults.SegmentRadius)
    val edge = if (selected && enabled && !colors.isDark) colors.border else Color.Transparent
    WithRipple(colors.text) {
        SegmentedButton(
            selected = selected,
            onClick = onClick,
            shape = shape,
            modifier = option.modifier
                .weight(1f)
                .fillMaxHeight()
                .then(rememberFocusRing(source, enabled, MobileSegmentedDefaults.SegmentRadius, inside = true))
                .then(if (selected && enabled) Modifier.shadow(AppTheme.elevation.level1, shape) else Modifier),
            enabled = enabled,
            colors = segmentColors(),
            border = BorderStroke(1.dp, edge),
            contentPadding = PaddingValues(horizontal = MobileSegmentedDefaults.TrackPadding),
            interactionSource = source,
            icon = { option.icon?.let { Icon(it, null, Modifier.size(MobileButtonDefaults.IconSize)) } },
        ) {
            Text(
                text = option.label,
                style = AppTheme.typography.bodyMedium.copy(fontWeight = AppTheme.typography.labelMedium.fontWeight),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The board's segment colors: a raised card for the selected one, the track showing through the rest. */
@Composable
private fun segmentColors(): SegmentedButtonColors {
    val colors = AppTheme.colors
    return SegmentedButtonColors(
        activeContainerColor = colors.surfaceElevated,
        activeContentColor = colors.text,
        activeBorderColor = colors.border,
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor = colors.muted,
        inactiveBorderColor = Color.Transparent,
        disabledActiveContainerColor = Color.Transparent,
        disabledActiveContentColor = colors.onDisabled,
        disabledActiveBorderColor = Color.Transparent,
        disabledInactiveContainerColor = Color.Transparent,
        disabledInactiveContentColor = colors.onDisabled,
        disabledInactiveBorderColor = Color.Transparent,
    )
}
