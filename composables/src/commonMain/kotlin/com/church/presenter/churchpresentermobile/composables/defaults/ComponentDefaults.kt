package com.church.presenter.churchpresentermobile.composables.defaults

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.theme.AppRadius
import com.church.presenter.churchpresentermobile.ui.theme.AppSizes
import com.church.presenter.churchpresentermobile.ui.theme.AppSpacing

// Component metrics, from the "ChurchPresenter Mobile Components" design boards.
//
// Every one reads a :theme token where the theme's scale names the value; a literal
// here is a component measurement the scale deliberately does not carry (a 14dp
// field padding, a 6dp label gap). Internal: a caller picks a hierarchy or a style,
// never a height. Mirrors the desktop's defaults/ folder.

/** The keyboard focus ring every control shares. */
internal object FocusRingDefaults {
    val Width: Dp = 2.dp
    val Gap: Dp = 2.dp
}

/** The loading spinner. */
internal object SpinnerDefaults {
    val Stroke: Dp = 2.dp
    const val SWEEP = 270f
    const val FULL_TURN = 360f
    const val TURN_MILLIS = 800
}

/** Standard button board. */
internal object MobileButtonDefaults {
    val Height: Dp = AppSizes.size48
    val MinWidth: Dp = 88.dp
    val HorizontalPadding: Dp = AppSpacing.spacing20
    val TertiaryHorizontalPadding: Dp = 14.dp
    val Radius: Dp = AppRadius.radius12
    val IconSize: Dp = AppSizes.size20
    val IconGap: Dp = AppSpacing.spacing08
    val SpinnerSize: Dp = 18.dp
}

/** Icon and floating buttons board: the floating button. */
internal object MobileFabDefaults {
    val Size: Dp = AppSizes.size56
    val IconSize: Dp = AppSizes.size24
    val Radius: Dp = AppRadius.radius16
}

/** Icon and floating buttons board: the icon button. */
internal object MobileIconButtonDefaults {
    val Size: Dp = AppSizes.size48
    val IconSize: Dp = AppSizes.size24
    val Radius: Dp = AppRadius.radius12
}

/** The count badge floating buttons and tabs share. */
internal object BadgeDefaults {
    val Height: Dp = AppSizes.size20
    val SidePadding: Dp = 6.dp
    val Ring: Dp = 2.dp
    val Offset: Dp = 6.dp
    const val MAX_COUNT = 99
}

/** Segmented control board. */
internal object MobileSegmentedDefaults {
    val TrackHeight: Dp = AppSizes.size48
    val TrackPadding: Dp = AppSpacing.spacing04
    val Gap: Dp = AppSpacing.spacing04
    val TrackRadius: Dp = AppRadius.radius12
    val SegmentRadius: Dp = AppRadius.radius08
}

/** Text field board. */
internal object MobileFieldDefaults {
    val Height: Dp = AppSizes.size52
    val MultilineMinHeight: Dp = AppSizes.size112
    val Radius: Dp = AppRadius.radius12
    val StartPadding: Dp = 14.dp
    val EndPadding: Dp = 6.dp
    val LabelGap: Dp = 6.dp
    val IconSize: Dp = AppSizes.size20
    val IconGap: Dp = 10.dp
    val MessageIconSize: Dp = 14.dp
    val TrailingButtonSize: Dp = AppSizes.size40
    val TrailingButtonRadius: Dp = AppRadius.radius08
    val SwatchSize: Dp = AppSizes.size24
    val SwatchRadius: Dp = 6.dp
    const val MULTILINE_MAX_LINES = 6
}

/** Navigation board: the bottom tab bar. */
internal object NavigationBarDefaults {
    val Height: Dp = AppSizes.size72
    val PillWidth: Dp = AppSizes.size56
    val PillHeight: Dp = 32.dp
    val IconSize: Dp = AppSizes.size20
    val LabelGap: Dp = AppSpacing.spacing04
}

