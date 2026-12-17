package com.church.presenter.churchpresentermobile.composables.dialog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * A window over the whole screen, edge to edge: a camera, a settings sheet, a status panel.
 *
 * Unlike [AlertDialog] it draws no card, scrim or background of its own: [content] fills the
 * screen and paints it. Drawn in a window of its own rather than in place, so it covers the
 * whole screen whatever row or card opened it.
 *
 * @param onDismissRequest called on the back gesture, or a tap outside when there is an outside.
 * @param modifier applied to the box [content] is drawn in, which fills the screen.
 * @param dismissOnBackPress `false` when the content handles back itself, to step back a page.
 * @param dismissOnClickOutside whether a tap that lands outside the content closes it.
 * @param content the screen, in a [BoxScope] that fills the window.
 */
@Composable
fun FullScreenDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            dismissOnClickOutside = dismissOnClickOutside,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(modifier.fillMaxSize(), content = content)
    }
}
