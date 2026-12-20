package com.animee.todayhistory.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarGridHelperTest {

    @Test
    fun buildMonthCells_alwaysReturns42CellsAndHandlesLeapYear() {
        val feb2024 = CalendarGridHelper.buildMonthCells(2024, 2)
        assertEquals(42, feb2024.size)
        val currentMonthDays = feb2024.filter { it.isCurrentMonth }
        assertEquals(29, currentMonthDays.size)
        assertEquals(1, currentMonthDays.first().day)
        assertEquals(29, currentMonthDays.last().day)
    }

    @Test
    fun buildMonthCells_december2026StartsOnTuesday() {
        // 2026-12-01 是星期二，周日=0、周一=1 应为上月 11月29日、30日
        val dec2026 = CalendarGridHelper.buildMonthCells(2026, 12)
        assertEquals(42, dec2026.size)
        assertFalse(dec2026[0].isCurrentMonth)
        assertEquals(29, dec2026[0].day)
        assertEquals(11, dec2026[0].month)

        assertFalse(dec2026[1].isCurrentMonth)
        assertEquals(30, dec2026[1].day)

        assertTrue(dec2026[2].isCurrentMonth)
        assertEquals(1, dec2026[2].day)
        assertEquals(12, dec2026[2].month)
    }
}
