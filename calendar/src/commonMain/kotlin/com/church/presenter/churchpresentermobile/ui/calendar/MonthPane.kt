package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.YearMonthRef
import com.church.presenter.churchpresentermobile.calendar.dayShortName
import com.church.presenter.churchpresentermobile.calendar.monthGridDates
import com.church.presenter.churchpresentermobile.calendar.monthTitle
import com.church.presenter.churchpresentermobile.calendar.storedDate
import com.church.presenter.churchpresentermobile.calendar.weekDays
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.feedback.SectionHeader
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_left
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.ServiceKind
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_kind_midweek
import com.church.presenter.churchpresentermobile.strings.calendar_kind_special
import com.church.presenter.churchpresentermobile.strings.calendar_kind_sunday
import com.church.presenter.churchpresentermobile.strings.calendar_next_month
import com.church.presenter.churchpresentermobile.strings.calendar_prev_month
import com.church.presenter.churchpresentermobile.strings.calendar_service_types
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private const val DAYS_PER_WEEK = 7
private const val MAX_DOTS = 3

/**
 * A day cell's width over its height. Wider than tall: a square cell left six weeks of empty
 * space around each number and pushed the day's Add service off a phone's screen.
 */
private const val DAY_CELL_ASPECT = 1.3f

/** The month grid: a dot under each planned day, the selected day lit, today ringed. */
@Composable
internal fun MonthGrid(
    month: YearMonthRef,
    selected: LocalDate,
    today: LocalDate,
    services: List<PlannedService>,
    onSelect: (LocalDate) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val byDate = services.groupBy { it.date }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_left),
                contentDescription = stringResource(Res.string.calendar_prev_month),
                onClick = onPrevious,
                modifier = Modifier.testTag(CalendarTags.MONTH_PREVIOUS),
                style = IconButtonStyle.Tile,
                size = IconButtonSize.ExtraSmall,
            )
            Text(
                text = monthTitle(month),
                color = colors.text,
                style = AppTheme.typography.labelLarge,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            IconButton(
                icon = vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
                contentDescription = stringResource(Res.string.calendar_next_month),
                onClick = onNext,
                modifier = Modifier.testTag(CalendarTags.MONTH_NEXT),
                style = IconButtonStyle.Tile,
                size = IconButtonSize.ExtraSmall,
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.spacing08))
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDays().forEach { day ->
                Text(
                    text = dayShortName(day),
                    color = colors.muted,
                    style = AppTheme.typography.overline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(AppTheme.spacing.spacing04))
        monthGridDates(month).chunked(DAYS_PER_WEEK).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        inMonth = month.contains(date),
                        selected = date == selected,
                        isToday = date == today,
                        dots = byDate[storedDate(date)].orEmpty()
                            .map { ServiceKind.byId(it.kind).colorHex }
                            .take(MAX_DOTS),
                        onClick = { onSelect(date) },
                        modifier = Modifier.weight(1f).testTag(CalendarTags.day(storedDate(date))),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    selected: Boolean,
    isToday: Boolean,
    dots: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Column(
        modifier = modifier
            .aspectRatio(DAY_CELL_ASPECT)
            .padding(AppTheme.spacing.spacing02)
            .clip(AppTheme.shapes.radius12)
            .background(if (selected) colors.accent else colors.background.copy(alpha = 0f))
            .then(
                if (isToday && !selected) {
                    Modifier.border(1.dp, colors.accent, AppTheme.shapes.radius12)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = date.day.toString(),
            color = when {
                selected -> colors.onAccent
                !inMonth -> colors.dim
                else -> colors.text
            },
            style = if (selected || isToday) {
                AppTheme.typography.bodyMediumBold
            } else {
                AppTheme.typography.bodyMediumMedium
            },
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing02),
            modifier = Modifier.height(6.dp),
        ) {
            dots.forEach { hex ->
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(AppTheme.shapes.radius04)
                        .background(if (selected) colors.onAccent else colorOf(hex)),
                )
            }
        }
    }
}

/** How many of each kind the month holds, under the grid. */
@Composable
internal fun ServiceTypesLegend(services: List<PlannedService>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06)) {
        SectionHeader(stringResource(Res.string.calendar_service_types))
        ServiceKind.entries.forEach { kind ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                ColorDot(kind.colorHex)
                Text(
                    kindName(kind),
                    color = colors.secondary,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    services.count { it.kind == kind.id }.toString(),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                )
            }
        }
    }
}

@Composable
internal fun kindName(kind: ServiceKind): String = stringResource(
    when (kind) {
        ServiceKind.SUNDAY -> Res.string.calendar_kind_sunday
        ServiceKind.MIDWEEK -> Res.string.calendar_kind_midweek
        ServiceKind.SPECIAL -> Res.string.calendar_kind_special
    },
)
