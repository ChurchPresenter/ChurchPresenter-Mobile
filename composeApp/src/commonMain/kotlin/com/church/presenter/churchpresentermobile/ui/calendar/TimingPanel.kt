package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_at_end
import com.church.presenter.churchpresentermobile.strings.calendar_chip_after_prev
import com.church.presenter.churchpresentermobile.strings.calendar_chip_blank
import com.church.presenter.churchpresentermobile.strings.calendar_chip_cued
import com.church.presenter.churchpresentermobile.strings.calendar_chip_hold
import com.church.presenter.churchpresentermobile.strings.calendar_chip_hour
import com.church.presenter.churchpresentermobile.strings.calendar_chip_its_own
import com.church.presenter.churchpresentermobile.strings.calendar_chip_loop
import com.church.presenter.churchpresentermobile.strings.calendar_chip_minus_minutes
import com.church.presenter.churchpresentermobile.strings.calendar_chip_minutes
import com.church.presenter.churchpresentermobile.strings.calendar_chip_next_item
import com.church.presenter.churchpresentermobile.strings.calendar_chip_on_time
import com.church.presenter.churchpresentermobile.strings.calendar_chip_once
import com.church.presenter.churchpresentermobile.strings.calendar_repeats
import com.church.presenter.churchpresentermobile.strings.calendar_runs
import com.church.presenter.churchpresentermobile.strings.calendar_starts
import com.church.presenter.churchpresentermobile.strings.calendar_sum_after_prev
import com.church.presenter.churchpresentermobile.strings.calendar_sum_loops
import com.church.presenter.churchpresentermobile.strings.calendar_sum_own_length
import com.church.presenter.churchpresentermobile.strings.calendar_sum_plays
import com.church.presenter.churchpresentermobile.strings.calendar_sum_runs
import com.church.presenter.churchpresentermobile.strings.calendar_sum_starts_at
import com.church.presenter.churchpresentermobile.strings.calendar_sum_starts_cued
import com.church.presenter.churchpresentermobile.strings.calendar_sum_then_blank
import com.church.presenter.churchpresentermobile.strings.calendar_sum_then_hold
import com.church.presenter.churchpresentermobile.strings.calendar_sum_then_next
import com.church.presenter.churchpresentermobile.calendar.clockText
import com.church.presenter.churchpresentermobile.calendar.formatDuration
import com.church.presenter.churchpresentermobile.calendar.minutesOfDay
import com.church.presenter.churchpresentermobile.calendar.timeFromMinutes
import com.church.presenter.churchpresentermobile.model.RowEnd
import com.church.presenter.churchpresentermobile.model.RowTiming
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

private const val SECONDS_PER_MINUTE = 60
private val RUN_CHOICES_MINUTES = listOf(5, 15, 30, 60)
private val START_OFFSETS_MINUTES = listOf(15, 5)
private val REPEAT_CHOICES = listOf(2, 3)

/**
 * What the timing panel edits: the row's timing plus its planned length. Kept apart from
 * [RowTiming] because the panel's chips are relative to the service start (`−15`, `On time`) and
 * the stored form is a wall-clock time.
 */
data class TimingDraft(
    /** Minutes relative to the service start to start on its own, or null to wait to be cued. */
    val startOffsetMinutes: Int? = null,
    val followsPrevious: Boolean = false,
    /** Planned length in seconds, or null for the item's own length. */
    val runSeconds: Int? = null,
    val repeats: Int = 1,
    val atEnd: String = RowEnd.HOLD,
) {
    fun toTiming(serviceStart: String): RowTiming {
        val startMinutes = minutesOfDay(serviceStart)
        val startAt = if (startOffsetMinutes != null && startMinutes != null) {
            timeFromMinutes(startMinutes + startOffsetMinutes)
        } else {
            ""
        }
        return RowTiming(
            startAt = startAt,
            followsPrevious = followsPrevious && startAt.isEmpty(),
            repeats = repeats,
            atEnd = atEnd,
        )
    }

    companion object {
        fun of(timing: RowTiming, plannedSeconds: Int?, serviceStart: String): TimingDraft {
            val startMinutes = minutesOfDay(serviceStart)
            val rowMinutes = timing.startAt.takeIf { it.isNotEmpty() }?.let(::minutesOfDay)
            return TimingDraft(
                startOffsetMinutes =
                    if (rowMinutes != null && startMinutes != null) rowMinutes - startMinutes else null,
                followsPrevious = timing.followsPrevious,
                runSeconds = plannedSeconds,
                repeats = timing.repeats,
                atEnd = timing.atEnd,
            )
        }
    }
}

