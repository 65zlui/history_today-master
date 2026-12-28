package com.animee.todayhistory.util

import com.animee.todayhistory.util.DynastyHelper.Dynasty
import org.junit.Assert.assertEquals
import org.junit.Test

class DynastyHelperTest {

    @Test
    fun classifyYear_mapsExpectedDynasties() {
        assertEquals(Dynasty.PRE_QIN, DynastyHelper.classifyYear(-242))
        assertEquals(Dynasty.QIN_HAN, DynastyHelper.classifyYear(-221))
        assertEquals(Dynasty.QIN_HAN, DynastyHelper.classifyYear(207))
        assertEquals(Dynasty.TANG_SONG, DynastyHelper.classifyYear(675))
        assertEquals(Dynasty.TANG_SONG, DynastyHelper.classifyYear(1084))
        assertEquals(Dynasty.MING_QING, DynastyHelper.classifyYear(1637))
        assertEquals(Dynasty.MING_QING, DynastyHelper.classifyYear(1911))
        assertEquals(Dynasty.MODERN, DynastyHelper.classifyYear(1912))
        assertEquals(Dynasty.MODERN, DynastyHelper.classifyYear(2026))
    }

    @Test
    fun classifyDate_handlesBceAndCommonFormats() {
        assertEquals(Dynasty.PRE_QIN, DynastyHelper.classifyDate("公元前242年"))
        assertEquals(Dynasty.QIN_HAN, DynastyHelper.classifyDate("前119年"))
        assertEquals(Dynasty.TANG_SONG, DynastyHelper.classifyDate("824年12月25日"))
        assertEquals(Dynasty.MING_QING, DynastyHelper.classifyDate("1876年12月25日"))
        assertEquals(Dynasty.MODERN, DynastyHelper.classifyDate("1972年"))
    }
}
