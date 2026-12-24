package com.animee.todayhistory.data

import android.content.Context
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.LaoHuangliBean
import com.animee.todayhistory.bean.LaoHuangliHoursBean
import com.google.gson.Gson

/**
 * 每日黄历 / 时辰 / 历史事件本地离线缓存（SharedPreferences + Gson）
 * 按日期缓存，断网可看，同时显著节省聚合 API 调用额度
 */
object DailyDataCache {

    private const val PREF_NAME = "daily_data_cache_prefs"
    private const val PREFIX_HUANGLI = "hl_"
    private const val PREFIX_HOURS = "hlh_"
    private const val PREFIX_HISTORY = "his_"
    private val gson = Gson()

    fun getHuangLi(context: Context, date: String): LaoHuangliBean? {
        return read(context, PREFIX_HUANGLI + date, LaoHuangliBean::class.java)
    }

    fun saveHuangLi(context: Context, date: String, bean: LaoHuangliBean) {
        if (bean.error_code == 0 && bean.result != null) {
            write(context, PREFIX_HUANGLI + date, bean)
        }
    }

    fun getHuangLiHours(context: Context, date: String): LaoHuangliHoursBean? {
        return read(context, PREFIX_HOURS + date, LaoHuangliHoursBean::class.java)
    }

    fun saveHuangLiHours(context: Context, date: String, bean: LaoHuangliHoursBean) {
        if (bean.error_code == 0 && !bean.result.isNullOrEmpty()) {
            write(context, PREFIX_HOURS + date, bean)
        }
    }

    fun getHistory(context: Context, historyDate: String): HistoryBean? {
        return read(context, PREFIX_HISTORY + historyDate, HistoryBean::class.java)
    }

    fun saveHistory(context: Context, historyDate: String, bean: HistoryBean) {
        if (bean.error_code == 0 && !bean.result.isNullOrEmpty()) {
            write(context, PREFIX_HISTORY + historyDate, bean)
        }
    }

    private fun <T> read(context: Context, key: String, clazz: Class<T>): T? {
        val json = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(key, null)
            .orEmpty()
        if (json.isBlank()) return null
        return try {
            gson.fromJson(json, clazz)
        } catch (_: Exception) {
            null
        }
    }

    private fun write(context: Context, key: String, value: Any) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, gson.toJson(value))
            .apply()
    }
}
