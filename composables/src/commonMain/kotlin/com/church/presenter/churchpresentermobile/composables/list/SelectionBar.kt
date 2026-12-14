package com.church.presenter.churchpresentermobile.composables.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.defaults.SelectionBarDefaults
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * The bar that replaces the screen header while several items are selected, from the
 * Selection bar board, on a Material3 [Surface]: ×, "N selected", then the actions as 48dp icon buttons, delete last.
 * More than three actions: put the rest in an
 * [OverflowMenu][com.church.presenter.churchpresentermobile.composables.menu.OverflowMenu].
 *
 * @param countText "3 selected", from the caller's plural resource.
 * @param onClear ends selection.
 * @param clearContentDescription what a screen reader says for ×.
 * @param modifier applied to the bar.
 * @param actions the [IconButton]s, in [IconButtonStyle.Accent]; delete last, in
 *   [IconButtonStyle.Critical].
 */
@Composable
fun SelectionBar(
    countText: String,
    onClear: () -> Unit,
    clearContentDescription: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth().height(SelectionBarDefaults.Height),
        shape = AppTheme.shapes.radius12,
        color = colors.accentTint,
        contentColor = colors.accent,
    ) {
        SelectionBarRow(countText, onClear, clearContentDescription, actions)
    }
}

@Composable
private fun SelectionBarRow(
    countText: String,
    onClear: () -> Unit,
    clearContentDescription: String,
    actions: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier.padding(SelectionBarDefaults.Padding),
        horizontalArrangement = Arrangement.spacedBy(SelectionBarDefaults.Gap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_close),
            contentDescription = clearContentDescription,
            onClick = onClear,
            style = IconButtonStyle.Accent,
        )
        Text(
            text = countText,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            color = AppTheme.colors.accent,
            style = AppTheme.typography.titleMedium,
        )
        actions()
    }
}
