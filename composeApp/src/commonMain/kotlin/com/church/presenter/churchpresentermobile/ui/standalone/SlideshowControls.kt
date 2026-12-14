package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.church.presenter.churchpresentermobile.ui.OutlineActionButton
import com.church.presenter.churchpresentermobile.ui.SegmentedControl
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
        SegmentedControl(
            options = SLIDESHOW_SECONDS.map { stringResource(Res.string.slideshow_seconds, it.toString()) },
            selectedIndex = SLIDESHOW_SECONDS.indexOf(seconds).coerceAtLeast(0),
            onSelect = { onSeconds(SLIDESHOW_SECONDS[it]) },
            optionTag = { StandaloneTags.slideshowSeconds(SLIDESHOW_SECONDS[it]) },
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
                SlideshowState.STOPPED -> if (canStart) OutlineActionButton(
                    stringResource(Res.string.slideshow_start),
                    vectorResource(IconsRes.drawable.ic_play_arrow_outlined),
                    onStart,
                    main,
                )
                SlideshowState.PLAYING ->
                    OutlineActionButton(
                        stringResource(Res.string.slideshow_pause),
                        vectorResource(IconsRes.drawable.ic_pause_outlined),
                        onPause,
                        main,
                    )
                SlideshowState.PAUSED -> OutlineActionButton(
                    stringResource(Res.string.slideshow_resume),
                    vectorResource(IconsRes.drawable.ic_play_arrow_outlined),
                    onResume,
                    main,
                )
            }
            if (state != SlideshowState.STOPPED) {
                OutlineActionButton(
                    stringResource(Res.string.slideshow_stop),
                    vectorResource(IconsRes.drawable.ic_stop_outlined),
                    onStop,
                    Modifier.weight(1f).testTag(StandaloneTags.SLIDESHOW_STOP),
                )
            }
        }
    }
}
