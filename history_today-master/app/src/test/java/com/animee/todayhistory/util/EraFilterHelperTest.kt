package com.animee.todayhistory.util

import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.util.EraFilterHelper.HistoryFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EraFilterHelperTest {

    @Test
    fun parseYear_handlesBceAndCommonDates() {
        assertEquals(-221, EraFilterHelper.parseYear("前221年3月1日"))
        assertEquals(1840, EraFilterHelper.parseYear("1840年6月28日"))
        assertEquals(1969, EraFilterHelper.parseYear("1969-07-20"))
        assertEquals(null, EraFilterHelper.parseYear("5月3日"))
        assertEquals(null, EraFilterHelper.parseYear("未知日期"))
    }

    @Test
    fun matchesEra_classifiesAncientEarlyModernAndContemporary() {
        assertTrue(EraFilterHelper.matchesEra("前221年", HistoryFilter.ANCIENT))
        assertTrue(EraFilterHelper.matchesEra("1644年4月25日", HistoryFilter.ANCIENT))
        assertFalse(EraFilterHelper.matchesEra("1840年", HistoryFilter.ANCIENT))

        assertTrue(EraFilterHelper.matchesEra("1840年6月28日", HistoryFilter.MODERN_EARLY))
        assertTrue(EraFilterHelper.matchesEra("1949年10月1日", HistoryFilter.MODERN_EARLY))
        assertFalse(EraFilterHelper.matchesEra("1950年", HistoryFilter.MODERN_EARLY))

        assertTrue(EraFilterHelper.matchesEra("1969年7月20日", HistoryFilter.CONTEMPORARY))
    }

    @Test
    fun filterList_filtersByEraFavoritesAndQuery() {
        val source = listOf(
            HistoryBean.ResultBean(date = "前221年", title = "秦始皇统一六国", e_id = "1"),
            HistoryBean.ResultBean(date = "1911年10月10日", title = "辛亥革命爆发", e_id = "2"),
            HistoryBean.ResultBean(date = "1969年7月20日", title = "阿波罗11号登月", e_id = "3")
        )
        val favs = listOf(source[2])

        assertEquals(1, EraFilterHelper.filterList(source, favs, HistoryFilter.ANCIENT, "").size)
        assertEquals(1, EraFilterHelper.filterList(source, favs, HistoryFilter.MODERN_EARLY, "").size)
        assertEquals(1, EraFilterHelper.filterList(source, favs, HistoryFilter.CONTEMPORARY, "").size)
        assertEquals("3", EraFilterHelper.filterList(source, favs, HistoryFilter.FAVORITES, "").single().e_id)
        assertEquals("3", EraFilterHelper.filterList(source, favs, HistoryFilter.ALL, "登月").single().e_id)
        assertEquals("2", EraFilterHelper.filterList(source, favs, HistoryFilter.ALL, "1911").single().e_id)
    }
}
