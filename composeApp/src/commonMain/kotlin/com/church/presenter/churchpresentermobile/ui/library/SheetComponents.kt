package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors

/** A finished sync's result, in the sheet's own card style. */
@Composable
internal fun OutcomeCard(message: String, tint: Color, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Text(
        text = message,
        color = tint,
        style = AppTheme.typography.caption,
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(colors.surface)
            .padding(AppTheme.spacing.spacing16),
    )
}
