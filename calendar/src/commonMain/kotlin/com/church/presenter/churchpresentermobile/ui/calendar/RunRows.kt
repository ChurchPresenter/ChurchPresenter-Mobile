package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.ClockedRow
import com.church.presenter.churchpresentermobile.calendar.clockText
import com.church.presenter.churchpresentermobile.calendar.formatDuration
import com.church.presenter.churchpresentermobile.calendar.minutesOfDay
import com.church.presenter.churchpresentermobile.calendar.timeFromMinutes
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close_outlined
import com.church.presenter.churchpresentermobile.icons.ic_drag_indicator
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_up
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.RowEnd
import com.church.presenter.churchpresentermobile.model.RowKind
import com.church.presenter.churchpresentermobile.model.RowTiming
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_chip_after_prev
import com.church.presenter.churchpresentermobile.strings.calendar_chip_blank
import com.church.presenter.churchpresentermobile.strings.calendar_chip_loop
import com.church.presenter.churchpresentermobile.strings.calendar_chip_minus_minutes
import com.church.presenter.churchpresentermobile.strings.calendar_chip_next_item
import com.church.presenter.churchpresentermobile.strings.calendar_chip_on_time
import com.church.presenter.churchpresentermobile.strings.calendar_move_down
import com.church.presenter.churchpresentermobile.strings.calendar_move_up
import com.church.presenter.churchpresentermobile.strings.calendar_remove_row
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** A section heading: a drag handle, a color bar and the name in small caps. */
@Composable
internal fun SectionRow(row: PlanRow.Section, actions: RowActions, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val tint = colorOf(row.color)
    Row(
        modifier = modifier.fillMaxWidth()
            .clickable(onClick = actions.onOpen)
            // The sides match ItemRow's, so the handles and the buttons of both line up in columns.
            .padding(
                start = AppTheme.spacing.spacing08,
                end = AppTheme.spacing.spacing12,
                top = AppTheme.spacing.spacing08,
                bottom = AppTheme.spacing.spacing08,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_drag_indicator),
            contentDescription = null,
            tint = colors.dim,
            modifier = Modifier.size(18.dp).then(actions.handle),
        )
        Box(modifier = Modifier.width(3.dp).height(14.dp).clip(AppTheme.shapes.radius04).background(tint))
        Text(
            text = row.title.uppercase(),
            color = tint,
            style = AppTheme.typography.overline,
            modifier = Modifier.weight(1f).padding(start = AppTheme.spacing.spacing04),
        )
        InlineRowActions(row.id, actions)
    }
}

/** An item row: its projected time, kind, title, length, and the chips that say how it runs. */
@Composable
internal fun ItemRow(clocked: ClockedRow, serviceStart: String, actions: RowActions, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val row = clocked.row
    val isCue = row is PlanRow.Ref && row.kind == RowKind.CUE
    val stroke = if (isCue) colors.accent else colors.borderSubtle
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AppTheme.shapes.radius16)
            .background(if (isCue) colors.accentTint else colors.surface)
            .border(1.dp, stroke, AppTheme.shapes.radius16)
            .clickable(onClick = actions.onOpen)
            .padding(
                start = AppTheme.spacing.spacing08,
                end = AppTheme.spacing.spacing12,
                top = AppTheme.spacing.spacing10,
                bottom = AppTheme.spacing.spacing10,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            vectorResource(IconsRes.drawable.ic_drag_indicator),
            contentDescription = null,
            tint = colors.dim,
            modifier = Modifier.size(18.dp).then(actions.handle),
        )
        Spacer(Modifier.width(AppTheme.spacing.spacing06))
        Text(
            text = clocked.startMinutes?.let { clockText(timeFromMinutes(it)) }.orEmpty(),
            color = if (isCue) colors.accent else colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.width(56.dp),
            maxLines = 1,
        )
        Spacer(Modifier.width(AppTheme.spacing.spacing08))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                KindBadge(row.kindKey, size = 26.dp)
                Text(
                    text = row.title,
                    color = colors.text,
                    style = AppTheme.typography.bodyMediumSemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.padding(top = AppTheme.spacing.spacing04),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
            ) {
                MutedText(rowSubtitle(row), modifier = Modifier.weight(1f, fill = false))
                timingBadges(clocked.timing, serviceStart).forEach { Tag(it, allCaps = false) }
            }
        }
        RowLength(clocked, isCue)
        InlineRowActions(row.id, actions)
    }
}

