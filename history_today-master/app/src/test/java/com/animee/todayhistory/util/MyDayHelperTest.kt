package com.animee.todayhistory.util

import com.animee.todayhistory.bean.HistoryBean
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class MyDayHelperTest {

    private fun cal(year: Int, month: Int, day: Int): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
        }
    }

    @Test
    fun daysSince_handlesPastTodayAndFuture() {
        val today = cal(2026, 12, 21)
        assertEquals(0L, MyDayHelper.daysSince(2026, 12, 21, today))
        assertEquals(10L, MyDayHelper.daysSince(2026, 12, 11, today))
        assertEquals(-10L, MyDayHelper.daysSince(2026, 12, 31, today))
    }

    @Test
    fun daysUntilNextAnniversary_handlesSameDayAndLeapYear() {
        val today = cal(2026, 12, 21)
        assertEquals(0L, MyDayHelper.daysUntilNextAnniversary(12, 21, today))
        assertEquals(10L, MyDayHelper.daysUntilNextAnniversary(12, 31, today))

        // 2026 年非闰年，2 月 29 日按 2 月 28 日计算
        val beforeFebEnd = cal(2026, 2, 20)
        assertEquals(8L, MyDayHelper.daysUntilNextAnniversary(2, 29, beforeFebEnd))
    }

    @Test
    fun fullYearsPassed_calculatesExactYears() {
        val today = cal(2026, 12, 21)
        assertEquals(26, MyDayHelper.fullYearsPassed(2000, 12, 21, today))
        assertEquals(25, MyDayHelper.fullYearsPassed(2000, 12, 22, today))
        assertEquals(0, MyDayHelper.fullYearsPassed(2030, 1, 1, today))
    }

    @Test
    fun splitBySameYear_separatesMatchingYear() {
        val list = listOf(
            HistoryBean.ResultBean(date = "1999年12月21日", title = "A", e_id = "1"),
            HistoryBean.ResultBean(date = "2000年12月21日", title = "B", e_id = "2"),
            HistoryBean.ResultBean(date = "2005年12月21日", title = "C", e_id = "3")
        )
        val (same, others) = MyDayHelper.splitBySameYear(list, 2000)
        assertEquals(1, same.size)
        assertEquals("2", same.first().e_id)
        assertEquals(2, others.size)
    }
}
