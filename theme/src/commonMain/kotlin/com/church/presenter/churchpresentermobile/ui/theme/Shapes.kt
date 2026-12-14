package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The corner radius scale, from the design's Corner radius board. Each name is its value in dp.
 *
 * - A container that hugs its children with 4dp padding or less has
 *   outer = inner + padding: a segmented track is [radius08] + 4 = [radius12].
 * - Buttons and fields side by side share one radius.
 * - A tab bar or sheet that touches the screen edge is square on that side:
 *   a bottom sheet rounds its top corners only ([AppShapes.radius24Top]), the drawer its end
 *   corners only ([AppShapes.radius16End]).
 *
 * Read it through [AppTheme.radius], or as a ready shape through [AppTheme.shapes].
 */
object AppRadius {
    /** Progress bar ends, small parts inside a control. */
    val radius04: Dp = 4.dp

    /** Segments inside a track, color swatch, thumbnails. */
    val radius08: Dp = 8.dp

    /** Buttons, icon buttons, text fields, segmented track, list and nav rows. */
    val radius12: Dp = 12.dp

    /** Floating buttons, cards, messages, toasts, nav rail, overlays. */
    val radius16: Dp = 16.dp

    /** Dialogs and bottom sheets. */
    val radius24: Dp = 24.dp
}

/** [AppRadius] as shapes, plus [full] for chips, tab pills, badges and dots (height ÷ 2). */
@Immutable
object AppShapes {
    val radius04: Shape = RoundedCornerShape(AppRadius.radius04)
    val radius08: Shape = RoundedCornerShape(AppRadius.radius08)
    val radius12: Shape = RoundedCornerShape(AppRadius.radius12)
    val radius16: Shape = RoundedCornerShape(AppRadius.radius16)
    val radius24: Shape = RoundedCornerShape(AppRadius.radius24)
    val full: Shape = CircleShape

    /** A bottom sheet: 24dp on top, square where it meets the screen edge. */
    val radius24Top: Shape = RoundedCornerShape(topStart = AppRadius.radius24, topEnd = AppRadius.radius24)

    /** The phone's navigation drawer: 16dp on the side away from the screen edge it slides from. */
    val radius16End: Shape = RoundedCornerShape(topEnd = AppRadius.radius16, bottomEnd = AppRadius.radius16)
}
