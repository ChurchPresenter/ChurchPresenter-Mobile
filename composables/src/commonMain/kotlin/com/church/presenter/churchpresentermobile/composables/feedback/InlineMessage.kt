package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.church.presenter.churchpresentermobile.composables.defaults.MessageDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check_circle
import com.church.presenter.churchpresentermobile.icons.ic_error_outline
import com.church.presenter.churchpresentermobile.icons.ic_info_outlined
import com.church.presenter.churchpresentermobile.icons.ic_warning
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.vectorResource

/** The color a message of [intent] is written in, from the Messages board. */
internal fun AppColors.messageColor(intent: MessageIntent): Color = when (intent) {
    MessageIntent.Success -> accent
    MessageIntent.Error -> danger
    MessageIntent.Warning -> warning
    MessageIntent.Info -> text
}

/** The icon that says a message's meaning without its color. */
internal fun messageIcon(intent: MessageIntent): DrawableResource = when (intent) {
    MessageIntent.Success -> IconsRes.drawable.ic_check_circle
    MessageIntent.Error -> IconsRes.drawable.ic_error_outline
    MessageIntent.Warning -> IconsRes.drawable.ic_warning
    MessageIntent.Info -> IconsRes.drawable.ic_info_outlined
}

/**
 * A problem under a field, from the Messages board's "Problem text": caption text after a
 * 14dp icon. Also a text field's helper line when it has an error or warning.
 *
 * @param text the message.
 * @param intent [MessageIntent.Error] or [MessageIntent.Warning], usually.
 * @param modifier applied to the row.
 */
@Composable
fun InlineMessage(text: String, intent: MessageIntent, modifier: Modifier = Modifier) {
    val color = AppTheme.colors.messageColor(intent)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(MessageDefaults.InlineIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TintedIcon(
            icon = rememberVectorPainter(vectorResource(messageIcon(intent))),
            tint = color,
            modifier = Modifier.size(MessageDefaults.InlineIconSize),
        )
        BasicText(text = text, style = AppTheme.typography.caption.copy(color = color))
    }
}
