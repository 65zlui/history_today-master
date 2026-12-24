package com.animee.todayhistory.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolarTermAndFestivalHelperTest {

    @Test
    fun getSolarTerm_returnsKnown2026Terms() {
        assertEquals("清明", SolarTermAndFestivalHelper.getSolarTerm(2026, 4, 5))
        assertEquals("冬至", SolarTermAndFestivalHelper.getSolarTerm(2026, 12, 22))
        assertEquals(null, SolarTermAndFestivalHelper.getSolarTerm(2026, 12, 24))
        // 闰年 2 月节气（2024 立春 2月4日、2000 世纪闰年立春 2月4日）
        assertEquals("立春", SolarTermAndFestivalHelper.getSolarTerm(2024, 2, 4))
        assertEquals("雨水", SolarTermAndFestivalHelper.getSolarTerm(2024, 2, 19))
        assertEquals("小寒", SolarTermAndFestivalHelper.getSolarTerm(2000, 1, 6))
        assertEquals("立春", SolarTermAndFestivalHelper.getSolarTerm(2000, 2, 4))
    }

    @Test
    fun getSolarAndLunarFestivals_matchCorrectly() {
        assertEquals("平安夜", SolarTermAndFestivalHelper.getSolarFestival(12, 24))
        assertEquals("国庆节", SolarTermAndFestivalHelper.getSolarFestival(10, 1))
        assertEquals("端午节", SolarTermAndFestivalHelper.getLunarFestival("丙午(马)年五月初五"))
        assertEquals("中秋节", SolarTermAndFestivalHelper.getLunarFestival("丙午(马)年八月十五"))
    }

    @Test
    fun getDayTags_combinesAndOrdersTags() {
        val tags = SolarTermAndFestivalHelper.getDayTags(2026, 12, 22, "丙午(马)年冬月十四")
        assertEquals(listOf("冬至"), tags)

        val eveTags = SolarTermAndFestivalHelper.getDayTags(2026, 12, 24, "丙午(马)年冬月十六")
        assertEquals(listOf("平安夜"), eveTags)

        val combined = SolarTermAndFestivalHelper.getDayTags(2026, 12, 22, "丙午(马)年腊月初八")
        assertEquals(listOf("腊八节", "冬至"), combined)
    }

    @Test
    fun dailyPoetry_isDeterministicAndNonEmpty() {
        val q1 = DailyPoetryHelper.quoteForDate(12, 24)
        val q2 = DailyPoetryHelper.quoteForDate(12, 24)
        assertEquals(q1, q2)
        assertTrue(q1.text.isNotBlank())
        assertTrue(q1.source.isNotBlank())
    }
}
