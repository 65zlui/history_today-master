package com.animee.todayhistory.util

/**
 * 二十四节气（寿星公式，支持 1900-2099 年）与公历/农历常见节日查询工具
 */
object SolarTermAndFestivalHelper {

    private val SOLAR_TERM_NAMES = arrayOf(
        "小寒", "大寒", "立春", "雨水", "惊蛰", "春分",
        "清明", "谷雨", "立夏", "小满", "芒种", "夏至",
        "小暑", "大暑", "立秋", "处暑", "白露", "秋分",
        "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"
    )

    // 20 世纪（1900-1999）与 21 世纪（2000-2099）寿星公式 C 值
    private val C_20TH = doubleArrayOf(
        6.11, 20.84, 4.6295, 19.4599, 6.3826, 21.4155,
        5.59, 20.888, 6.318, 21.86, 6.5, 22.20,
        7.928, 23.65, 8.35, 23.95, 8.44, 23.822,
        9.098, 24.218, 8.218, 23.08, 7.9, 22.60
    )

    private val C_21ST = doubleArrayOf(
        5.4055, 20.12, 3.87, 18.73, 5.63, 20.646,
        4.81, 20.1, 5.52, 21.04, 5.678, 21.37,
        7.108, 22.83, 7.5, 23.13, 7.646, 23.042,
        8.318, 23.438, 7.438, 22.36, 7.18, 21.94
    )

    private val SOLAR_FESTIVALS = mapOf(
        "1-1" to "元旦",
        "2-14" to "情人节",
        "3-8" to "妇女节",
        "3-12" to "植树节",
        "4-1" to "愚人节",
        "5-1" to "劳动节",
        "5-4" to "青年节",
        "6-1" to "儿童节",
        "7-1" to "建党节",
        "8-1" to "建军节",
        "9-10" to "教师节",
        "10-1" to "国庆节",
        "12-24" to "平安夜",
        "12-25" to "圣诞节"
    )

    private val LUNAR_FESTIVALS = listOf(
        "正月初一" to "春节",
        "正月十五" to "元宵节",
        "二月初二" to "龙抬头",
        "五月初五" to "端午节",
        "七月初七" to "七夕",
        "七月十五" to "中元节",
        "八月十五" to "中秋节",
        "九月初九" to "重阳节",
        "腊月初八" to "腊八节",
        "腊月廿三" to "小年",
        "腊月二十三" to "小年",
        "腊月三十" to "除夕"
    )

    /**
     * 获取指定公历日期的节气名（若当天不是节气则返回 null）
     */
    fun getSolarTerm(year: Int, month: Int, day: Int): String? {
        if (year !in 1900..2099 || month !in 1..12) return null
        val firstIndex = (month - 1) * 2
        val secondIndex = firstIndex + 1
        if (day == computeSolarTermDay(year, firstIndex)) return SOLAR_TERM_NAMES[firstIndex]
        if (day == computeSolarTermDay(year, secondIndex)) return SOLAR_TERM_NAMES[secondIndex]
        return null
    }

    /**
     * 获取指定公历日期的公历节日名（无则返回 null）
     */
    fun getSolarFestival(month: Int, day: Int): String? {
        return SOLAR_FESTIVALS["$month-$day"]
    }

    /**
     * 从老黄历接口返回的 yinli 字符串中提取传统农历节日（如 "丙午(马)年五月初五" -> "端午节"）
     */
    fun getLunarFestival(yinli: String?): String? {
        if (yinli.isNullOrBlank()) return null
        return LUNAR_FESTIVALS.firstOrNull { (key, _) -> yinli.contains(key) }?.second
    }

    /**
     * 综合获取当天所有节气/节日标签（按 农历传统节日 > 节气 > 公历节日 顺序去重）
     */
    fun getDayTags(year: Int, month: Int, day: Int, yinli: String? = null): List<String> {
        val result = LinkedHashSet<String>()
        getLunarFestival(yinli)?.let { result.add(it) }
        getSolarTerm(year, month, day)?.let { result.add(it) }
        getSolarFestival(month, day)?.let { result.add(it) }
        return result.toList()
    }

    /**
     * 月历格子上显示的简短标签（节气优先，其次公历节日）
     */
    fun getShortCalendarLabel(year: Int, month: Int, day: Int): String? {
        return getSolarTerm(year, month, day) ?: getSolarFestival(month, day)
    }

    private fun computeSolarTermDay(year: Int, termIndex: Int): Int {
        val y = year % 100
        val c = if (year >= 2000) C_21ST[termIndex] else C_20TH[termIndex]
        val leapOffset = when {
            year == 2000 && termIndex < 4 -> -1
            termIndex < 4 -> (y - 1) / 4
            else -> y / 4
        }
        return (y * 0.2422 + c).toInt() - leapOffset
    }
}
