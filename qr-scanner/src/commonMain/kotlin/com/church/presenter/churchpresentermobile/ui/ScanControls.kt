package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.dialog.FullScreenDialog
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_qr_code_scanner
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_cancel
import com.church.presenter.churchpresentermobile.strings.cd_close
import com.church.presenter.churchpresentermobile.strings.qr_camera_denied_body
import com.church.presenter.churchpresentermobile.strings.qr_camera_denied_title
import com.church.presenter.churchpresentermobile.strings.qr_camera_open_settings
import com.church.presenter.churchpresentermobile.strings.qr_scan_button
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Everything about scanning that Android and iOS share: the button, the explanation when the camera
 * has been refused, and the full-screen frame around it. What a platform adds is [onLaunch], which
 * asks for permission and reports to [state], and [camera], the live picture.
 *
 * @param onOpenSettings Opens the system's settings for this app, where the camera can be allowed.
 * @param onScanned Handed the text of the first code read, once the camera has closed.
 * @param button Draws the caller's own button in place of the usual one.
 * @param camera The live picture, which hands over each code it reads.
 */
@Composable
internal fun ScanControls(
    state: ScanState,
    onLaunch: () -> Unit,
    onOpenSettings: () -> Unit,
    onScanned: (String) -> Unit,
    modifier: Modifier,
    button: (@Composable (onClick: () -> Unit) -> Unit)?,
    camera: @Composable (onFound: (String) -> Unit) -> Unit,
) {
    if (button != null) {
        button(onLaunch)
    } else {
        StandardButton(
            text = stringResource(Res.string.qr_scan_button),
            onClick = onLaunch,
            modifier = modifier,
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Neutral,
            icon = vectorResource(IconsRes.drawable.ic_qr_code_scanner),
        )
    }
    if (state.denied) CameraDeniedDialog(onOpenSettings, onDismiss = state.close)
    if (state.scanning) {
        ScannerOverlay(onClose = state.close) {
            camera { value ->
                state.close()
                onScanned(value)
            }
        }
    }
}

@Composable
private fun CameraDeniedDialog(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        title = stringResource(Res.string.qr_camera_denied_title),
        onDismissRequest = onDismiss,
        confirm = {
            StandardButton(
                text = stringResource(Res.string.qr_camera_open_settings),
                onClick = {
                    onDismiss()
                    onOpenSettings()
                },
                hierarchy = ButtonHierarchy.Tertiary,
            )
        },
        text = stringResource(Res.string.qr_camera_denied_body),
        dismiss = {
            StandardButton(
                text = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
                hierarchy = ButtonHierarchy.Tertiary,
                intent = ButtonIntent.Neutral,
            )
        },
    )
}

/**
 * The live camera, full screen, until a code is read or it is closed.
 *
 * A full-screen dialog, never inline: drawn in place, the overlay was confined to whatever row held
 * the button, and the camera showed as a black box there with no usable preview.
 */
@Composable
private fun ScannerOverlay(onClose: () -> Unit, camera: @Composable () -> Unit) {
    FullScreenDialog(onDismissRequest = onClose) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            camera()

            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_close),
                contentDescription = stringResource(Res.string.cd_close),
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(AppTheme.spacing.spacing16),
                style = IconButtonStyle.Tile,
            )
        }
    }
}
