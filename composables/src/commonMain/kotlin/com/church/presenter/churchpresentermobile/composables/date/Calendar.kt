package com.church.presenter.churchpresentermobile.composables.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** [date] as Material's date picker holds it: UTC midnight, in milliseconds. */
internal fun pickerMillis(date: LocalDate): Long = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

/** The day Material's date picker means by [millis], UTC midnight. */
internal fun pickerDate(millis: Long): LocalDate =
    Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date

/** Whether [date] can be picked: inside [range], or any day with none. */
internal fun pickable(date: LocalDate, range: ClosedRange<LocalDate>?): Boolean = range == null || date in range
