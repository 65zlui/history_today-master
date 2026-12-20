package com.animee.todayhistory.util

import com.animee.todayhistory.bean.LaoHuangliHoursBean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShichenHelperTest {

    @Test
    fun parseDisplay_mapsStandardRanges() {
        val wu = ShichenHelper.parseDisplay("11-13")
        assertEquals("午时", wu.name)
        assertEquals("11:00-13:00", wu.timeRange)
        assertEquals(11, wu.startHour)
        assertEquals(13, wu.endHour)

        val ziMorning = ShichenHelper.parseDisplay("0-1")
        assertEquals("子时", ziMorning.name)
        assertEquals("00:00-01:00", ziMorning.timeRange)

        val ziNight = ShichenHelper.parseDisplay("23-24")
        assertEquals("子时", ziNight.name)
        assertEquals("23:00-24:00", ziNight.timeRange)
    }

    @Test
    fun matchesHour_handlesNormalAndMidnightRanges() {
        val wu = LaoHuangliHoursBean.ResultBean(hours = "11-13")
        assertTrue(ShichenHelper.matchesHour(wu, 11))
        assertTrue(ShichenHelper.matchesHour(wu, 12))
        assertFalse(ShichenHelper.matchesHour(wu, 13))

        val crossMidnight = LaoHuangliHoursBean.ResultBean(hours = "23-1")
        assertTrue(ShichenHelper.matchesHour(crossMidnight, 23))
        assertTrue(ShichenHelper.matchesHour(crossMidnight, 0))
        assertFalse(ShichenHelper.matchesHour(crossMidnight, 1))
    }

    @Test
    fun findCurrentShichenIndex_returnsMatchingItem() {
        val list = listOf(
            LaoHuangliHoursBean.ResultBean(hours = "0-1"),
            LaoHuangliHoursBean.ResultBean(hours = "1-3"),
            LaoHuangliHoursBean.ResultBean(hours = "11-13"),
            LaoHuangliHoursBean.ResultBean(hours = "23-24")
        )
        assertEquals(0, ShichenHelper.findCurrentShichenIndex(list, 0))
        assertEquals(2, ShichenHelper.findCurrentShichenIndex(list, 12))
        assertEquals(3, ShichenHelper.findCurrentShichenIndex(list, 23))
        assertEquals(-1, ShichenHelper.findCurrentShichenIndex(list, 8))
    }
}
