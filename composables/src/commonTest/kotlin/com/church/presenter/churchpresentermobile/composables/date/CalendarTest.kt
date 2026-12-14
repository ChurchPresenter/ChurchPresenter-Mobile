package com.church.presenter.churchpresentermobile.composables.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalendarTest {

    @Test
    fun aDayRoundTripsThroughMaterialsMillis() {
        listOf(
            LocalDate(2026, Month.DECEMBER, 13),
            LocalDate(1900, Month.JANUARY, 1),
            LocalDate(2028, Month.FEBRUARY, 29),
        ).forEach { assertEquals(it, pickerDate(pickerMillis(it))) }
        assertEquals(0L, pickerMillis(LocalDate(1970, Month.JANUARY, 1)))
    }

    @Test
    fun onlyDaysInTheRangeCanBePicked() {
        val range = LocalDate(2026, Month.DECEMBER, 1)..LocalDate(2026, Month.DECEMBER, 31)
        assertTrue(pickable(LocalDate(2026, Month.DECEMBER, 25), range))
        assertFalse(pickable(LocalDate(2027, Month.JANUARY, 1), range))
        assertTrue(pickable(LocalDate(1900, Month.JANUARY, 1), null))
    }
}
