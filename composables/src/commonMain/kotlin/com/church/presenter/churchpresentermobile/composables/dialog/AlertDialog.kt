package com.church.presenter.churchpresentermobile.composables.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.church.presenter.churchpresentermobile.composables.defaults.AlertDialogDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A question that blocks the screen until it is answered, from the Dialogs board.
 *
 * Built on foundation's Dialog, not Material's. Tapping outside is [onDismissRequest]:
 * make that the safe answer.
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
    DialogCard(onDismissRequest, modifier) { AlertDialogContent(title, text, confirm, dismiss) }
}

/** The dialog's content, without the window: what a screenshot captures. */
@Composable
internal fun AlertDialogContent(
    title: String,
    text: String?,
    confirm: @Composable () -> Unit,
    dismiss: (@Composable () -> Unit)?,
) {
    BasicText(
        text = title,
        modifier = Modifier.semantics { heading() },
        style = AppTheme.typography.titleMedium.copy(color = AppTheme.colors.text),
    )
    text?.let { BasicText(it, style = AppTheme.typography.bodyMedium.copy(color = AppTheme.colors.muted)) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AlertDialogDefaults.ActionGap, Alignment.End),
    ) {
        dismiss?.invoke()
        confirm()
    }
}

/** The Dialogs board's card on its scrim: 24dp radius, 312–400dp wide. */
@Composable
internal fun DialogCard(
    onDismissRequest: () -> Unit,
    modifier: Modifier,
    maxWidth: Dp = AlertDialogDefaults.MaxWidth,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        DialogSurface(modifier, maxWidth, content)
    }
}

/** The card itself, without the window: what a screenshot of a dialog captures. */
@Composable
internal fun DialogSurface(
    modifier: Modifier,
    maxWidth: Dp = AlertDialogDefaults.MaxWidth,
    content: @Composable () -> Unit,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(AlertDialogDefaults.Radius)
    Column(
        modifier = modifier
            .padding(horizontal = AlertDialogDefaults.ScreenMargin)
            .widthIn(max = maxWidth)
            .fillMaxWidth()
            .shadow(AppTheme.elevation.level4, shape)
            .background(colors.surface, shape)
            .border(1.dp, colors.border, shape)
            .padding(
                start = AlertDialogDefaults.Padding,
                top = AlertDialogDefaults.Padding,
                end = AlertDialogDefaults.Padding,
                bottom = AlertDialogDefaults.BottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(AlertDialogDefaults.Gap),
    ) {
        content()
    }
}
