package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.scale

/**
 * Latin cross rendered from the design's exact vector path
 * (`M24 0h8v28h24v8H32v76H24V36H0V28h24V0z`, viewBox 56×112), filled with a
 * vertical gradient [brush].
 *
 * Shared so the side rail's brand mark is the same
 * vector as the splash's, drawn with a solid accent instead of the gradient.
 */
@Composable
fun CrossIcon(brush: Brush, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(24f, 0f)
            lineTo(32f, 0f)
            lineTo(32f, 28f)
            lineTo(56f, 28f)
            lineTo(56f, 36f)
            lineTo(32f, 36f)
            lineTo(32f, 112f)
            lineTo(24f, 112f)
            lineTo(24f, 36f)
            lineTo(0f, 36f)
            lineTo(0f, 28f)
            lineTo(24f, 28f)
            close()
        }
        val sx = size.width / 56f
        val sy = size.height / 112f
        scale(sx, sy, pivot = Offset.Zero) {
            drawPath(path = path, brush = brush, style = Fill)
        }
    }
}
