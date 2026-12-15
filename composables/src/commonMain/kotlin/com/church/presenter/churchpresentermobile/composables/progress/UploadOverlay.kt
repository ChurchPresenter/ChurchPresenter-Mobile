package com.church.presenter.churchpresentermobile.composables.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.defaults.MobileAlertDialogDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.ProgressDefaults
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.UploadOverlayLabels
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A transfer in progress, over a scrim, from the Progress board.
 *
 * @param title what is happening: "Sending to your computer", or after it, "Sent to your computer".
 * @param progress 0–1, or null while the total is unknown.
 * @param status running, finished, failed (offers Retry and Cancel) or paused.
 * @param labels the failed state's button words.
 * @param onRetry called by Retry.
 * @param onCancel called by Cancel.
 * @param modifier applied to the scrim, which fills the screen.
 * @param detail the left meta line: percent and size, "42% · 3.1 of 7.4 MB".
 * @param fileName the right meta line.
 */
@Composable
fun UploadOverlay(
    title: String,
    progress: Float?,
    status: ProgressStatus,
    labels: UploadOverlayLabels,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    fileName: String? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(ProgressDefaults.OverlayRadius)
    Box(
        modifier
            .fillMaxSize()
            .background(colors.scrim)
            // The screen underneath stays drawn but must not be pressed mid-transfer: take every touch
            // the card's own buttons leave, so none reaches what is behind the scrim.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = MobileAlertDialogDefaults.ScreenMargin)
                .widthIn(max = ProgressDefaults.OverlayMaxWidth)
                .fillMaxWidth()
                .shadow(AppTheme.elevation.level4, shape)
                .background(colors.surface, shape)
                .border(1.dp, colors.border, shape)
                .padding(ProgressDefaults.OverlayPadding),
            verticalArrangement = Arrangement.spacedBy(ProgressDefaults.OverlayGap),
        ) {
            Text(
                text = title,
                style = AppTheme.typography.bodyLargeSemiBold.copy(
                    color = if (status == ProgressStatus.Failed) colors.danger else colors.text,
                ),
            )
            LinearProgress(progress, status)
            if (detail != null || fileName != null) {
                Row(Modifier.fillMaxWidth()) {
                    val meta = AppTheme.typography.caption.copy(color = colors.muted)
                    Text(detail.orEmpty(), Modifier.weight(1f), style = meta, maxLines = 1)
                    Text(
                        text = fileName.orEmpty(),
                        modifier = Modifier.weight(1f),
                        style = meta.copy(textAlign = TextAlign.End),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (status == ProgressStatus.Failed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MobileAlertDialogDefaults.ActionGap, Alignment.End),
                ) {
                    StandardButton(
                        text = labels.cancel,
                        onClick = onCancel,
                        hierarchy = ButtonHierarchy.Secondary,
                        intent = ButtonIntent.Neutral,
                    )
                    StandardButton(labels.retry, onRetry)
                }
            }
        }
    }
}
