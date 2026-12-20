package com.animee.todayhistory.util

import com.animee.todayhistory.bean.LaoHuangliHoursBean
import java.util.Calendar

/**
 * 解析并匹配十二时辰的工具类
 */
object ShichenHelper {

    data class ShichenDisplay(
        val name: String,
        val timeRange: String,
        val startHour: Int,
        val endHour: Int
    )

    private val SHICHEN_BY_START_HOUR = mapOf(
        0 to Pair("子时", "00:00-01:00"),
        1 to Pair("丑时", "01:00-03:00"),
        3 to Pair("寅时", "03:00-05:00"),
        5 to Pair("卯时", "05:00-07:00"),
        7 to Pair("辰时", "07:00-09:00"),
        9 to Pair("巳时", "09:00-11:00"),
        11 to Pair("午时", "11:00-13:00"),
        13 to Pair("未时", "13:00-15:00"),
        15 to Pair("申时", "15:00-17:00"),
        17 to Pair("酉时", "17:00-19:00"),
        19 to Pair("戌时", "19:00-21:00"),
        21 to Pair("亥时", "21:00-23:00"),
        23 to Pair("子时", "23:00-24:00")
    )

    fun parseDisplay(rawHours: String?): ShichenDisplay {
        val text = rawHours?.trim().orEmpty()
        val match = Regex("""(\d{1,2})\s*[-~～]\s*(\d{1,2})""").find(text)
        if (match != null) {
            val start = match.groupValues[1].toIntOrNull() ?: -1
            val end = match.groupValues[2].toIntOrNull() ?: -1
            val mapped = SHICHEN_BY_START_HOUR[start]
            val name = mapped?.first ?: text
            val range = if (mapped != null) {
                mapped.second
            } else {
                String.format("%02d:00-%02d:00", start.coerceIn(0, 23), end.coerceIn(0, 24))
            }
            return ShichenDisplay(name, range, start, end)
        }
        return ShichenDisplay(
            name = if (text.isNotEmpty()) text else "时辰",
            timeRange = "",
            startHour = -1,
            endHour = -1
        )
    }

    /**
     * 判断某个时辰数据是否包含指定小时（0..23）
     */
    fun matchesHour(bean: LaoHuangliHoursBean.ResultBean, hourOfDay: Int): Boolean {
        val parsed = parseDisplay(bean.hours)
        val start = parsed.startHour
        val end = parsed.endHour
        if (start < 0 || end < 0) return false

        return if (start < end) {
            hourOfDay in start until end
        } else {
            // 兼容跨午夜区间，如 23-1 或 23-0
            hourOfDay >= start || hourOfDay < end
        }
    }

    /**
     * 在列表中查找当前小时对应的时辰索引，找不到返回 -1
     */
    fun findCurrentShichenIndex(
        list: List<LaoHuangliHoursBean.ResultBean>,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Int {
        return list.indexOfFirst { matchesHour(it, hourOfDay) }
    }

    /**
     * 判断日期字符串（如 2026-12-21 或 2026-1-5）是否为今天
     */
    fun isTodayDate(dateStr: String?): Boolean {
        if (dateStr.isNullOrBlank()) return false
        val parts = dateStr.split("-")
        if (parts.size < 3) return false
        val y = parts[0].toIntOrNull() ?: return false
        val m = parts[1].toIntOrNull() ?: return false
        val d = parts[2].toIntOrNull() ?: return false
        val cal = Calendar.getInstance()
        return y == cal.get(Calendar.YEAR) &&
            m == cal.get(Calendar.MONTH) + 1 &&
            d == cal.get(Calendar.DAY_OF_MONTH)
    }
}
