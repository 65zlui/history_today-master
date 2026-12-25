package com.animee.todayhistory

import org.junit.Assert.assertEquals
import org.junit.Test

class MainModelTest {

    @Test
    fun shiftDay_rollsOverMonthAndYearProperly() {
        MainModel.updateTime(2026, 11, 31) // 2026-12-31
        val next = MainModel.shiftDay(1)
        assertEquals(Triple(2027, 1, 1), next)
        assertEquals("2027-01-01", MainModel.getLaohuangliDate())
        assertEquals("1/1", MainModel.getHistoryDate())

        val prev = MainModel.shiftDay(-1)
        assertEquals(Triple(2026, 12, 31), prev)
        assertEquals("2026-12-31", MainModel.getLaohuangliDate())
        assertEquals("12/31", MainModel.getHistoryDate())
    }
}
