package com.church.presenter.churchpresentermobile.composables.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.church.presenter.churchpresentermobile.composables.defaults.CardDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.animatedStateFill
import com.church.presenter.churchpresentermobile.composables.foundation.focusRing
import com.church.presenter.churchpresentermobile.composables.foundation.rememberControlState
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A plain card, from the Lists and cards board: radius 16, padding 16, a hairline edge,
 * no shadow. With [onClick] the whole card is the target.
 *
 * @param modifier applied to the card.
 * @param onClick makes it tappable.
 * @param enabled whether a tappable card can be tapped.
 * @param interactionSource drives the pressed and focus looks.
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
    val state = rememberControlState(interactionSource, enabled)
    val fill = animatedStateFill(colors.surface, colors.text, state)
    Column(
        modifier = modifier
            .focusRing(state, colors.focusRing, AppTheme.radius.radius16)
            .clip(shape)
            .background(fill, shape)
            .border(CardDefaults.Hairline, colors.border, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interactionSource, null, enabled, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(CardDefaults.Padding),
        verticalArrangement = Arrangement.spacedBy(CardDefaults.Gap),
        content = content,
    )
}

/** A card's title, Title small. */
@Composable
fun CardTitle(text: String, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = AppTheme.typography.titleSmall.copy(color = AppTheme.colors.text))
}

/** A card's body text, Body medium in muted. */
@Composable
fun CardBody(text: String, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = AppTheme.typography.bodyMedium.copy(color = AppTheme.colors.muted))
}
