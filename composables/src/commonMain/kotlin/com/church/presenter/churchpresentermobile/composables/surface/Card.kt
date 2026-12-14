package com.church.presenter.churchpresentermobile.composables.surface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.composables.defaults.MobileCardDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.WithRipple
import com.church.presenter.churchpresentermobile.composables.foundation.rememberFocusRing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A plain card, from the Lists and cards board: Material3's [OutlinedCard], restyled: radius 16,
 * padding 16, a hairline edge,
 * no shadow. With [onClick] the whole card is the target.
 *
 * @param modifier applied to the card.
 * @param onClick makes it tappable.
 * @param enabled whether a tappable card can be tapped.
 * @param interactionSource drives the ripple and the focus ring.
 * @param content its text and actions; [CardTitle] and [CardBody] give the board's styles.
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.radius16
    val look = CardDefaults.outlinedCardColors(
        containerColor = colors.surface,
        contentColor = colors.text,
        disabledContainerColor = colors.surface,
        disabledContentColor = colors.onDisabled,
    )
    val edge = BorderStroke(MobileCardDefaults.Hairline, colors.border)
    val inside: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(MobileCardDefaults.Padding),
            verticalArrangement = Arrangement.spacedBy(MobileCardDefaults.Gap),
            content = content,
        )
    }
    if (onClick == null) {
        OutlinedCard(modifier, shape, look, border = edge, content = inside)
    } else {
        WithRipple(colors.text) {
            OutlinedCard(
                onClick = onClick,
                modifier = modifier.then(rememberFocusRing(interactionSource, enabled, AppTheme.radius.radius16)),
                enabled = enabled,
                shape = shape,
                colors = look,
                border = edge,
                interactionSource = interactionSource,
                content = inside,
            )
        }
    }
}

/** A card's title, Title small. */
@Composable
fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = AppTheme.colors.text, style = AppTheme.typography.titleSmall)
}

/** A card's body text, Body medium in muted. */
@Composable
fun CardBody(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = AppTheme.colors.muted, style = AppTheme.typography.bodyMedium)
}
