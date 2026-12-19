package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.model.AnnouncementType
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.announcements_preview_placeholder
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementForm
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_FONT_SCALE = 0.32f
private const val PREVIEW_MIN_FONT_SP = 14f
private const val PREVIEW_MAX_FONT_SP = 44f

/** The color a stored `#RRGGBB` names; white when it names none. */
internal fun parseHex(hex: String): Color = try {
    Color(("FF" + hex.removePrefix("#")).toLong(HEX_RADIX))
} catch (_: Exception) { Color.White }

private fun p2(n: Int) = n.toString().padStart(2, '0')

/** The small caps label over a group of controls. */
@Composable
internal fun Overline(label: String) {
    val colors = LocalAppColors.current
    Text(
        label.uppercase(),
        color = colors.muted,
        style = AppTheme.typography.overlineSpacing04,
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing08))
}

/** The notice as the congregation will see it, on a screen-shaped card. */
@Composable
internal fun PreviewCard(form: AnnouncementForm, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val previewPlaceholder = stringResource(Res.string.announcements_preview_placeholder)
    val previewText = when (form.type) {
        AnnouncementType.TEXT -> form.text.ifBlank { previewPlaceholder }
        AnnouncementType.COUNTDOWN -> "${p2(form.hours)}:${p2(form.minutes)}:${p2(form.seconds)}"
        AnnouncementType.COUNT_UP -> "00:00"
        AnnouncementType.CLOCK -> "12:00:00"
        AnnouncementType.COUNTDOWN_TO_TIME -> "→ ${p2(form.targetHour)}:${p2(form.targetMinute)}"
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(SCREEN_ASPECT_RATIO)
            .clip(AppTheme.shapes.radius12)
            .background(parseHex(form.backgroundColor))
            .border(1.dp, colors.border, AppTheme.shapes.radius12)
            .padding(AppTheme.spacing.spacing16),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            previewText,
            color = parseHex(form.textColor),
            fontSize = (form.fontSize * PREVIEW_FONT_SCALE).coerceIn(PREVIEW_MIN_FONT_SP, PREVIEW_MAX_FONT_SP).sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}
