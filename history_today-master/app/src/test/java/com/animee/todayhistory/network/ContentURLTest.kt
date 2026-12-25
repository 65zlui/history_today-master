package com.animee.todayhistory.network

import com.animee.todayhistory.ui.base.ContentURL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class ContentURLTest {

    private fun parseQueryParams(url: String): Map<String, String> {
        val query = URI(url).rawQuery ?: ""
        return query.split("&")
            .filter { it.isNotEmpty() }
            .associate { pair ->
                val idx = pair.indexOf('=')
                if (idx >= 0) {
                    pair.substring(0, idx) to pair.substring(idx + 1)
                } else {
                    pair to ""
                }
            }
    }

    @Test
    fun getTodayHistoryURL_formatsPathAndQueryParameters() {
        val url = ContentURL.getTodayHistoryURL(month = 5, day = 1)
        val uri = URI(url)
        val params = parseQueryParams(url)

        assertEquals("http", uri.scheme)
        assertEquals("v.juhe.cn", uri.host)
        assertEquals("/todayOnhistory/queryEvent", uri.path)
        assertEquals("5/1", params["date"])
        assertNotNull(params["key"])
        assertFalse(params["key"].isNullOrBlank())
    }

    @Test
    fun getTodayHistoryURL_preservesDoubleDigitMonthAndDay() {
        val url = ContentURL.getTodayHistoryURL(month = 12, day = 31)
        assertTrue(url.contains("date=12/31"))
        assertTrue(url.contains("key="))
    }

    @Test
    fun getLaohuangliURL_formatsPathAndQueryParameters() {
        val url = ContentURL.getLaohuangliURL("2026-02-28")
        val uri = URI(url)
        val params = parseQueryParams(url)

        assertEquals("http", uri.scheme)
        assertEquals("v.juhe.cn", uri.host)
        assertEquals("/laohuangli/d", uri.path)
        assertEquals("2026-02-28", params["date"])
        assertNotNull(params["key"])
        assertFalse(params["key"].isNullOrBlank())
    }

    @Test
    fun getLaohuangliHoursURL_formatsPathAndQueryParameters() {
        val url = ContentURL.getLaohuangliHoursURL("2026-10-01")
        val uri = URI(url)
        val params = parseQueryParams(url)

        assertEquals("http", uri.scheme)
        assertEquals("v.juhe.cn", uri.host)
        assertEquals("/laohuangli/h", uri.path)
        assertEquals("2026-10-01", params["date"])
        assertNotNull(params["key"])
        assertFalse(params["key"].isNullOrBlank())
    }

    @Test
    fun getHistoryDescURL_formatsPathAndQueryParameters() {
        val url = ContentURL.getHistoryDescURL("12345")
        val uri = URI(url)
        val params = parseQueryParams(url)

        assertEquals("http", uri.scheme)
        assertEquals("v.juhe.cn", uri.host)
        assertEquals("/todayOnhistory/queryDetail", uri.path)
        assertEquals("12345", params["e_id"])
        assertNotNull(params["key"])
        assertFalse(params["key"].isNullOrBlank())
    }
}
