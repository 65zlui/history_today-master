package com.animee.todayhistory.util

import com.animee.todayhistory.bean.HistoryBean

/**
 * 历史事件年代分类与关键词筛选工具
 */
object EraFilterHelper {

    enum class HistoryFilter(val label: String) {
        ALL("全部"),
        ANCIENT("古代"),
        MODERN_EARLY("近代"),
        CONTEMPORARY("现代"),
        FAVORITES("收藏")
    }

    /**
     * 解析日期字符串中的年份，支持：
     * - "前221年3月1日" / "公元前44年" -> 负数
     * - "1840年6月28日" / "1999-12-21" -> 正数
     */
    fun parseYear(dateStr: String?): Int? {
        if (dateStr.isNullOrBlank()) return null
        val text = dateStr.trim()
        val isBce = text.contains("前")
        val match = Regex("""(\d+)\s*年""").find(text)
            ?: Regex("""^(\d{1,4})[-/]""").find(text)
            ?: return null
        val num = match.groupValues[1].toIntOrNull() ?: return null
        return if (isBce) -num else num
    }

    fun matchesEra(dateStr: String?, filter: HistoryFilter): Boolean {
        if (filter == HistoryFilter.ALL || filter == HistoryFilter.FAVORITES) return true
        val year = parseYear(dateStr) ?: return false
        return when (filter) {
            HistoryFilter.ANCIENT -> year < 1840
            HistoryFilter.MODERN_EARLY -> year in 1840..1949
            HistoryFilter.CONTEMPORARY -> year >= 1950
            else -> true
        }
    }

    fun filterList(
        source: List<HistoryBean.ResultBean>,
        favorites: List<HistoryBean.ResultBean>,
        filter: HistoryFilter,
        query: String
    ): List<HistoryBean.ResultBean> {
        val base = if (filter == HistoryFilter.FAVORITES) favorites else source
        val trimmedQuery = query.trim()

        return base.filter { item ->
            val eraOk = matchesEra(item.date, filter)
            if (!eraOk) return@filter false
            if (trimmedQuery.isEmpty()) return@filter true

            val titleMatch = item.title?.contains(trimmedQuery, ignoreCase = true) == true
            val dateMatch = item.date?.contains(trimmedQuery, ignoreCase = true) == true
            titleMatch || dateMatch
        }
    }
}
