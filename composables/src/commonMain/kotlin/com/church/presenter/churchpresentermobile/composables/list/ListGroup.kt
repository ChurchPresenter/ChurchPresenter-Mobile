package com.church.presenter.churchpresentermobile.composables.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.church.presenter.churchpresentermobile.composables.defaults.ListDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * Rows grouped in a card, from the Lists and cards board: radius 16, a hairline edge, and
 * it clips its rows. Put an inset
 * [HorizontalDivider][com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider]
 * between rows, never after the last.
 *
 * @param modifier applied to the card.
 * @param content the rows.
 */
@Composable
fun ListGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.radius16
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface, shape)
            .border(ListDefaults.Hairline, colors.border, shape),
        content = content,
    )
}

/**
 * A key on the left and its value on the right, from the Lists and cards board. The value
 * can be selected and copied.
 *
 * @param key what the value is.
 * @param value the value.
 * @param modifier applied to the row.
 */
@Composable
fun KeyValueRow(key: String, value: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ListDefaults.KeyValueHeight)
            .padding(horizontal = ListDefaults.Padding, vertical = ListDefaults.KeyValueVertical),
        horizontalArrangement = Arrangement.spacedBy(ListDefaults.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = key,
            style = AppTheme.typography.labelLarge.copy(color = colors.muted, fontWeight = FontWeight.Normal),
        )
        SelectionContainer(Modifier.weight(1f)) {
            BasicText(
                text = value,
                style = AppTheme.typography.labelLarge.copy(
                    color = colors.text,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                ),
            )
        }
    }
}
