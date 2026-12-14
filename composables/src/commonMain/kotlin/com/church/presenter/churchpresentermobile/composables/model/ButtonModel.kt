package com.church.presenter.churchpresentermobile.composables.model

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/** How much a button stands out: [Primary] is filled, [Secondary] a card with a hairline, [Tertiary] text only. */
enum class ButtonHierarchy { Primary, Secondary, Tertiary }

/**
 * What a button does, which picks its colors.
 *
 * [Default] is green, [Critical] red (deletes, clears, stops), [Neutral] ink (secondary and
 * tertiary buttons only). [Success] and [Warning] are for floating buttons: send to screen,
 * and add to schedule.
 */
enum class ButtonIntent { Default, Critical, Neutral, Success, Warning }

/** An [com.church.presenter.churchpresentermobile.composables.button.IconButton]'s look. */
enum class IconButtonStyle {
    /** Just the icon, in text-secondary: gear, menu. */
    Plain,

    /** A card with a hairline behind the icon: header settings, cast tile. */
    Tile,

    /** Just the icon, in primary: back, and the selection bar's actions. */
    Accent,

    /** Just the icon, in danger: delete on the selection bar, last. */
    Critical,
}

/**
 * An [com.church.presenter.churchpresentermobile.composables.button.IconButton]'s size: Material 3's
 * icon button sizes. Each keeps a 48dp touch area, however small it draws.
 */
enum class IconButtonSize {
    /** 32dp, 20dp icon: dense rows and toolbars (calendar rows, canvas bars). */
    ExtraSmall,

    /** 40dp, 24dp icon: Material's default, for headers, lists and dialogs. */
    Small,

    /** 56dp, 24dp icon: a button that leads its area, as a player's main control. */
    Medium,
}

/**
 * One segment of a [com.church.presenter.churchpresentermobile.composables.button.SegmentedButton].
 *
 * @property label the segment's text.
 * @property icon an optional icon before the label.
 * @property enabled whether the segment can be picked.
 * @property modifier applied to this segment, such as a test tag.
 */
class SegmentedOption(
    val label: String,
    val icon: ImageVector? = null,
    val enabled: Boolean = true,
    val modifier: Modifier = Modifier,
)
