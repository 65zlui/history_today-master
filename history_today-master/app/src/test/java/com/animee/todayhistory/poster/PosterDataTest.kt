package com.animee.todayhistory.poster

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PosterDataTest {

    @Test
    fun shorten_collapsesWhitespaceAndTruncates() {
        assertEquals("暂无", PosterData.shorten("  \n ", 10, "暂无"))
        assertEquals("祈福 纳采", PosterData.shorten("祈福   纳采\n", 10, "暂无"))
        val long = "史".repeat(120)
        val result = PosterData.shorten(long, 90, "")
        assertEquals(91, result.length)
        assertTrue(result.endsWith("…"))
    }

    @Test
    fun create_fillsWeekOneLinerAndTrimmedFields() {
        val data = PosterData.create(
            year = 2026, month = 12, day = 21,
            yinli = " 冬月十三 ",
            yi = "祈福 纳采",
            ji = "动土",
            chongsha = "冲虎(戊寅)煞南",
            eventDate = "1968年12月21日",
            eventTitle = " 阿波罗8号发射 ",
            eventContent = "\u3000\u3000人类首次载人绕月飞行。"
        )
        assertEquals("星期一", data.week)
        assertEquals("冬月十三", data.yinli)
        assertEquals("阿波罗8号发射", data.eventTitle)
        assertEquals("人类首次载人绕月飞行。", data.eventSnippet)
        assertTrue(data.oneLiner.contains("属虎"))
    }
}
