package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.mode_calendar_title
import com.church.presenter.churchpresentermobile.strings.mode_remote_title
import com.church.presenter.churchpresentermobile.strings.mode_standalone_title
import org.jetbrains.compose.resources.stringResource

/**
 * Which mode the app is in, beside the settings gear.
 *
 * The three modes share tabs and screens, and a press in the wrong one sends a
 * song to a different place: to the desktop in remote, to this phone's own
 * screens in standalone. So the mode is always on show, not only in Settings.
 */
@Composable
fun ModeBadge(mode: AppMode, modifier: Modifier = Modifier) {
    Tag(
        text = stringResource(
            when (mode) {
                AppMode.REMOTE -> Res.string.mode_remote_title
                AppMode.STANDALONE -> Res.string.mode_standalone_title
                AppMode.CALENDAR -> Res.string.mode_calendar_title
            },
        ),
        modifier = modifier.testTag(UiTags.HEADER_MODE),
    )
}
