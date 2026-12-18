package com.church.presenter.churchpresentermobile.composables.dialog

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.church.presenter.churchpresentermobile.composables.defaults.MobileAlertDialogDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import androidx.compose.material3.AlertDialog as MaterialAlertDialog

/**
 * A question that blocks the screen until it is answered, from the Dialogs board.
 *
 * Material3's [MaterialAlertDialog], restyled. Tapping outside is [onDismissRequest]:
 * make that the safe answer. A body too long for the screen scrolls.
 *
 * @param title the question, in sentence case.
 * @param onDismissRequest called on a tap outside or the back gesture.
 * @param confirm the answer that acts, last: a tertiary StandardButton, Critical when it
 *   destroys something.
 * @param modifier applied to the dialog's card.
 * @param text the body, explaining what the answer does.
 * @param dismiss the safe answer, before [confirm]: "Keep editing".
 */
@Composable
fun AlertDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirm: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    dismiss: (@Composable () -> Unit)? = null,
) {
    DialogFrame(
        title = title,
        onDismissRequest = onDismissRequest,
        confirm = confirm,
        modifier = modifier,
        dismiss = dismiss,
        icon = null,
        body = text?.let {
            {
                Text(it, Modifier.verticalScroll(rememberScrollState()), style = AppTheme.typography.bodyMedium)
            }
        },
    )
}

/**
 * The same dialog with a body of the caller's own: a field to fill in, or text laid out
 * in more than one paragraph.
 *
 * The body gets whatever height the screen leaves between the title and the buttons, so
 * a long one should scroll itself.
 *
 * @param icon drawn above the [title], in the accent unless the caller tints it.
 * @param content the body, in the muted body style unless it sets its own.
 */
@Composable
fun AlertDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirm: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismiss: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    DialogFrame(title, onDismissRequest, confirm, modifier, dismiss, icon) {
        ProvideTextStyle(AppTheme.typography.bodyMedium, content)
    }
}

@Composable
private fun DialogFrame(
    title: String,
    onDismissRequest: () -> Unit,
    confirm: @Composable () -> Unit,
    modifier: Modifier,
    dismiss: (@Composable () -> Unit)?,
    icon: (@Composable () -> Unit)?,
    body: (@Composable () -> Unit)?,
) {
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.radius24
    MaterialAlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirm,
        modifier = modifier.dialogCard(shape, MobileAlertDialogDefaults.MaxWidth),
        dismissButton = dismiss,
        icon = icon,
        title = { Text(title, Modifier.semantics { heading() }, style = AppTheme.typography.titleMedium) },
        text = body,
        shape = shape,
        containerColor = colors.surface,
        iconContentColor = colors.accent,
        titleContentColor = colors.text,
        textContentColor = colors.muted,
        tonalElevation = 0.dp,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    )
}

/** The Dialogs board's card on its scrim: Material3's [BasicAlertDialog] holding a [DialogSurface]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DialogCard(
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    maxWidth: Dp = MobileAlertDialogDefaults.MaxWidth,
    content: @Composable () -> Unit,
) {
    BasicAlertDialog(onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        DialogSurface(modifier, maxWidth, content)
    }
}

/** The card itself, a Material3 [Surface], 24dp radius and 312dp to [maxWidth] wide. */
@Composable
internal fun DialogSurface(
    modifier: Modifier,
    maxWidth: Dp = MobileAlertDialogDefaults.MaxWidth,
    content: @Composable () -> Unit,
) {
    val shape = AppTheme.shapes.radius24
    Surface(
        modifier = modifier.dialogCard(shape, maxWidth),
        shape = shape,
        color = AppTheme.colors.surface,
        contentColor = AppTheme.colors.text,
    ) {
        Column(
            modifier = Modifier.padding(
                start = MobileAlertDialogDefaults.Padding,
                top = MobileAlertDialogDefaults.Padding,
                end = MobileAlertDialogDefaults.Padding,
                bottom = MobileAlertDialogDefaults.BottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(MobileAlertDialogDefaults.Gap),
        ) {
            content()
        }
    }
}

/** A dialog card's margin from the screen edges, width, Level 4 shadow and hairline edge. */
@Composable
private fun Modifier.dialogCard(shape: Shape, maxWidth: Dp): Modifier =
    padding(horizontal = MobileAlertDialogDefaults.ScreenMargin)
        .widthIn(max = maxWidth)
        .fillMaxWidth()
        .shadow(AppTheme.elevation.level4, shape)
        .border(1.dp, AppTheme.colors.border, shape)
