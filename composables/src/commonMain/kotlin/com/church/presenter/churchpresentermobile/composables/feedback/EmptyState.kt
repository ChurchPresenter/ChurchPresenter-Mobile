package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextAlign
import com.church.presenter.churchpresentermobile.composables.defaults.EmptyStateDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * What a list shows when it has nothing in it, from the Empty states board: the content
 * type's icon, a title, a line of help, and what to do about it.
 *
 * @param icon the content type's icon, such as a music note for songs.
 * @param title what is missing: "No songs yet".
 * @param modifier applied to the area, which centers its content.
 * @param body how to fill it.
 * @param action the main way out: a secondary
 *   [StandardButton][com.church.presenter.churchpresentermobile.composables.button.StandardButton]
 *   with an icon, full width.
 * @param secondaryAction a tertiary button under it.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: (@Composable () -> Unit)? = null,
    secondaryAction: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier.fillMaxSize().padding(horizontal = EmptyStateDefaults.SidePadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = EmptyStateDefaults.MaxTextWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EmptyStateDefaults.IconGap),
        ) {
            TintedIcon(rememberVectorPainter(icon), colors.muted, Modifier.size(EmptyStateDefaults.IconSize))
            BasicText(
                text = title,
                style = AppTheme.typography.titleSmall.copy(color = colors.text, textAlign = TextAlign.Center),
            )
            body?.let {
                BasicText(
                    text = it,
                    style = AppTheme.typography.bodyMedium.copy(color = colors.muted, textAlign = TextAlign.Center),
                )
            }
            if (action != null) {
                Spacer(Modifier.height(EmptyStateDefaults.ActionGap))
                action()
            }
            secondaryAction?.invoke()
        }
    }
}
