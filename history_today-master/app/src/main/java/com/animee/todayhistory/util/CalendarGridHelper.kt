package com.animee.todayhistory.util

import java.util.Calendar

/**
 * 月历 7x6 网格数据计算工具（周日为一周首日）
 */
object CalendarGridHelper {

    data class DayCell(
        val year: Int,
        val month: Int, // 1..12
        val day: Int,   // 1..31
        val isCurrentMonth: Boolean
    )

    /**
     * 生成指定年月的 42 格（6行x7列）月历数据
     * @param year 公历年
     * @param month 公历月（1..12）
     */
    fun buildMonthCells(year: Int, month: Int): List<DayCell> {
        val cells = ArrayList<DayCell>(42)

        val firstDayCal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        val firstDayOfWeek = firstDayCal.get(Calendar.DAY_OF_WEEK) // 1=周日 .. 7=周六
        val leadingEmptyCount = firstDayOfWeek - Calendar.SUNDAY
        val daysInCurrentMonth = firstDayCal.getActualMaximum(Calendar.DAY_OF_MONTH)

        // 上个月补齐
        if (leadingEmptyCount > 0) {
            val prevCal = (firstDayCal.clone() as Calendar).apply {
                add(Calendar.MONTH, -1)
            }
            val prevYear = prevCal.get(Calendar.YEAR)
            val prevMonth = prevCal.get(Calendar.MONTH) + 1
            val prevMonthDays = prevCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val startDay = prevMonthDays - leadingEmptyCount + 1
            for (d in startDay..prevMonthDays) {
                cells.add(DayCell(prevYear, prevMonth, d, isCurrentMonth = false))
            }
        }

        // 当月天数
        for (d in 1..daysInCurrentMonth) {
            cells.add(DayCell(year, month, d, isCurrentMonth = true))
        }

        // 下个月补齐至 42 格
        val nextCal = (firstDayCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        val nextYear = nextCal.get(Calendar.YEAR)
        val nextMonth = nextCal.get(Calendar.MONTH) + 1
        var nextDay = 1
        while (cells.size < 42) {
            cells.add(DayCell(nextYear, nextMonth, nextDay, isCurrentMonth = false))
            nextDay++
        }

        return cells
    }
}
