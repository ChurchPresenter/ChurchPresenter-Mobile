package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.calendar.clockText
import com.church.presenter.churchpresentermobile.calendar.dayName
import com.church.presenter.churchpresentermobile.calendar.dayOverline
import com.church.presenter.churchpresentermobile.calendar.minutesText
import com.church.presenter.churchpresentermobile.calendar.shortDate
import com.church.presenter.churchpresentermobile.calendar.totalSeconds
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month_outlined
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.ServiceKind
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_add_service
import com.church.presenter.churchpresentermobile.strings.calendar_copy_last
import com.church.presenter.churchpresentermobile.strings.calendar_empty_hint
import com.church.presenter.churchpresentermobile.strings.calendar_nothing_planned
import com.church.presenter.churchpresentermobile.strings.calendar_service_count_one
import com.church.presenter.churchpresentermobile.strings.calendar_service_count_other
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** The selected day's services as cards, or the empty day with its two ways out. */
@Composable
internal fun DayServices(
    date: LocalDate,
    services: List<PlannedService>,
    selectedId: String?,
    onOpen: (PlannedService) -> Unit,
    onAdd: () -> Unit,
    onCopyLast: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        if (services.isEmpty()) {
            EmptyDay(date, onAdd, onCopyLast)
        } else {
            CalendarOverline(dayOverline(date), trailing = serviceCountText(services.size))
            services.forEach { service ->
                ServiceCard(
                    service,
                    selected = service.id == selectedId,
                    onClick = { onOpen(service) },
                    modifier = Modifier.testTag(CalendarTags.serviceCard(service.id)),
                )
            }
        }
    }
}

/** A service in the day's list: a color bar for its kind, its name, and when and how long. */
@Composable
internal fun ServiceCard(
    service: PlannedService,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    CalendarCard(modifier = modifier, selected = selected, onClick = onClick) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .clip(AppTheme.shapes.radius04)
                .background(colorOf(ServiceKind.byId(service.kind).colorHex)),
        )
        Column(modifier = Modifier.weight(1f)) {
            TitleText(service.name)
            MutedText(serviceSummary(service))
        }
        Image(
            imageVector = vectorResource(IconsRes.drawable.ic_keyboard_arrow_right),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            colorFilter = ColorFilter.tint(if (selected) colors.accent else colors.dim),
        )
    }
}

/** `10:00 AM · 12 items · 69 min`. */
@Composable
internal fun serviceSummary(service: PlannedService): String {
    val parts = mutableListOf(clockText(service.startTime), itemCountText(service.rows))
    val seconds = totalSeconds(service)
    if (seconds > 0) parts += minutesText(seconds)
    return parts.joinToString(" · ")
}

@Composable
internal fun serviceCountText(count: Int): String =
    if (count == 1) {
        stringResource(Res.string.calendar_service_count_one)
    } else {
        stringResource(Res.string.calendar_service_count_other, count)
    }

@Composable
private fun EmptyDay(date: LocalDate, onAdd: () -> Unit, onCopyLast: (() -> Unit)?) {
    val colors = LocalAppColors.current
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(AppTheme.spacing.spacing20))
        Box(
            modifier = Modifier.size(44.dp).clip(AppTheme.shapes.radius12).background(colors.surfaceStrong),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                imageVector = vectorResource(IconsRes.drawable.ic_calendar_month_outlined),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                colorFilter = ColorFilter.tint(colors.muted),
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.spacing16))
        BasicText(
            text = "${stringResource(Res.string.calendar_nothing_planned)}\n${shortDate(date)}",
            style = AppTheme.typography.labelLarge.copy(color = colors.text, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing06))
        BasicText(
            text = stringResource(Res.string.calendar_empty_hint),
            style = AppTheme.typography.caption.copy(color = colors.muted, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing20))
        StandardButton(
            text = stringResource(Res.string.calendar_add_service),
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth().testTag(CalendarTags.DAY_ADD),
        )
        if (onCopyLast != null) {
            Spacer(Modifier.height(AppTheme.spacing.spacing08))
            StandardButton(
                text = stringResource(Res.string.calendar_copy_last, dayName(date.dayOfWeek)),
                onClick = onCopyLast,
                modifier = Modifier.fillMaxWidth().testTag(CalendarTags.DAY_COPY_LAST),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Neutral,
            )
        }
        Spacer(Modifier.height(AppTheme.spacing.spacing20))
    }
}

/** The bottom "Add service" bar of the phone's month screen. */
@Composable
internal fun AddServiceBar(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    StandardButton(
        text = stringResource(Res.string.calendar_add_service),
        onClick = onAdd,
        modifier = modifier.fillMaxWidth().testTag(CalendarTags.DAY_ADD),
        icon = vectorResource(IconsRes.drawable.ic_add),
    )
}
