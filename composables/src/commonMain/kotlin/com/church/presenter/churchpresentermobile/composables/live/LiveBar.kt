package com.church.presenter.churchpresentermobile.composables.live

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.defaults.LiveDefaults
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.model.LiveBarLabels
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_hide_source
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_left
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * The slide on screen, with its controls, from the Live status board, on a Material3
 * [Surface]. Sits above the tab bar.
 *
 * Whether the screen is blank shows in the [LiveChip], not here: buttons have no on state on
 * mobile, so the blank button is a plain tile either way.
 *
 * @param title the item on screen: a song's or passage's name.
 * @param labels what a screen reader says for each button.
 * @param onPrevious called by the previous button.
 * @param onNext called by the next button.
 * @param onToggleBlank called by the blank button.
 * @param modifier applied to the card.
 * @param position where in the item the screen is, such as "3/8".
 * @param hasPrevious false on the first slide, which disables previous.
 * @param hasNext false on the last slide, which disables next.
 * @param thumbnail a 72×40dp picture of the slide.
 * @param floating true while it floats over content, which raises it to level 3; false
 *   when it is docked in a list, flat.
 */
@Composable
fun LiveBar(
    title: String,
    labels: LiveBarLabels,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleBlank: () -> Unit,
    modifier: Modifier = Modifier,
    position: String? = null,
    hasPrevious: Boolean = true,
    hasNext: Boolean = true,
    thumbnail: (@Composable () -> Unit)? = null,
    floating: Boolean = true,
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppTheme.shapes.radius16,
        color = colors.surface,
        contentColor = colors.text,
        shadowElevation = if (floating) AppTheme.elevation.level3 else 0.dp,
        border = BorderStroke(1.dp, colors.border),
    ) {
        LiveBarRow(thumbnail) {
            LiveBarTitle(title, position)
            LiveBarButtons(labels, onPrevious, onNext, onToggleBlank, hasPrevious, hasNext)
        }
    }
}

@Composable
private fun LiveBarRow(thumbnail: (@Composable () -> Unit)?, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.padding(LiveDefaults.BarPadding),
        horizontalArrangement = Arrangement.spacedBy(LiveDefaults.BarGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        thumbnail?.let {
            Box(
                Modifier
                    .size(LiveDefaults.ThumbnailWidth, LiveDefaults.ThumbnailHeight)
                    .clip(AppTheme.shapes.radius08)
                    .background(AppTheme.colors.inputBg),
            ) { it() }
        }
        content()
    }
}

@Composable
private fun RowScope.LiveBarTitle(title: String, position: String?) {
    Column(Modifier.weight(1f)) {
        Text(
            text = title,
            style = AppTheme.typography.bodyMediumSemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        position?.let { Text(it, color = AppTheme.colors.muted, style = AppTheme.typography.caption) }
    }
}

@Composable
private fun LiveBarButtons(
    labels: LiveBarLabels,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleBlank: () -> Unit,
    hasPrevious: Boolean,
    hasNext: Boolean,
) {
    IconButton(
        icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_left),
        contentDescription = labels.previous,
        onClick = onPrevious,
        enabled = hasPrevious,
    )
    IconButton(
        icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
        contentDescription = labels.next,
        onClick = onNext,
        enabled = hasNext,
    )
    IconButton(
        icon = vectorResource(IconsRes.drawable.ic_hide_source),
        contentDescription = labels.blank,
        onClick = onToggleBlank,
        style = IconButtonStyle.Tile,
    )
}
