package com.church.presenter.churchpresentermobile.composables.chip

import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.foundation.ControlColors
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppColors

/** A content type's text color and tint; null for [ChipColor.Neutral]. */
internal fun AppColors.kind(color: ChipColor): Pair<Color, Color>? = when (color) {
    ChipColor.Neutral -> null
    ChipColor.Song -> kindSong to kindSongContainer
    ChipColor.Bible -> kindBible to kindBibleContainer
    ChipColor.Presentation -> kindPresentation to kindPresentationContainer
    ChipColor.Pictures -> kindPictures to kindPicturesContainer
    ChipColor.Media -> kindMedia to kindMediaContainer
    ChipColor.LowerThird -> kindLowerThird to kindLowerThirdContainer
    ChipColor.Announcement -> kindAnnouncement to kindAnnouncementContainer
}

/**
 * A chip at rest, from the Chips board. Off: a card with the control outline; on: the
 * primary container edged in primary; a kind chip: its tint edged in its color. Hover and
 * press lay text-primary over any of them.
 */
internal fun AppColors.chipRest(selected: Boolean, color: ChipColor): ControlColors {
    kind(color)?.let { (ink, tint) -> return ControlColors(tint, ink, ink, layer = text) }
    return if (selected) {
        ControlColors(accentTint, accent, accent, layer = text)
    } else {
        ControlColors(surface, secondary, controlOutline, layer = text)
    }
}

/** A tag's text and fill, from the Tags board: a [color] other than Neutral wins over [intent]. */
internal fun AppColors.tagColors(intent: TagIntent, color: ChipColor?): Pair<Color, Color> =
    color?.let { kind(it) } ?: when (intent) {
        TagIntent.Neutral -> secondary to inputBg
        TagIntent.Success -> accent to accentTint
        TagIntent.Warning -> warning to warningContainer
        TagIntent.Danger -> onDangerContainer to dangerContainer
    }
