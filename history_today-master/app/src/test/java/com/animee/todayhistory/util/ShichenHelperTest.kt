package com.animee.todayhistory.util

import com.animee.todayhistory.bean.LaoHuangliHoursBean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShichenHelperTest {

    @Test
    fun parseDisplay_mapsStandardAndRealApiRanges() {
        val wu = ShichenHelper.parseDisplay("11-13")
        assertEquals("午时", wu.name)
        assertEquals("11:00-13:00", wu.timeRange)
        assertEquals(11, wu.startHour)
        assertEquals(13, wu.endHour)

        val realZi = ShichenHelper.parseDisplay("23:00 - 00:59")
        assertEquals("子时", realZi.name)
        assertEquals("23:00-01:00", realZi.timeRange)
        assertEquals(23, realZi.startHour)
        assertEquals(0, realZi.endHour)
        assertTrue(realZi.endInclusive)

        val realWu = ShichenHelper.parseDisplay("11:00 - 12:59")
        assertEquals("午时", realWu.name)
        assertEquals("11:00-13:00", realWu.timeRange)
        assertEquals(11, realWu.startHour)
        assertEquals(12, realWu.endHour)
        assertTrue(realWu.endInclusive)
    }

    @Test
    fun matchesHour_handlesNormalMidnightAndMinuteRanges() {
        val wu = LaoHuangliHoursBean.ResultBean(hours = "11-13")
        assertTrue(ShichenHelper.matchesHour(wu, 11))
        assertTrue(ShichenHelper.matchesHour(wu, 12))
        assertFalse(ShichenHelper.matchesHour(wu, 13))

        val realZi = LaoHuangliHoursBean.ResultBean(hours = "23:00 - 00:59")
        assertTrue(ShichenHelper.matchesHour(realZi, 23))
        assertTrue(ShichenHelper.matchesHour(realZi, 0))
        assertFalse(ShichenHelper.matchesHour(realZi, 1))
        assertFalse(ShichenHelper.matchesHour(realZi, 11))

        val realWu = LaoHuangliHoursBean.ResultBean(hours = "11:00 - 12:59")
        assertTrue(ShichenHelper.matchesHour(realWu, 11))
        assertTrue(ShichenHelper.matchesHour(realWu, 12))
        assertFalse(ShichenHelper.matchesHour(realWu, 13))
    }

    @Test
    fun findCurrentShichenIndex_returnsMatchingRealApiItem() {
        val list = listOf(
            LaoHuangliHoursBean.ResultBean(hours = "23:00 - 00:59"),
            LaoHuangliHoursBean.ResultBean(hours = "01:00 - 02:59"),
            LaoHuangliHoursBean.ResultBean(hours = "11:00 - 12:59"),
            LaoHuangliHoursBean.ResultBean(hours = "13:00 - 14:59")
        )
        assertEquals(0, ShichenHelper.findCurrentShichenIndex(list, 0))
        assertEquals(0, ShichenHelper.findCurrentShichenIndex(list, 23))
        assertEquals(1, ShichenHelper.findCurrentShichenIndex(list, 2))
        assertEquals(2, ShichenHelper.findCurrentShichenIndex(list, 11))
        assertEquals(2, ShichenHelper.findCurrentShichenIndex(list, 12))
        assertEquals(3, ShichenHelper.findCurrentShichenIndex(list, 13))
    }
}