/** Navigation board: the tablet nav rail. */
internal object NavigationRailDefaults {
    val Width: Dp = AppSizes.size240
    val Padding: Dp = AppSpacing.spacing12
    val Radius: Dp = AppRadius.radius16
    val RowHeight: Dp = AppSizes.size48
    val RowRadius: Dp = AppRadius.radius12
    val RowPadding: Dp = AppSpacing.spacing12
    val IconSize: Dp = AppSizes.size20
    val IconGap: Dp = AppSpacing.spacing12
}

/** Navigation board: the screen header. */
internal object ScreenHeaderDefaults {
    val Height: Dp = AppSizes.size56
    val HeightWithSubtitle: Dp = AppSizes.size64
    val Padding: Dp = AppSpacing.spacing04
}

/** Messages board: outcome card (Banner), toast, problem text and section header. */
internal object MessageDefaults {
    val BannerRadius: Dp = AppRadius.radius16
    val BannerHorizontalPadding: Dp = AppSpacing.spacing16
    val BannerVerticalPadding: Dp = 14.dp
    val BannerIconSize: Dp = 18.dp
    val BannerIconGap: Dp = 10.dp
    val ToastRadius: Dp = AppRadius.radius16
    val ToastHorizontalPadding: Dp = AppSpacing.spacing16
    val ToastVerticalPadding: Dp = AppSpacing.spacing12
    val ToastDot: Dp = AppSpacing.spacing08
    val ToastDotGap: Dp = 10.dp
    const val TOAST_MAX_LINES = 2
    const val TOAST_MILLIS = 3_000L
    val InlineIconSize: Dp = 14.dp
    val InlineIconGap: Dp = AppSpacing.spacing04
    val SectionHorizontalPadding: Dp = AppSpacing.spacing08
    val SectionVerticalPadding: Dp = AppSpacing.spacing04
}

/** Empty states board. */
internal object EmptyStateDefaults {
    val SidePadding: Dp = AppSpacing.spacing24
    val MaxTextWidth: Dp = 300.dp
    val IconSize: Dp = 32.dp
    val IconGap: Dp = AppSpacing.spacing04
    val ActionGap: Dp = AppSpacing.spacing08
}

/** Dialogs board. */
internal object AlertDialogDefaults {
    val Radius: Dp = AppRadius.radius24
    val MaxWidth: Dp = 400.dp
    val ScreenMargin: Dp = AppSpacing.spacing24
    val Padding: Dp = AppSpacing.spacing24
    val BottomPadding: Dp = AppSpacing.spacing16
    val Gap: Dp = 10.dp
    val ActionGap: Dp = AppSpacing.spacing04
}

/** Dialogs board: the color picker. */
internal object ColorPickerDefaults {
    val PreviewSize: Dp = 44.dp
    val PreviewRadius: Dp = AppRadius.radius12
    val TrackHeight: Dp = 6.dp
    val ThumbSize: Dp = AppSizes.size24
    val SliderTouchHeight: Dp = AppSizes.size48
    val PresetSize: Dp = 32.dp
    val PresetRadius: Dp = AppRadius.radius08
    val PresetGap: Dp = AppSpacing.spacing08
}

/** Live status board. */
internal object LiveDefaults {
    val ChipHeight: Dp = 32.dp
    val ChipPadding: Dp = AppSpacing.spacing12
    val ChipGap: Dp = 6.dp
    val Dot: Dp = AppSpacing.spacing08
    val BarRadius: Dp = AppRadius.radius16
    val BarPadding: Dp = AppSpacing.spacing08
    val BarGap: Dp = AppSpacing.spacing08
    val ThumbnailWidth: Dp = AppSizes.size72
    val ThumbnailHeight: Dp = AppSizes.size40
    val ThumbnailRadius: Dp = AppRadius.radius08
}

/** Progress board. */
internal object ProgressDefaults {
    val TrackHeight: Dp = 6.dp
    val OverlayRadius: Dp = AppRadius.radius16
    val OverlayPadding: Dp = AppSpacing.spacing20
    val OverlayGap: Dp = 10.dp
    val OverlayMaxWidth: Dp = 400.dp
    const val INDETERMINATE_SEGMENT = 0.3f
    const val INDETERMINATE_MILLIS = 1_200
}
