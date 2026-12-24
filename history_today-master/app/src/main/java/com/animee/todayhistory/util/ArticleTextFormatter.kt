package com.animee.todayhistory.util

import kotlin.math.max

/**
 * 历史事件正文排版与阅读统计工具
 */
object ArticleTextFormatter {

    /**
     * 清洗聚合接口返回的原始正文：
     * - 统一换行符
     * - 去除多余空行与首尾空白
     * - 每段自动补充中文全角两格缩进
     * - 段落之间保留空行提升呼吸感
     */
    @JvmStatic
    fun formatBody(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val normalized = raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")

        val paragraphs = normalized
            .split("\n")
            .map { it.trim().trimStart('\u3000') }
            .filter { it.isNotEmpty() }

        return paragraphs.joinToString("\n\n") { "\u3000\u3000$it" }
    }

    /**
     * 统计正文有效字数（排除空白字符）
     */
    fun countWords(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        return raw.count { !it.isWhitespace() }
    }

    /**
     * 生成阅读元信息（如 "约 1 分钟阅读 · 420 字"）
     */
    @JvmStatic
    fun buildReadingMeta(raw: String?): String {
        val count = countWords(raw)
        if (count == 0) return ""
        val minutes = max(1, (count + 399) / 400)
        return "约 ${minutes} 分钟阅读 · ${count} 字"
    }

    /**
     * 提取分享用摘要
     */
    fun buildShareSummary(title: String?, date: String?, content: String?, maxLen: Int = 100): String {
        val cleanTitle = title?.trim().orEmpty()
        val cleanDate = date?.trim().orEmpty()
        val cleanBody = content
            ?.replace("\r\n", " ")
            ?.replace("\n", " ")
            ?.replace(Regex("[\\s\\u3000]+"), " ")
            ?.trim()
            .orEmpty()
        val snippet = when {
            maxLen <= 0 -> ""
            cleanBody.length > maxLen -> cleanBody.take(maxLen) + "…"
            else -> cleanBody
        }

        val header = buildString {
            append("【历史上的今天】")
            if (cleanDate.isNotEmpty()) append("$cleanDate ")
            append(cleanTitle)
        }
        return if (snippet.isNotEmpty()) "$header\n$snippet" else header
    }
}
