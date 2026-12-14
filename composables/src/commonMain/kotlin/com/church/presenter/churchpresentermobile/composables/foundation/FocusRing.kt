package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import com.church.presenter.churchpresentermobile.composables.defaults.FocusRingDefaults

/**
 * The keyboard focus ring: 2dp, [FocusRingDefaults.Gap] outside the control's edge,
 * following its corner [radius]; null [radius] is a pill. [inside] draws it within the
 * edge instead, for a segment or a row that sits in a container.
 */
internal fun Modifier.focusRing(color: Color, radius: Dp?, inside: Boolean = false): Modifier = drawBehind {
    val width = FocusRingDefaults.Width.toPx()
    val outset = if (inside) -width / 2 else FocusRingDefaults.Gap.toPx() + width / 2
    val corner = (radius?.toPx() ?: (size.minDimension / 2)) + outset
    drawRoundRect(
        color = color,
        topLeft = Offset(-outset, -outset),
        size = Size(size.width + outset * 2, size.height + outset * 2),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(width),
    )
}

/** The [focusRing], only while [state] is [ControlState.Focused]. */
internal fun Modifier.focusRing(state: ControlState, color: Color, radius: Dp?, inside: Boolean = false): Modifier =
    if (state == ControlState.Focused) focusRing(color, radius, inside) else this