/** How long the row runs or, for a cue, what it does. */
@Composable
private fun RowLength(clocked: ClockedRow, isCue: Boolean) {
    val colors = LocalAppColors.current
    val row = clocked.row
    val modifier = Modifier.padding(start = AppTheme.spacing.spacing08)
    if (isCue) {
        Text(
            text = rowSubtitle(row).ifEmpty { row.title }.uppercase(),
            color = colors.accent,
            style = AppTheme.typography.overline,
            modifier = modifier,
        )
    } else {
        clocked.seconds?.let { seconds ->
            Text(
                text = formatDuration(seconds),
                color = colors.text,
                style = AppTheme.typography.labelSmall,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun InlineRowActions(rowId: String, actions: RowActions) {
    if (actions.onMoveUp == null && actions.onMoveDown == null && actions.onRemove == null) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing02),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallIconButton(
            vectorResource(IconsRes.drawable.ic_keyboard_arrow_up),
            stringResource(Res.string.calendar_move_up),
            actions.onMoveUp,
            IconButtonStyle.Plain,
            Modifier.testTag(CalendarTags.rowMoveUp(rowId)),
        )
        SmallIconButton(
            vectorResource(IconsRes.drawable.ic_keyboard_arrow_down),
            stringResource(Res.string.calendar_move_down),
            actions.onMoveDown,
            IconButtonStyle.Plain,
            Modifier.testTag(CalendarTags.rowMoveDown(rowId)),
        )
        SmallIconButton(
            vectorResource(IconsRes.drawable.ic_close_outlined),
            stringResource(Res.string.calendar_remove_row),
            actions.onRemove,
            IconButtonStyle.Critical,
            Modifier.testTag(CalendarTags.rowRemove(rowId)),
        )
    }
}

@Composable
private fun SmallIconButton(
    icon: ImageVector,
    description: String,
    onClick: (() -> Unit)?,
    style: IconButtonStyle,
    modifier: Modifier,
) {
    // No action (the first row cannot move up): shown, but disabled.
    IconButton(
        icon,
        description,
        onClick = { onClick?.invoke() },
        modifier = modifier,
        style = style,
        size = IconButtonSize.ExtraSmall,
        enabled = onClick != null,
    )
}

/** The second line under a title: the songbook, the passage's first words, who is ministering. */
internal fun rowSubtitle(row: PlanRow): String = when (row) {
    is PlanRow.Song -> row.songbook
    is PlanRow.Bible -> row.preview
    is PlanRow.Ministry -> row.detail
    is PlanRow.Preset -> row.title
    is PlanRow.Ref -> row.subtitle
    is PlanRow.Section -> ""
}

/** `Loop` · `Next` · `−15` — only what differs from a row cued by hand. */
@Composable
internal fun timingBadges(timing: RowTiming, serviceStart: String): List<String> {
    val badges = mutableListOf<String>()
    if (timing.repeats == 0) badges += stringResource(Res.string.calendar_chip_loop)
    if (timing.repeats > 1) badges += "${timing.repeats}x"
    when (timing.atEnd) {
        RowEnd.NEXT -> badges += stringResource(Res.string.calendar_chip_next_item)
        RowEnd.BLANK -> badges += stringResource(Res.string.calendar_chip_blank)
    }
    val startMinutes = minutesOfDay(serviceStart)
    val rowMinutes = timing.startAt.takeIf { it.isNotEmpty() }?.let(::minutesOfDay)
    when {
        rowMinutes != null && startMinutes != null && rowMinutes < startMinutes ->
            badges += stringResource(Res.string.calendar_chip_minus_minutes, startMinutes - rowMinutes)
        rowMinutes != null && startMinutes != null && rowMinutes == startMinutes ->
            badges += stringResource(Res.string.calendar_chip_on_time)
        rowMinutes != null -> badges += clockText(timing.startAt)
        timing.followsPrevious -> badges += stringResource(Res.string.calendar_chip_after_prev)
    }
    return badges
}
