package com.animee.todayhistory.widget

import android.content.Context
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.LaoHuangliBean
import java.util.Calendar

/**
 * 桌面小组件本地缓存，复用首页已拉取的“今日”数据，减少重复网络请求
 */
object WidgetDataStore {

    private const val PREF_NAME = "today_history_widget_prefs"
    private const val KEY_DATE = "key_date"
    private const val KEY_YANGLI = "key_yangli"
    private const val KEY_YINLI = "key_yinli"
    private const val KEY_YI = "key_yi"
    private const val KEY_JI = "key_ji"
    private const val KEY_EVENT_ID = "key_event_id"
    private const val KEY_EVENT_DATE = "key_event_date"
    private const val KEY_EVENT_TITLE = "key_event_title"

    data class Snapshot(
        val date: String,
        val yangli: String,
        val yinli: String,
        val yi: String,
        val ji: String,
        val eventId: String,
        val eventDate: String,
        val eventTitle: String
    )

    fun todayKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayHistoryQueryDate(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.DAY_OF_MONTH)}"
    }

    fun saveHuangLi(context: Context, bean: LaoHuangliBean) {
        val result = bean.result ?: return
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DATE, todayKey())
            .putString(KEY_YANGLI, result.yangli.orEmpty())
            .putString(KEY_YINLI, result.yinli.orEmpty())
            .putString(KEY_YI, result.yi.orEmpty())
            .putString(KEY_JI, result.ji.orEmpty())
            .apply()
    }

    fun saveTopHistory(context: Context, bean: HistoryBean) {
        val first = bean.result?.firstOrNull() ?: return
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DATE, todayKey())
            .putString(KEY_EVENT_ID, first.e_id.orEmpty())
            .putString(KEY_EVENT_DATE, first.date.orEmpty())
            .putString(KEY_EVENT_TITLE, first.title.orEmpty())
            .apply()
    }

    fun load(context: Context): Snapshot {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return Snapshot(
            date = prefs.getString(KEY_DATE, "").orEmpty(),
            yangli = prefs.getString(KEY_YANGLI, "").orEmpty(),
            yinli = prefs.getString(KEY_YINLI, "").orEmpty(),
            yi = prefs.getString(KEY_YI, "").orEmpty(),
            ji = prefs.getString(KEY_JI, "").orEmpty(),
            eventId = prefs.getString(KEY_EVENT_ID, "").orEmpty(),
            eventDate = prefs.getString(KEY_EVENT_DATE, "").orEmpty(),
            eventTitle = prefs.getString(KEY_EVENT_TITLE, "").orEmpty()
        )
    }

    fun isUpToDate(context: Context): Boolean {
        val snapshot = load(context)
        return snapshot.date == todayKey() &&
            snapshot.yi.isNotEmpty() &&
            snapshot.eventTitle.isNotEmpty()
    }
}
