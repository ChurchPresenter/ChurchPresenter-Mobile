package com.church.presenter.churchpresentermobile.composables.date

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarTest {

    @Test
    fun monthsShiftAcrossTheYear() {
        assertEquals(LocalDate(2026, Month.DECEMBER, 1), firstOfMonth(LocalDate(2026, Month.DECEMBER, 13)))
        assertEquals(LocalDate(2027, Month.JANUARY, 1), shiftMonth(LocalDate(2026, Month.DECEMBER, 31), 1))
        assertEquals(LocalDate(2025, Month.NOVEMBER, 1), shiftMonth(LocalDate(2026, Month.JANUARY, 15), -2))
    }

    @Test
    fun februaryKnowsLeapYears() {
        assertEquals(28, daysInMonth(LocalDate(2026, Month.FEBRUARY, 1)))
        assertEquals(29, daysInMonth(LocalDate(2028, Month.FEBRUARY, 10)))
        assertEquals(31, daysInMonth(LocalDate(2026, Month.DECEMBER, 1)))
    }

    @Test
    fun theGridStartsOnTheLocalesFirstDayAndIsWholeWeeks() {
        // 1 December 2026 is a Tuesday.
        val mondayFirst = monthGrid(LocalDate(2026, Month.DECEMBER, 5), DayOfWeek.MONDAY)
        assertNull(mondayFirst[0])
        assertEquals(LocalDate(2026, Month.DECEMBER, 1), mondayFirst[1])
        assertEquals(0, mondayFirst.size % 7)
        assertEquals(31, mondayFirst.count { it != null })
        val sundayFirst = monthGrid(LocalDate(2026, Month.DECEMBER, 5), DayOfWeek.SUNDAY)
        assertEquals(LocalDate(2026, Month.DECEMBER, 1), sundayFirst[2])
        assertEquals(LocalDate(2026, Month.DECEMBER, 31), sundayFirst.last { it != null })
        assertEquals(0, sundayFirst.size % 7)
    }

    @Test
    fun aMonthStartingOnTheFirstDayHasNoBlankLead() {
        // 1 February 2027 is a Monday.
        assertEquals(
            LocalDate(2027, Month.FEBRUARY, 1),
            monthGrid(LocalDate(2027, Month.FEBRUARY, 1), DayOfWeek.MONDAY)[0],
        )
    }

    @Test
    fun weekdayHeadersRotateToTheFirstDay() {
        val names = listOf("M", "T", "W", "T", "F", "S", "S")
        assertEquals(names, weekdayHeaders(names, DayOfWeek.MONDAY))
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), weekdayHeaders(names, DayOfWeek.SUNDAY))
    }

    @Test
    fun onlyDaysInTheRangeCanBePicked() {
        val range = LocalDate(2026, Month.DECEMBER, 1)..LocalDate(2026, Month.DECEMBER, 31)
        assertTrue(pickable(LocalDate(2026, Month.DECEMBER, 25), range))
        assertFalse(pickable(LocalDate(2027, Month.JANUARY, 1), range))
        assertTrue(pickable(LocalDate(1900, Month.JANUARY, 1), null))
    }

    @Test
    fun theYearListFollowsTheRangeOrSpansACentury() {
        val range = LocalDate(2024, Month.MARCH, 1)..LocalDate(2027, Month.MAY, 1)
        assertEquals(2024..2027, yearChoices(2026, range))
        assertEquals(1976..2076, yearChoices(2026, null))
    }
}
