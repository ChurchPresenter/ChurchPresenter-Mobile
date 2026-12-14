package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MessageDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.TintedIcon
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * An outcome card, from the Messages board: what just happened, in a card with an icon so
 * the meaning is not carried by color alone.
 *
 * @param text the message.
 * @param intent success, error, warning or info.
 * @param modifier applied to the card, which fills the width.
 */
@Composable
fun Banner(text: String, intent: MessageIntent, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val color = colors.messageColor(intent)
    val shape = RoundedCornerShape(MessageDefaults.BannerRadius)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(1.dp, colors.border, shape)
            .padding(
                horizontal = MessageDefaults.BannerHorizontalPadding,
                vertical = MessageDefaults.BannerVerticalPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(MessageDefaults.BannerIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TintedIcon(
            icon = rememberVectorPainter(vectorResource(messageIcon(intent))),
            tint = color,
            modifier = Modifier.size(MessageDefaults.BannerIconSize),
        )
        BasicText(text, modifier = Modifier.weight(1f), style = AppTheme.typography.bodyMedium.copy(color = color))
    }
}
