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
    const val FULL_TURN = 360f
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

    /** The side padding Material3's large badge already has; the board's 6dp includes it. */
    val MaterialPadding: Dp = 4.dp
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

    /** Above and below a one-line value: (52dp - its 24dp line) / 2. */
    val VerticalPadding: Dp = 14.dp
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
    val SearchSpinner: Dp = 18.dp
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
    val Hairline: Dp = 1.dp
    val CompactWidth: Dp = 80.dp
    val CompactPadding: Dp = AppSpacing.spacing12
    val CompactGap: Dp = AppSpacing.spacing08
    val CompactItemHeight: Dp = AppSizes.size56
    val DrawerWidth: Dp = 300.dp
    const val DRAWER_MILLIS = 250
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
}

/** Chips board, and the Tags and badges board. */
internal object MobileChipDefaults {
    val Height: Dp = 32.dp
    val TouchHeight: Dp = AppSizes.size48
    val Padding: Dp = AppSpacing.spacing12
    val IconSidePadding: Dp = AppSpacing.spacing08
    val LabelExtraPadding: Dp = AppSpacing.spacing04
    val None: Dp = 0.dp
    val IconSize: Dp = 16.dp
    val IconGap: Dp = 6.dp
    val RemoveSize: Dp = AppSizes.size24
    val RemoveIconSize: Dp = 14.dp
    val RemoveEndPadding: Dp = AppSpacing.spacing04
    val GroupGap: Dp = AppSpacing.spacing08
    val TagHeight: Dp = 22.dp
    val TagPadding: Dp = AppSpacing.spacing08
    val TagIconSize: Dp = AppSpacing.spacing12
    val TagIconGap: Dp = 5.dp
    val NumberPillPadding: Dp = 7.dp
}

/** Divider board. */
internal object DividerDefaults {
    val Inset: Dp = AppSpacing.spacing16
    val LeadingInset: Dp = 70.dp
    val VerticalHeight: Dp = AppSizes.size24
    val VerticalMargin: Dp = AppSpacing.spacing04
    val SectionGap: Dp = AppSpacing.spacing08
}

/** Circular progress board. */
internal object CircularProgressDefaults {
    val Small: Dp = 16.dp
    val SmallStroke: Dp = 2.dp
    val Inline: Dp = AppSizes.size24
    val InlineStroke: Dp = 3.dp
    val Regular: Dp = AppSizes.size40
    val Large: Dp = AppSizes.size48
    val LargeStroke: Dp = AppSpacing.spacing04
    val Ring: Dp = AppSizes.size56
    val RingStroke: Dp = 5.dp
    val MarkSize: Dp = AppSizes.size24
    const val TWELVE_O_CLOCK = -90f
}

/** Switch and toggle row board. */
internal object MobileSwitchDefaults {
    val TrackWidth: Dp = AppSizes.size52
    val TrackHeight: Dp = 32.dp
    val TouchHeight: Dp = AppSizes.size48
    val Edge: Dp = 2.dp
    val KnobOff: Dp = 16.dp
    val KnobOn: Dp = AppSizes.size24
    val KnobPressed: Dp = 28.dp
    val Halo: Dp = AppSpacing.spacing08
    val Check: Dp = 14.dp
    val RowHeight: Dp = AppSizes.size56
    val RowHeightWithDescription: Dp = AppSizes.size72
    val RowPadding: Dp = AppSpacing.spacing16
    val RowGap: Dp = AppSpacing.spacing12
}

/** Checkbox, radio and choice cards board. */
internal object SelectionDefaults {
    val Box: Dp = AppSizes.size20
    val BoxRadius: Dp = AppRadius.radius04
    val Border: Dp = 2.dp
    val Mark: Dp = 14.dp
    val Dot: Dp = 10.dp
    val Touch: Dp = AppSizes.size48
    val LabelGap: Dp = AppSpacing.spacing04

    /** After a mark's label, so a row's ripple doesn't stop at the last letter. */
    val LabelEnd: Dp = AppSpacing.spacing12
    val CardRadius: Dp = AppRadius.radius16
    val CardPadding: Dp = AppSpacing.spacing16
    val CardGap: Dp = 14.dp
    val CardSelectedEdge: Dp = 2.dp
    val IconTile: Dp = AppSizes.size40
    val IconTileRadius: Dp = AppRadius.radius12
    val IconSize: Dp = AppSizes.size20
}

/** Slider board. */
internal object MobileSliderDefaults {
    val TouchHeight: Dp = AppSizes.size48
    val Track: Dp = AppSpacing.spacing04
    val Thumb: Dp = AppSizes.size20
    val ThumbPressed: Dp = AppSizes.size24
    val ThumbRing: Dp = 2.dp
    val Halo: Dp = AppSpacing.spacing12
    val Tick: Dp = AppSpacing.spacing04
    val BubbleRise: Dp = 22.dp
    val BubblePaddingX: Dp = AppSpacing.spacing08
    val BubblePaddingY: Dp = AppSpacing.spacing04
    val RowGap: Dp = 2.dp
    const val TICK_ALPHA = 0.7f
}

/** Lists and cards board. */
internal object ListDefaults {
    val OneLine: Dp = AppSizes.size56
    val TwoLine: Dp = AppSizes.size72
    val ThreeLine: Dp = 88.dp
    val Padding: Dp = AppSpacing.spacing16
    val VerticalPadding: Dp = AppSpacing.spacing08
    val Gap: Dp = 14.dp
    val LiveBar: Dp = AppSpacing.spacing04
    val IconTile: Dp = AppSizes.size40
    val IconSize: Dp = AppSizes.size20
    val Hairline: Dp = 1.dp
    val KeyValueHeight: Dp = AppSizes.size48
    val KeyValueVertical: Dp = 14.dp
}

