package com.animee.todayhistory.util

/**
 * 将历史事件年份归类到 5 大朝代区间，用于「趣味 · 朝代时间轴」。
 */
object DynastyHelper {

    enum class Dynasty(
        val id: String,
        val label: String,
        val targetCount: Int,
        val periodDesc: String
    ) {
        PRE_QIN("pre_qin", "先秦", 10, "公元前222年及更早 · 夏商周、春秋战国百家争鸣"),
        QIN_HAN("qin_han", "秦汉", 20, "公元前221年—公元580年 · 秦汉一统与魏晋南北朝"),
        TANG_SONG("tang_song", "唐宋", 20, "公元581年—公元1367年 · 隋唐气象与宋元风雅"),
        MING_QING("ming_qing", "明清", 20, "公元1368年—公元1911年 · 明清典章与近代前夜"),
        MODERN("modern", "近现代", 15, "公元1912年至今 · 百年风云与当代世界")
    }

    private val BCE_REGEX = Regex("""(?:公元)?前\s*(\d+)\s*年?""")

    fun classifyYear(year: Int?): Dynasty {
        if (year == null) return Dynasty.MODERN
        return when {
            year <= -222 -> Dynasty.PRE_QIN
            year in -221..580 -> Dynasty.QIN_HAN
            year in 581..1367 -> Dynasty.TANG_SONG
            year in 1368..1911 -> Dynasty.MING_QING
            else -> Dynasty.MODERN
        }
    }

    fun classifyDate(dateStr: String?): Dynasty {
        val text = dateStr?.trim().orEmpty()
        if (text.isEmpty()) return Dynasty.MODERN
        val bceMatch = BCE_REGEX.find(text)
        if (bceMatch != null) {
            val absYear = bceMatch.groupValues[1].toIntOrNull()
            if (absYear != null && absYear > 0) {
                return classifyYear(-absYear)
            }
        }
        return classifyYear(EraFilterHelper.parseYear(text))
    }
}
