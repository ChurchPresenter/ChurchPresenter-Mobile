package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppElevation
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/*
 * The parts every canvas panel is built from — the design's toggle rows, sliders,
 * segmented controls, chips and tiles, drawn from the app's tokens so they sit on
 * the canvas's floating panels.
 */

/** The look of everything that floats over the board: an overlay's shadow, fill and a hairline edge. */
internal fun Modifier.floatingPanel(colors: AppColors, elevation: AppElevation, shape: Shape): Modifier = this
    .shadow(elevation.level3, shape)
    .clip(shape)
    .background(colors.surfaceElevated)
    .border(1.dp, colors.border, shape)
    .keepsTouches()

/**
 * Claims every touch that lands on this piece, so none reaches the board underneath. A touch
 * on a panel's background — between its buttons, in its padding — used to fall through to
 * the drawing layer, which drew a dot or placed a shape behind the panel.
 *
 * Taken after the piece's own buttons and sliders have had the touch (the main pass reaches a
 * modifier's children first), so they work exactly as before.
 */
internal fun Modifier.keepsTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false).consume()
        do {
            val event = awaitPointerEvent()
            event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
    }
}

/** An overline such as "PEN TYPE" between a panel's groups. [first] sits closer to the panel's title. */
@Composable
internal fun PanelSectionLabel(text: String, first: Boolean = false) {
    val colors = AppTheme.colors
    BasicText(
        text = text.uppercase(),
        style = AppTheme.typography.overline.copy(color = colors.muted),
        modifier = Modifier.padding(
            top = if (first) AppTheme.spacing.spacing02 else AppTheme.spacing.spacing16,
            bottom = AppTheme.spacing.spacing10,
        ),
    )
}

/**
 * A square-ish choice tile — a pen type, an eraser mode, a shape — with an icon and
 * an optional caption under it. The chosen one wears the accent.
 */
@Composable
internal fun OptionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    iconModifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.radius12
    val tint = if (active) colors.accent else if (showLabel) colors.muted else colors.secondary
    Column(
        modifier = modifier
            .height(if (showLabel) 62.dp else 46.dp)
            .clip(shape)
            .background(if (active) colors.accentTint else colors.inputBg)
            .border(1.dp, if (active) colors.accent else colors.border, shape)
            .semantics { this.selected = active }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08, Alignment.CenterVertically),
    ) {
        Image(
            imageVector = icon,
            contentDescription = if (showLabel) null else label,
            colorFilter = ColorFilter.tint(if (active) colors.accent else colors.secondary),
            modifier = iconModifier.size(18.dp),
        )
        if (showLabel) BasicText(text = label, style = AppTheme.typography.labelSmall.copy(color = tint))
    }
}
