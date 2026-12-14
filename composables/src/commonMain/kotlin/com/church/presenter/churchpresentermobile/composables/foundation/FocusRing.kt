package com.church.presenter.churchpresentermobile.composables.foundation

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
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
 *
 * [height] and [width] are the control as drawn, when Material centers it in a larger
 * touch target (a 32dp chip in a 48dp box): the ring follows the control, not the box.
 * It is drawn over the content, so a row's selected fill cannot hide it.
 */
internal fun Modifier.focusRing(
    color: Color,
    radius: Dp?,
    inside: Boolean = false,
    height: Dp? = null,
    width: Dp? = null,
): Modifier = drawWithContent {
    drawContent()
    val stroke = FocusRingDefaults.Width.toPx()
    val outset = if (inside) -stroke / 2 else FocusRingDefaults.Gap.toPx() + stroke / 2
    val w = width?.toPx()?.coerceAtMost(size.width) ?: size.width
    val h = height?.toPx()?.coerceAtMost(size.height) ?: size.height
    val corner = (radius?.toPx() ?: (minOf(w, h) / 2)) + outset
    drawRoundRect(
        color = color,
        topLeft = Offset((size.width - w) / 2 - outset, (size.height - h) / 2 - outset),
        size = Size(w + outset * 2, h + outset * 2),
        cornerRadius = CornerRadius(corner, corner),
        style = Stroke(stroke),
    )
}

