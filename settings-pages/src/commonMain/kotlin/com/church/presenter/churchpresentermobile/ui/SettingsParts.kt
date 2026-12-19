package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors

/**
 * A bordered surface card, the container for a group of rows on a settings
 * page — and, with the tablet's larger radius and padding, in the status modal.
 */
@Composable
internal fun SettingsCard(
    modifier: Modifier = Modifier,
    radius: Dp = AppTheme.radius.radius16,
    padding: PaddingValues = PaddingValues(
        horizontal = AppTheme.spacing.spacing16,
        vertical = AppTheme.spacing.spacing16,
    ),
    content: @Composable () -> Unit,
) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.borderSubtle, shape)
            .padding(padding),
    ) { content() }
}
