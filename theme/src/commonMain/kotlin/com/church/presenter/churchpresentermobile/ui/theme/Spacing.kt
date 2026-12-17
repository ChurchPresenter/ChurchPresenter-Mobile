package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The spacing scale, from the design's Spacing and sizing board. Each name is its value in dp.
 *
 * Fine steps of 2 up to 12 for the gaps inside a control, then steps of 4 up to 64.
 *
 * Read it through [AppTheme.spacing].
 */
object AppSpacing {
    /** Between a title and the line under it; a hairline's breathing room. */
    val spacing02: Dp = 2.dp

    /** Icon to label gap (8 inside buttons), badge offset. */
    val spacing04: Dp = 4.dp

    /** Between a label and its control; a tight list's row padding. */
    val spacing06: Dp = 6.dp

    /** Gaps inside a control, between chips. */
    val spacing08: Dp = 8.dp

    /** Between the rows of a list or grid; an icon and the text beside it in a row. */
    val spacing10: Dp = 10.dp

    /** Between stacked controls. */
    val spacing12: Dp = 12.dp

    /** Screen margin on phones, card padding. */
    val spacing16: Dp = 16.dp

    /** Dialog padding at the sides. */
    val spacing20: Dp = 20.dp

    /** Screen margin on tablets, dialog padding. */
    val spacing24: Dp = 24.dp

    /** A tablet card's padding; above a sheet's closing actions. */
    val spacing28: Dp = 28.dp

    /** Between sections. */
    val spacing32: Dp = 32.dp

    /** Between a large hero icon and its title; between a tablet's groups. */
    val spacing36: Dp = 36.dp

    /** A tablet screen's margin; above a screen's closing actions. */
    val spacing40: Dp = 40.dp

    /** A wide pane's side margin. */
    val spacing44: Dp = 44.dp

    /** Around an empty state or a hero; between a tablet's large sections. */
    val spacing48: Dp = 48.dp

    /** A full-screen message's side margin on a tablet. */
    val spacing52: Dp = 52.dp

    /** Above a tablet screen's closing actions. */
    val spacing56: Dp = 56.dp

    /** A tablet hero's top padding. */
    val spacing60: Dp = 60.dp

    /** A tablet hero's padding; the space a full-screen message stands in. */
    val spacing64: Dp = 64.dp
}

/**
 * Component sizes, from the design's Spacing and sizing board. Each name is its value in dp;
 * the KDoc says what uses it.
 *
 * Touch targets are 48dp on both platforms (Android asks 48dp, iOS 44pt).
 * Read it through [AppTheme.sizes].
 */
object AppSizes {
    /** Icon in a dense place. */
    val size20: Dp = 20.dp

    /** Icon in an icon button or a floating button. */
    val size24: Dp = 24.dp

    /** Small button (dense rows only); a segment inside the segmented track. */
    val size40: Dp = 40.dp

    /** Minimum touch target; button, icon button, segmented track and nav rail row height. */
    val size48: Dp = 48.dp

    /** Single-line text field height. */
    val size52: Dp = 52.dp

    /** Floating action button; screen header. */
    val size56: Dp = 56.dp

    /** Screen header with a subtitle. */
    val size64: Dp = 64.dp

    /** Bottom tab bar, before the system gesture inset is added. */
    val size72: Dp = 72.dp

    /** Minimum height of a multiline text field. */
    val size112: Dp = 112.dp

    /** Tablet nav rail width. */
    val size240: Dp = 240.dp

    /** Width at which a phone layout becomes a tablet one (nav rail, 24dp margins). */
    val size600: Dp = 600.dp

    /** Widest the content column grows on a tablet. */
    val size840: Dp = 840.dp
}
