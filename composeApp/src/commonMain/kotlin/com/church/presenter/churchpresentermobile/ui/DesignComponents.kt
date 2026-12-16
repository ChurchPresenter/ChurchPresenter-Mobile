package com.church.presenter.churchpresentermobile.ui

import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors

/**
 * Overline row like "ALL SONGS ........ 8 songs" / "TODAY ........ 6 photos".
 */
@Composable
fun OverlineRow(
    label: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label.uppercase(),
            color = colors.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.05.em,
        )
        if (trailing != null) {
            Text(
                text = trailing,
                color = colors.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
            )
        }
    }
}

/**
 * "Now live" toast card: accent-tint rounded card, dot + message.
 */
@Composable
fun LiveToast(
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.accentTintStrong)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(colors.accent)
        )
        Text(
            text = message,
            color = colors.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
