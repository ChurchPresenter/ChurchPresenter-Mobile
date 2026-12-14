package com.church.presenter.churchpresentermobile.composables.feedback

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.church.presenter.churchpresentermobile.composables.defaults.MessageDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * The caps label over a group of rows, from the Messages board.
 *
 * @param title the group's name; drawn in capitals.
 * @param modifier applied to the row.
 * @param trailing a caption at the end, such as a count.
 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val muted = AppTheme.colors.muted
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = MessageDefaults.SectionHorizontalPadding,
                vertical = MessageDefaults.SectionVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = title.uppercase(),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = AppTheme.typography.overline.copy(color = muted),
        )
        trailing?.let { BasicText(it, style = AppTheme.typography.caption.copy(color = muted)) }
    }
}