/** Starts · Runs · Repeats · At end, as chip rows, with the whole thing read back in one line. */
@Composable
internal fun TimingPanel(
    draft: TimingDraft,
    onChange: (TimingDraft) -> Unit,
    serviceStart: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StartsRow(draft, onChange, enabled)
        RunsRow(draft, onChange, enabled)
        RepeatsRow(draft, onChange, enabled)
        AtEndRow(draft, onChange, enabled)
        Text(
            text = timingSummary(draft, serviceStart),
            color = LocalAppColors.current.muted,
            fontSize = 12.sp,
        )
    }
}

/** When the row goes live: on a cue, after the row before it, or at a time of its own. */
@Composable
private fun StartsRow(draft: TimingDraft, onChange: (TimingDraft) -> Unit, enabled: Boolean) {
    TimingRow(stringResource(Res.string.calendar_starts)) {
        val cued = draft.startOffsetMinutes == null && !draft.followsPrevious
        FilterChip(
            label = stringResource(Res.string.calendar_chip_cued),
            selected = cued,
            onSelectedChange = { onChange(draft.copy(startOffsetMinutes = null, followsPrevious = false)) },
            modifier = Modifier.testTag(PickerTags.TIMING_CUED),
            enabled = enabled,
        )
        FilterChip(
            label = stringResource(Res.string.calendar_chip_after_prev),
            selected = draft.followsPrevious,
            onSelectedChange = { onChange(draft.copy(startOffsetMinutes = null, followsPrevious = true)) },
            modifier = Modifier.testTag(PickerTags.TIMING_AFTER_PREVIOUS),
            enabled = enabled,
        )
        START_OFFSETS_MINUTES.forEach { minutes ->
            FilterChip(
                label = stringResource(Res.string.calendar_chip_minus_minutes, minutes),
                selected = draft.startOffsetMinutes == -minutes,
                onSelectedChange = { onChange(draft.copy(startOffsetMinutes = -minutes, followsPrevious = false)) },
                modifier = Modifier.testTag(PickerTags.timingEarly(minutes)),
                enabled = enabled,
            )
        }
        FilterChip(
            label = stringResource(Res.string.calendar_chip_on_time),
            selected = draft.startOffsetMinutes == 0,
            onSelectedChange = { onChange(draft.copy(startOffsetMinutes = 0, followsPrevious = false)) },
            modifier = Modifier.testTag(PickerTags.TIMING_ON_TIME),
            enabled = enabled,
        )
    }
}

/** How long it runs: the item's own length, or one the operator picked. */
@Composable
private fun RunsRow(draft: TimingDraft, onChange: (TimingDraft) -> Unit, enabled: Boolean) {
    TimingRow(stringResource(Res.string.calendar_runs)) {
        FilterChip(
            label = stringResource(Res.string.calendar_chip_its_own),
            selected = draft.runSeconds == null,
            onSelectedChange = { onChange(draft.copy(runSeconds = null)) },
            modifier = Modifier.testTag(PickerTags.TIMING_OWN_LENGTH),
            enabled = enabled,
        )
        RUN_CHOICES_MINUTES.forEach { minutes ->
            val label = if (minutes == SECONDS_PER_MINUTE) {
                stringResource(Res.string.calendar_chip_hour)
            } else {
                stringResource(Res.string.calendar_chip_minutes, minutes)
            }
            FilterChip(
                label = label,
                selected = draft.runSeconds == minutes * SECONDS_PER_MINUTE,
                onSelectedChange = { onChange(draft.copy(runSeconds = minutes * SECONDS_PER_MINUTE)) },
                modifier = Modifier.testTag(PickerTags.timingRuns(minutes)),
                enabled = enabled,
            )
        }
    }
}

