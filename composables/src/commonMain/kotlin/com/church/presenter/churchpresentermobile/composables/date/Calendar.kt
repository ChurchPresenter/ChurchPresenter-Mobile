package com.church.presenter.churchpresentermobile.composables.date

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val DAYS_IN_WEEK = 7

/** The first day of [date]'s month. */
internal fun firstOfMonth(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

/** The first day of the month [months] after (or before, when negative) [month]'s. */
internal fun shiftMonth(month: LocalDate, months: Int): LocalDate =
    firstOfMonth(month).plus(DatePeriod(months = months))

/** How many days [month]'s month has. */
internal fun daysInMonth(month: LocalDate): Int = shiftMonth(month, 1).minus(DatePeriod(days = 1)).day

/**
 * The month's grid, a week a row starting on [firstDay]: null for the blank cells before
 * the first and after the last day, so the list is a whole number of weeks.
 */
internal fun monthGrid(month: LocalDate, firstDay: DayOfWeek): List<LocalDate?> {
    val first = firstOfMonth(month)
    val lead = (first.dayOfWeek.isoDayNumber - firstDay.isoDayNumber + DAYS_IN_WEEK) % DAYS_IN_WEEK
    val days = (1..daysInMonth(month)).map { LocalDate(first.year, first.month, it) }
    val cells = List<LocalDate?>(lead) { null } + days
    val trail = (DAYS_IN_WEEK - cells.size % DAYS_IN_WEEK) % DAYS_IN_WEEK
    return cells + List(trail) { null }
}

/** The seven weekday names from [firstDay], given [mondayFirst] names Monday first. */
internal fun weekdayHeaders(mondayFirst: List<String>, firstDay: DayOfWeek): List<String> =
    List(DAYS_IN_WEEK) { mondayFirst[(firstDay.isoDayNumber - 1 + it) % DAYS_IN_WEEK] }

/** Whether [date] can be picked: inside [range], or anything when there is none. */
internal fun pickable(date: LocalDate, range: ClosedRange<LocalDate>?): Boolean = range == null || date in range
