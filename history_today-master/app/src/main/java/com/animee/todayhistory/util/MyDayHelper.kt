package com.animee.todayhistory.util

import com.animee.todayhistory.bean.HistoryBean
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * 「我的那一天」天数计算、纪念日倒计时与同年事件匹配工具
 */
object MyDayHelper {

    /**
     * 计算目标日期相对于今天的整天数差：
     * - 正数：目标日期在过去（距今已过 N 天）
     * - 0：就是今天
     * - 负数：目标日期在未来（还有 |N| 天）
     */
    fun daysSince(
        year: Int,
        month: Int,
        day: Int,
        today: Calendar = Calendar.getInstance()
    ): Long {
        val targetStart = startOfDayMillis(year, month, day)
        val todayStart = startOfDayMillis(
            today.get(Calendar.YEAR),
            today.get(Calendar.MONTH) + 1,
            today.get(Calendar.DAY_OF_MONTH)
        )
        return TimeUnit.MILLISECONDS.toDays(todayStart - targetStart)
    }

    /**
     * 计算距离下一次同月同日（生日/纪念日）还有多少天（0 表示就是今天）
     * 闰年 2 月 29 日在平年按 2 月 28 日计算
     */
    fun daysUntilNextAnniversary(
        month: Int,
        day: Int,
        today: Calendar = Calendar.getInstance()
    ): Long {
        val curYear = today.get(Calendar.YEAR)
        val curMonth = today.get(Calendar.MONTH) + 1
        val curDay = today.get(Calendar.DAY_OF_MONTH)
        val todayStart = startOfDayMillis(curYear, curMonth, curDay)

        val candidateThisYear = safeDateMillis(curYear, month, day)
        val nextMillis = if (candidateThisYear >= todayStart) {
            candidateThisYear
        } else {
            safeDateMillis(curYear + 1, month, day)
        }
        return TimeUnit.MILLISECONDS.toDays(nextMillis - todayStart)
    }

    /**
     * 计算满多少周年（过去日期），若不满 1 年或为未来日期返回 0
     */
    fun fullYearsPassed(
        year: Int,
        month: Int,
        day: Int,
        today: Calendar = Calendar.getInstance()
    ): Int {
        val curYear = today.get(Calendar.YEAR)
        val curMonth = today.get(Calendar.MONTH) + 1
        val curDay = today.get(Calendar.DAY_OF_MONTH)
        var years = curYear - year
        if (curMonth < month || (curMonth == month && curDay < day)) {
            years--
        }
        return years.coerceAtLeast(0)
    }

    fun formatDaysCount(days: Long): String {
        return NumberFormat.getIntegerInstance(Locale.CHINA).format(abs(days))
    }

    fun getWeekLabel(year: Int, month: Int, day: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
        }
        val weeks = arrayOf("星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六")
        return weeks[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    }

    /**
     * 将同月同日的历史事件拆分为 (同年今日事件, 其他年份事件)
     */
    fun splitBySameYear(
        events: List<HistoryBean.ResultBean>,
        targetYear: Int
    ): Pair<List<HistoryBean.ResultBean>, List<HistoryBean.ResultBean>> {
        val sameYear = mutableListOf<HistoryBean.ResultBean>()
        val others = mutableListOf<HistoryBean.ResultBean>()
        for (item in events) {
            if (EraFilterHelper.parseYear(item.date) == targetYear) {
                sameYear.add(item)
            } else {
                others.add(item)
            }
        }
        return sameYear to others
    }

    private fun startOfDayMillis(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return cal.timeInMillis
    }

    private fun safeDateMillis(year: Int, month: Int, day: Int): Long {
        val temp = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = temp.getActualMaximum(Calendar.DAY_OF_MONTH)
        val clampedDay = day.coerceIn(1, maxDay)
        temp.set(Calendar.DAY_OF_MONTH, clampedDay)
        return temp.timeInMillis
    }
}
