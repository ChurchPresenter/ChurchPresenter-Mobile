package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.selection.Switch
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.camera_bible
import com.church.presenter.churchpresentermobile.strings.camera_full_screen
import com.church.presenter.churchpresentermobile.strings.camera_lower_third
import com.church.presenter.churchpresentermobile.strings.camera_songs
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/** What is drawn over the camera, and how: songs on or off, Bible on or off, and the lower third. */
@Composable
internal fun CameraSwitches(theme: SlideTheme, onThemeChange: ((SlideTheme) -> SlideTheme) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        CameraSwitch(stringResource(Res.string.camera_songs), theme.cameraSongs, StandaloneTags.CAMERA_SONGS) { on ->
            onThemeChange { it.copy(cameraSongs = on) }
        }
        CameraSwitch(stringResource(Res.string.camera_bible), theme.cameraBible, StandaloneTags.CAMERA_BIBLE) { on ->
            onThemeChange { it.copy(cameraBible = on) }
        }
        CameraSwitch(
            stringResource(Res.string.camera_lower_third),
            theme.cameraLowerThird,
            StandaloneTags.CAMERA_LOWER_THIRD,
        ) { on -> onThemeChange { it.copy(cameraLowerThird = on) } }
    }
}

@Composable
private fun CameraSwitch(label: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = LocalAppColors.current.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}

/**
 * Shows the output on this phone itself, camera and all, until tapped — for a phone that is
 * mirrored or cast to the screen rather than plugged into it.
 */
@Composable
internal fun CameraFullScreenButton(slide: Slide) {
    var showing by remember { mutableStateOf(false) }
    val open = rememberCameraAccess { showing = true }
    StandardButton(
        text = stringResource(Res.string.camera_full_screen),
        onClick = open,
        modifier = Modifier.testTag(StandaloneTags.CAMERA_FULL_SCREEN),
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Neutral,
    )
    if (showing) {
        Dialog(
            onDismissRequest = { showing = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(Modifier.fillMaxSize().clickable { showing = false }) {
                StandaloneOutputScreen(slide, liveCamera = true)
            }
        }
    }
}
