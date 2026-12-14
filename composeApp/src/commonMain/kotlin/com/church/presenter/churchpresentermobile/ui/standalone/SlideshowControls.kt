package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import com.church.presenter.churchpresentermobile.composables.button.SegmentedButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SegmentedOption
import com.church.presenter.churchpresentermobile.composables.selection.Switch
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_pause_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow_outlined
import com.church.presenter.churchpresentermobile.icons.ic_stop_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.slideshow_pause
import com.church.presenter.churchpresentermobile.strings.slideshow_resume
import com.church.presenter.churchpresentermobile.strings.slideshow_seconds
import com.church.presenter.churchpresentermobile.strings.slideshow_shuffle
import com.church.presenter.churchpresentermobile.strings.slideshow_start
import com.church.presenter.churchpresentermobile.strings.slideshow_stop
import com.church.presenter.churchpresentermobile.present.SLIDESHOW_SECONDS
import com.church.presenter.churchpresentermobile.present.SlideshowState
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/** Starts and runs the photo loop: time per picture, order, and play, pause and stop. */
@Composable
internal fun SlideshowControls(
    state: SlideshowState,
    seconds: Int,
    shuffle: Boolean,
    canStart: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSeconds: (Int) -> Unit,
    onShuffle: (Boolean) -> Unit,
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SegmentedButton(
            options = SLIDESHOW_SECONDS.map {
                SegmentedOption(
                    stringResource(Res.string.slideshow_seconds, it.toString()),
                    modifier = Modifier.testTag(StandaloneTags.slideshowSeconds(it)),
                )
            },
            selectedIndex = SLIDESHOW_SECONDS.indexOf(seconds).coerceAtLeast(0),
            onSelect = { onSeconds(SLIDESHOW_SECONDS[it]) },
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(Res.string.slideshow_shuffle),
                color = colors.text,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = shuffle,
                onCheckedChange = onShuffle,
                modifier = Modifier.testTag(StandaloneTags.SLIDESHOW_SHUFFLE),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            val main = Modifier.weight(1f).testTag(StandaloneTags.SLIDESHOW_PLAY)
            when (state) {
                SlideshowState.STOPPED -> if (canStart) StandardButton(
                    text = stringResource(Res.string.slideshow_start),
                    onClick = onStart,
                    modifier = main,
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                    icon = vectorResource(IconsRes.drawable.ic_play_arrow_outlined),
                    fullWidth = true,
                )
                SlideshowState.PLAYING ->
                    StandardButton(
                        text = stringResource(Res.string.slideshow_pause),
                        onClick = onPause,
                        modifier = main,
                        hierarchy = ButtonHierarchy.Secondary,
                        intent = ButtonIntent.Neutral,
                        icon = vectorResource(IconsRes.drawable.ic_pause_outlined),
                        fullWidth = true,
                    )
                SlideshowState.PAUSED -> StandardButton(
                    text = stringResource(Res.string.slideshow_resume),
                    onClick = onResume,
                    modifier = main,
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                    icon = vectorResource(IconsRes.drawable.ic_play_arrow_outlined),
                    fullWidth = true,
                )
            }
            if (state != SlideshowState.STOPPED) {
                StandardButton(
                    text = stringResource(Res.string.slideshow_stop),
                    onClick = onStop,
                    modifier = Modifier.weight(1f).testTag(StandaloneTags.SLIDESHOW_STOP),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                    icon = vectorResource(IconsRes.drawable.ic_stop_outlined),
                    fullWidth = true,
                )
            }
        }
    }
}
