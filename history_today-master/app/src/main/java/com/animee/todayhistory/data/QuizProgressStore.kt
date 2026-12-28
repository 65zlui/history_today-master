package com.animee.todayhistory.data

import android.content.Context
import com.animee.todayhistory.util.DynastyHelper
import com.animee.todayhistory.util.DynastyHelper.Dynasty
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * 历史冷知识问答累计进度与四阶小猫史官段位存储。
 */
object QuizProgressStore {

    private const val PREFS_NAME = "quiz_progress_prefs"
    private const val KEY_TOTAL_CORRECT = "total_correct"
    private const val KEY_DYNASTY_COUNTS = "dynasty_counts_json"
    private const val KEY_ANSWERED_EVENT_IDS = "answered_event_ids_json"

    enum class HistorianRank(
        val title: String,
        val minCorrect: Int,
        val nextTitle: String?,
        val nextThreshold: Int?
    ) {
        SHUTONG("书童", 0, "秀才", 10),
        XIUCAI("秀才", 10, "翰林", 20),
        HANLIN("翰林", 20, "太史令", 40),
        TAISHILING("太史令", 40, null, null)
    }

    data class ProgressState(
        val totalCorrect: Int,
        val rank: HistorianRank,
        val dynastyCounts: Map<Dynasty, Int>
    )

    private val gson = Gson()
    private val mapType = object : TypeToken<Map<String, Int>>() {}.type
    private val setType = object : TypeToken<Set<String>>() {}.type

    fun rankForCorrectCount(totalCorrect: Int): HistorianRank {
        val safe = totalCorrect.coerceAtLeast(0)
        return when {
            safe >= HistorianRank.TAISHILING.minCorrect -> HistorianRank.TAISHILING
            safe >= HistorianRank.HANLIN.minCorrect -> HistorianRank.HANLIN
            safe >= HistorianRank.XIUCAI.minCorrect -> HistorianRank.XIUCAI
            else -> HistorianRank.SHUTONG
        }
    }

    fun rankProgress(totalCorrect: Int): Float {
        val safe = totalCorrect.coerceAtLeast(0)
        val rank = rankForCorrectCount(safe)
        val nextThreshold = rank.nextThreshold ?: return 1f
        val span = (nextThreshold - rank.minCorrect).coerceAtLeast(1)
        return ((safe - rank.minCorrect).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * 按 4 阶里程碑（书童=0、秀才=10、翰林=20、太史令=40）等距映射到 0f..1f 整体进度条。
     */
    fun overallRankProgress(totalCorrect: Int): Float {
        val safe = totalCorrect.coerceAtLeast(0)
        return when {
            safe >= HistorianRank.TAISHILING.minCorrect -> 1f
            safe >= HistorianRank.HANLIN.minCorrect -> {
                (2f / 3f) + ((safe - 20).toFloat() / 20f) * (1f / 3f)
            }
            safe >= HistorianRank.XIUCAI.minCorrect -> {
                (1f / 3f) + ((safe - 10).toFloat() / 10f) * (1f / 3f)
            }
            else -> {
                (safe.toFloat() / 10f) * (1f / 3f)
            }
        }.coerceIn(0f, 1f)
    }

    fun getState(context: Context): ProgressState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val total = prefs.getInt(KEY_TOTAL_CORRECT, 0).coerceAtLeast(0)
        val rawMap = loadCountsMap(prefs.getString(KEY_DYNASTY_COUNTS, null))
        val dynastyMap = Dynasty.entries.associateWith { (rawMap[it.id] ?: 0).coerceAtLeast(0) }
        return ProgressState(
            totalCorrect = total,
            rank = rankForCorrectCount(total),
            dynastyCounts = dynastyMap
        )
    }

    /**
     * 记录一次答对：累计答对题数始终 +1；朝代解锁计数按事件 ID 去重（无 ID 时直接 +1）。
     */
    fun recordCorrectAnswer(context: Context, eventId: String?, eventDate: String?): ProgressState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val newTotal = prefs.getInt(KEY_TOTAL_CORRECT, 0).coerceAtLeast(0) + 1
        val dynasty = DynastyHelper.classifyDate(eventDate)

        val counts = loadCountsMap(prefs.getString(KEY_DYNASTY_COUNTS, null)).toMutableMap()
        val answeredIds = loadStringSet(prefs.getString(KEY_ANSWERED_EVENT_IDS, null)).toMutableSet()

        val cleanId = eventId?.trim().orEmpty()
        if (cleanId.isEmpty() || answeredIds.add(cleanId)) {
            counts[dynasty.id] = (counts[dynasty.id] ?: 0) + 1
        }

        prefs.edit()
            .putInt(KEY_TOTAL_CORRECT, newTotal)
            .putString(KEY_DYNASTY_COUNTS, gson.toJson(counts))
            .putString(KEY_ANSWERED_EVENT_IDS, gson.toJson(answeredIds))
            .apply()

        val dynastyMap = Dynasty.entries.associateWith { (counts[it.id] ?: 0).coerceAtLeast(0) }
        return ProgressState(
            totalCorrect = newTotal,
            rank = rankForCorrectCount(newTotal),
            dynastyCounts = dynastyMap
        )
    }

    private fun loadCountsMap(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            gson.fromJson<Map<String, Int>>(json, mapType) ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun loadStringSet(json: String?): Set<String> {
        if (json.isNullOrBlank()) return emptySet()
        return try {
            gson.fromJson<Set<String>>(json, setType) ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }
    }
}