/** How many times over: once, in a loop, or a counted number. */
@Composable
private fun RepeatsRow(draft: TimingDraft, onChange: (TimingDraft) -> Unit, enabled: Boolean) {
    TimingRow(stringResource(Res.string.calendar_repeats)) {
        FilterChip(
            label = stringResource(Res.string.calendar_chip_once),
            selected = draft.repeats == 1,
            onSelectedChange = { onChange(draft.copy(repeats = 1)) },
            modifier = Modifier.testTag(PickerTags.TIMING_ONCE),
            enabled = enabled,
        )
        FilterChip(
            label = stringResource(Res.string.calendar_chip_loop),
            selected = draft.repeats == 0,
            onSelectedChange = { onChange(draft.copy(repeats = 0)) },
            modifier = Modifier.testTag(PickerTags.TIMING_LOOP),
            enabled = enabled,
        )
        REPEAT_CHOICES.forEach { n ->
            FilterChip(
                label = n.toString(),
                selected = draft.repeats == n,
                onSelectedChange = { onChange(draft.copy(repeats = n)) },
                modifier = Modifier.testTag(PickerTags.timingRepeats(n)),
                enabled = enabled,
            )
        }
    }
}

/** What the screen does when it finishes. */
@Composable
private fun AtEndRow(draft: TimingDraft, onChange: (TimingDraft) -> Unit, enabled: Boolean) {
    TimingRow(stringResource(Res.string.calendar_at_end)) {
        FilterChip(
            label = stringResource(Res.string.calendar_chip_hold),
            selected = draft.atEnd == RowEnd.HOLD,
            onSelectedChange = { onChange(draft.copy(atEnd = RowEnd.HOLD)) },
            modifier = Modifier.testTag(PickerTags.TIMING_HOLD),
            enabled = enabled,
        )
        FilterChip(
            label = stringResource(Res.string.calendar_chip_next_item),
            selected = draft.atEnd == RowEnd.NEXT,
            onSelectedChange = { onChange(draft.copy(atEnd = RowEnd.NEXT)) },
            modifier = Modifier.testTag(PickerTags.TIMING_NEXT),
            enabled = enabled,
        )
        FilterChip(
            label = stringResource(Res.string.calendar_chip_blank),
            selected = draft.atEnd == RowEnd.BLANK,
            onSelectedChange = { onChange(draft.copy(atEnd = RowEnd.BLANK)) },
            modifier = Modifier.testTag(PickerTags.TIMING_BLANK),
            enabled = enabled,
        )
    }
}

@Composable
private fun TimingRow(label: String, chips: @Composable () -> Unit) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label.uppercase(),
            color = colors.muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.06.em,
            modifier = Modifier.width(56.dp),
        )
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) { chips() }
    }
}

/** `Starts when cued · uses the item’s own length · then holds`. */
@Composable
internal fun timingSummary(draft: TimingDraft, serviceStart: String): String {
    val starts = when {
        draft.startOffsetMinutes != null -> {
            val startMinutes = minutesOfDay(serviceStart)
            val at = if (startMinutes != null) {
                clockText(timeFromMinutes(startMinutes + draft.startOffsetMinutes))
            } else {
                ""
            }
            stringResource(Res.string.calendar_sum_starts_at, at)
        }
        draft.followsPrevious -> stringResource(Res.string.calendar_sum_after_prev)
        else -> stringResource(Res.string.calendar_sum_starts_cued)
    }
    val length = when {
        draft.repeats == 0 -> stringResource(Res.string.calendar_sum_loops)
        draft.repeats > 1 -> stringResource(Res.string.calendar_sum_plays, draft.repeats)
        draft.runSeconds != null -> stringResource(Res.string.calendar_sum_runs, formatDuration(draft.runSeconds))
        else -> stringResource(Res.string.calendar_sum_own_length)
    }
    val then = stringResource(
        when (draft.atEnd) {
            RowEnd.NEXT -> Res.string.calendar_sum_then_next
            RowEnd.BLANK -> Res.string.calendar_sum_then_blank
            else -> Res.string.calendar_sum_then_hold
        },
    )
    return "$starts · $length · $then"
}
