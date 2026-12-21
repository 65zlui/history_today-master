package com.animee.todayhistory.poster

import com.animee.todayhistory.util.AlmanacInsightHelper
import com.animee.todayhistory.util.MyDayHelper

/**
 * 撕历风格海报所需的纯数据（不依赖 Android 绘制 API，便于单元测试）
 */
data class PosterData(
    val year: Int,
    val month: Int,
    val day: Int,
    val week: String,
    val yinli: String,
    val yi: String,
    val ji: String,
    val oneLiner: String,
    val eventDate: String,
    val eventTitle: String,
    val eventSnippet: String
) {
    companion object {
        private const val MAX_TAGS_LEN = 30
        private const val MAX_SNIPPET_LEN = 90

        fun create(
            year: Int,
            month: Int,
            day: Int,
            yinli: String?,
            yi: String?,
            ji: String?,
            chongsha: String?,
            eventDate: String?,
            eventTitle: String?,
            eventContent: String?
        ): PosterData {
            return PosterData(
                year = year,
                month = month,
                day = day,
                week = MyDayHelper.getWeekLabel(year, month, day),
                yinli = yinli?.trim().orEmpty(),
                yi = shorten(yi, MAX_TAGS_LEN, "暂无"),
                ji = shorten(ji, MAX_TAGS_LEN, "暂无"),
                oneLiner = AlmanacInsightHelper.buildDailyOneLiner(yi, ji, chongsha),
                eventDate = eventDate?.trim().orEmpty(),
                eventTitle = eventTitle?.trim().orEmpty(),
                eventSnippet = shorten(eventContent, MAX_SNIPPET_LEN, "")
            )
        }

        /** 合并空白并按长度截断，超出追加省略号 */
        fun shorten(raw: String?, maxLen: Int, fallback: String): String {
            val clean = raw.orEmpty()
                .replace(Regex("\\s+"), " ")
                .replace("\u3000", "")
                .trim()
            if (clean.isEmpty()) return fallback
            return if (clean.length > maxLen) clean.take(maxLen).trimEnd() + "…" else clean
        }
    }
}
