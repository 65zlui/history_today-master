package com.animee.todayhistory.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArticleTextFormatterTest {

    @Test
    fun formatBody_normalizesParagraphsAndAddsChineseIndent() {
        val raw = "  第一段内容\r\n\r\n  \n\u3000\u3000第二段内容  \r第三段内容"
        val formatted = ArticleTextFormatter.formatBody(raw)
        assertEquals("\u3000\u3000第一段内容\n\n\u3000\u3000第二段内容\n\n\u3000\u3000第三段内容", formatted)
    }

    @Test
    fun buildReadingMeta_calculatesWordCountAndMinutes() {
        val text = "史".repeat(450)
        assertEquals(450, ArticleTextFormatter.countWords(text))
        assertEquals("约 2 分钟阅读 · 450 字", ArticleTextFormatter.buildReadingMeta(text))
    }

    @Test
    fun buildShareSummary_includesDateTitleAndSnippet() {
        val summary = ArticleTextFormatter.buildShareSummary(
            title = "阿波罗8号发射",
            date = "1968年12月21日",
            content = "人类首次绕月飞行任务成功发射。",
            maxLen = 20
        )
        assertTrue(summary.contains("【历史上的今天】1968年12月21日 阿波罗8号发射"))
        assertTrue(summary.contains("人类首次绕月飞行任务成功发射。"))
    }
}
