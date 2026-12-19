package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.calendar.clockText
import com.church.presenter.churchpresentermobile.calendar.formatDuration
import com.church.presenter.churchpresentermobile.model.RowEnd
import com.church.presenter.churchpresentermobile.model.RowTiming
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_chip_after_prev
import com.church.presenter.churchpresentermobile.strings.calendar_chip_blank
import com.church.presenter.churchpresentermobile.strings.calendar_chip_loop
import com.church.presenter.churchpresentermobile.strings.calendar_chip_minus_minutes
import com.church.presenter.churchpresentermobile.strings.calendar_chip_next_item
import com.church.presenter.churchpresentermobile.strings.calendar_chip_on_time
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
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The words a row's timing is summed up in: the chips on a run-of-show row, and the
 * one-line summary at the top of its timing panel.
 */
@OptIn(ExperimentalTestApi::class)
class TimingWordsTest {

    private fun words(resource: StringResource, vararg args: Any) = runBlocking { getString(resource, *args) }

    /** What [block] returns once composed, for a composable that returns words rather than drawing them. */
    private fun <T> composed(block: @Composable () -> T): T {
        val seen = mutableListOf<T>()
        runComposeUiTest {
            showScreen { seen += block() }
            waitForIdle()
        }
        return seen.last()
    }

    private fun badges(timing: RowTiming) = composed { timingBadges(timing, SERVICE_START) }

    private fun summary(draft: TimingDraft, start: String = SERVICE_START) = composed { timingSummary(draft, start) }

    @Test
    fun aRowCuedByHandHasNoChips() {
        assertEquals(emptyList(), badges(RowTiming()))
    }

    @Test
    fun repeatsAndTheEndEachGetAChip() {
        assertEquals(listOf(words(Res.string.calendar_chip_loop)), badges(RowTiming(repeats = 0)))
        val next = words(Res.string.calendar_chip_next_item)
        assertEquals(listOf("3x", next), badges(RowTiming(repeats = 3, atEnd = RowEnd.NEXT)))
        assertEquals(listOf(words(Res.string.calendar_chip_blank)), badges(RowTiming(atEnd = RowEnd.BLANK)))
    }

    @Test
    fun aStartIsShownAgainstTheServicesOwn() {
        assertEquals(listOf(words(Res.string.calendar_chip_minus_minutes, 15)), badges(RowTiming(startAt = "10:15")))
        assertEquals(listOf(words(Res.string.calendar_chip_on_time)), badges(RowTiming(startAt = SERVICE_START)))
        assertEquals(listOf(clockText("11:05")), badges(RowTiming(startAt = "11:05")), "after the start: the time")
        assertEquals(listOf(words(Res.string.calendar_chip_after_prev)), badges(RowTiming(followsPrevious = true)))
    }

    @Test
    fun theSummarySaysWhenItStartsHowLongItRunsAndWhatComesAfter() {
        val cued = words(Res.string.calendar_sum_starts_cued)
        val hold = words(Res.string.calendar_sum_then_hold)
        assertEquals("$cued · ${words(Res.string.calendar_sum_own_length)} · $hold", summary(TimingDraft()))
        assertEquals(
            "${words(Res.string.calendar_sum_starts_at, clockText("10:20"))} · " +
                "${words(Res.string.calendar_sum_loops)} · ${words(Res.string.calendar_sum_then_next)}",
            summary(TimingDraft(startOffsetMinutes = -10, repeats = 0, atEnd = RowEnd.NEXT)),
        )
        assertEquals(
            "${words(Res.string.calendar_sum_after_prev)} · " +
                "${words(Res.string.calendar_sum_plays, 2)} · ${words(Res.string.calendar_sum_then_blank)}",
            summary(TimingDraft(followsPrevious = true, repeats = 2, atEnd = RowEnd.BLANK)),
        )
        assertEquals(
            "$cued · ${words(Res.string.calendar_sum_runs, formatDuration(90))} · $hold",
            summary(TimingDraft(runSeconds = 90)),
        )
    }

    @Test
    fun withNoServiceStartAnOffsetHasNoClockTime() {
        assertEquals(
            "${words(Res.string.calendar_sum_starts_at, "")} · ${words(Res.string.calendar_sum_own_length)} · " +
                words(Res.string.calendar_sum_then_hold),
            summary(TimingDraft(startOffsetMinutes = 5), start = ""),
        )
    }

    private companion object {
        const val SERVICE_START = "10:30"
    }
}
