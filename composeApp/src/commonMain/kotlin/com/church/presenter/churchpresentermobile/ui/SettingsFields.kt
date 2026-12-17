package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors

@Composable
internal fun StatusDot(color: Color, size: Dp = 10.dp) {
    Box(
        modifier = Modifier
            .size(size + 8.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.2f))
            .padding(AppTheme.spacing.spacing04)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
internal fun KeyValueRow(label: String, value: String, modifier: Modifier = Modifier) {
    val look = LocalAppColors.current
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = look.secondary, style = AppTheme.typography.labelLargeMedium)
        Text(
            value,
            color = look.muted,
            style = AppTheme.typography.labelLargeMedium,
        )
    }
}

@Composable
internal fun Footnote(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = LocalAppColors.current.muted,
        style = AppTheme.typography.caption,
        modifier = modifier.padding(horizontal = AppTheme.spacing.spacing04),
    )
}
