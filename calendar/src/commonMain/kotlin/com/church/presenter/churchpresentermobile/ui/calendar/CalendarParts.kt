package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.standalone.parseHexColor
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors

/** A small caps label over a group, optionally with a count on the right. */
@Composable
internal fun CalendarOverline(label: String, modifier: Modifier = Modifier, trailing: String? = null) {
    val colors = LocalAppColors.current
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = label.uppercase(),
            style = AppTheme.typography.overline.copy(color = colors.muted),
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            BasicText(text = trailing, style = AppTheme.typography.caption.copy(color = colors.muted))
        }
    }
}

/** A bordered surface card, the row and list-item shape everywhere in the planner. */
@Composable
internal fun CalendarCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(if (selected) colors.accentTint else colors.surface)
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) colors.accent else colors.borderSubtle,
                AppTheme.shapes.radius16,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
        content = content,
    )
}

/** A row's kind, as a tinted square icon. */
@Composable
internal fun KindBadge(kind: String, modifier: Modifier = Modifier, size: Dp = 30.dp) {
    val look = kindLook(kind)
    Box(
        modifier = modifier
            .size(size)
            .clip(AppTheme.shapes.radius08)
            .background(look.tint.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            imageVector = look.icon,
            contentDescription = null,
            modifier = Modifier.size(size / 2 + 1.dp),
            colorFilter = ColorFilter.tint(look.tint),
        )
    }
}

/** A small round swatch, for service types and section colors. */
@Composable
internal fun ColorDot(hex: String, modifier: Modifier = Modifier, size: Dp = 8.dp) {
    val colors = LocalAppColors.current
    Box(modifier = modifier.size(size).clip(AppTheme.shapes.full).background(parseHexColor(hex, colors.accent)))
}

@Composable
internal fun colorOf(hex: String): Color = parseHexColor(hex, LocalAppColors.current.accent)

@Composable
internal fun TitleText(text: String, modifier: Modifier = Modifier, style: TextStyle = AppTheme.typography.labelLarge) {
    BasicText(
        text = text,
        style = style.copy(color = LocalAppColors.current.text),
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun MutedText(text: String, modifier: Modifier = Modifier, maxLines: Int = 1) {
    BasicText(
        text = text,
        style = AppTheme.typography.caption.copy(color = LocalAppColors.current.muted),
        modifier = modifier,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}