/** Lists and cards board: the card. */
internal object MobileCardDefaults {
    val Padding: Dp = AppSpacing.spacing16
    val Gap: Dp = 6.dp
    val Hairline: Dp = 1.dp
}

/** Tabs board. */
internal object TabDefaults {
    val Height: Dp = AppSizes.size48
    val Hairline: Dp = 1.dp
    val Padding: Dp = AppSpacing.spacing16
    val ScrollPadding: Dp = AppSpacing.spacing16
    val IconSize: Dp = AppSizes.size20
    val IconGap: Dp = AppSpacing.spacing08
    val Indicator: Dp = 3.dp
    val LayerRadius: Dp = AppRadius.radius12
}

/** Stepper board. */
internal object StepperDefaults {
    val Height: Dp = AppSizes.size48
    val Button: Dp = AppSizes.size48
    val ButtonRadius: Dp = AppRadius.radius12
    val Icon: Dp = AppSizes.size20
    val Edge: Dp = 1.dp
    val ValueMinWidth: Dp = AppSizes.size56
    const val FIRST_REPEAT_MILLIS = 400L
    const val REPEAT_MILLIS = 80L
    const val FAST_REPEAT_MILLIS = 40L
    const val FAST_AFTER_MILLIS = 2_000L
}

/** Dropdown menu board. */
internal object MobileMenuDefaults {
    val MinWidth: Dp = 200.dp
    val MaxWidth: Dp = 320.dp
    /** 5.5 rows of 48dp with their 2dp gaps, plus the 6dp padding: the half row says it scrolls. */
    val MaxHeight: Dp = 287.dp
    val Padding: Dp = 6.dp
    val ScreenMargin: Dp = AppSpacing.spacing08
    val Hairline: Dp = 1.dp
    val ItemHeight: Dp = AppSizes.size48
    val ItemGap: Dp = 2.dp
    val ItemPadding: Dp = AppSpacing.spacing12
    val IconSize: Dp = AppSizes.size20
    val IconGap: Dp = AppSpacing.spacing12
    val CheckSize: Dp = 18.dp
    val HeaderTop: Dp = 10.dp
    val HeaderBottom: Dp = AppSpacing.spacing04
    val DividerSide: Dp = 6.dp
    val DividerVertical: Dp = AppSpacing.spacing04
    val ChevronSize: Dp = AppSizes.size20
}

/** Date picker board. */
internal object DatePickerDefaults {
    /** 336dp of card, plus the dialog's screen margin either side. */
    val Width: Dp = 336.dp + AlertDialogDefaults.ScreenMargin * 2
    val Gap: Dp = AppSpacing.spacing08
    val Hairline: Dp = 1.dp
    val Day: Dp = AppSizes.size40
    val RowGap: Dp = AppSpacing.spacing04
    val Chevron: Dp = AppSizes.size20
    val ChevronGap: Dp = AppSpacing.spacing04
    val YearListHeight: Dp = 288.dp
    val YearPadding: Dp = AppSpacing.spacing04
    const val DAYS_IN_WEEK = 7
    const val YEARS_PER_ROW = 3
}

/** Bottom sheet board. */
internal object BottomSheetDefaults {
    val MaxWidth: Dp = 640.dp
    val Hairline: Dp = 1.dp
    val TopPadding: Dp = AppSpacing.spacing08
    val SidePadding: Dp = AppSpacing.spacing16
    val BottomPadding: Dp = AppSpacing.spacing24
    val Gap: Dp = 10.dp
    val TextInset: Dp = AppSpacing.spacing08
    /** The handle's 4dp from the top, itself, and the space under it; the whole sheet drags. */
    val HandleArea: Dp = AppSpacing.spacing20
    val HandleTop: Dp = AppSpacing.spacing04
    val HandleWidth: Dp = AppSpacing.spacing32
    val HandleHeight: Dp = AppSpacing.spacing04
    val ActionHeight: Dp = AppSizes.size56
    val ActionPadding: Dp = AppSpacing.spacing12
    val ActionGap: Dp = AppSpacing.spacing16
    val ActionIcon: Dp = 22.dp
    const val MAX_HEIGHT_FRACTION = 0.9f
    const val CLOSE_FRACTION = 0.3f
    const val OPEN_MILLIS = 250
    const val CLOSE_MILLIS = 200
    const val EASE_IN_X = 0.4f
}

/** Pull to refresh board. */
internal object PullToRefreshDefaults {
    val Indicator: Dp = AppSizes.size40
    val Hairline: Dp = 1.dp
    val Threshold: Dp = 80.dp
    /** Where the indicator's bottom sits while refreshing: 16dp under the top, plus itself. */
    val RefreshingOffset: Dp = AppSpacing.spacing16 + AppSizes.size40
    val ContentShift: Dp = AppSizes.size56
    const val RESISTANCE = 0.5f
    const val ARC_AT_THRESHOLD = 0.85f
    const val SETTLE_MILLIS = 200
}

/** Selection bar board. */
internal object SelectionBarDefaults {
    val Height: Dp = AppSizes.size56
    val Padding: Dp = AppSpacing.spacing04
    val Gap: Dp = AppSpacing.spacing04
}

/** Adaptive scaffold board. */
internal object AdaptiveScaffoldDefaults {
    val CompactMargin: Dp = AppSpacing.spacing16
    val WideMargin: Dp = AppSpacing.spacing24
    val ContentMaxWidth: Dp = AppSizes.size840
}
