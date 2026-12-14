package com.church.presenter.churchpresentermobile.composables.chip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import com.church.presenter.churchpresentermobile.composables.defaults.MobileChipDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.Spinner
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.model.ChipColor
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/** The Tags board's 0.04em letter spacing on capitals. */
private const val TAG_TRACKING = 0.04

/**
 * A label that is not tappable, from the Tags and badges board: a status, mode, format or
 * content kind. Meaning is the color plus the word, and an icon for status.
 *
 * @param text the word; drawn in capitals unless [allCaps] is false.
 * @param modifier applied to the tag.
 * @param intent the status it shows.
 * @param color a content-type tint, which wins over [intent].
 * @param icon a 12dp icon before the text.
 * @param loading a 12dp spinner in place of the icon: "Reconnecting".
 * @param allCaps false keeps a format (PDF, MP4) as written, in 12sp SemiBold.
 */
@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    intent: TagIntent = TagIntent.Neutral,
    color: ChipColor? = null,
    icon: ImageVector? = null,
    loading: Boolean = false,
    allCaps: Boolean = true,
) {
    val (ink, fill) = AppTheme.colors.tagColors(intent, color)
    val style = if (allCaps) {
        AppTheme.typography.overline.copy(color = ink, letterSpacing = TAG_TRACKING.em)
    } else {
        AppTheme.typography.labelSmall.copy(color = ink)
    }
    Row(
        modifier = modifier
            .height(MobileChipDefaults.TagHeight)
            .background(fill, AppTheme.shapes.full)
            .padding(horizontal = MobileChipDefaults.TagPadding),
        horizontalArrangement = Arrangement.spacedBy(MobileChipDefaults.TagIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            loading -> Spinner(ink, MobileChipDefaults.TagIconSize, description = null)
            icon != null -> TintedIcon(rememberVectorPainter(icon), ink, Modifier.size(MobileChipDefaults.TagIconSize))
        }
        BasicText(if (allCaps) text.uppercase() else text, style = style, maxLines = 1)
    }
}

/**
 * A count beside a label or in a row, from the Tags and badges board.
 *
 * @param count the number.
 * @param modifier applied to the pill.
 * @param accent fills it in the primary color, for the count that matters.
 */
@Composable
fun NumberPill(count: Int, modifier: Modifier = Modifier, accent: Boolean = false) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .height(MobileChipDefaults.TagHeight)
            .defaultMinSize(minWidth = MobileChipDefaults.TagHeight)
            .background(if (accent) colors.accent else colors.inputBg, AppTheme.shapes.full)
            .padding(horizontal = MobileChipDefaults.NumberPillPadding),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = count.toString(),
            style = AppTheme.typography.labelSmall.copy(
                color = if (accent) colors.onAccent else colors.secondary,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}
