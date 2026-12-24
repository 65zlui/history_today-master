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
    private const val KEY_HUANGLI_DATE = "key_huangli_date"
    private const val KEY_HISTORY_DATE = "key_history_date"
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
            .putString(KEY_HUANGLI_DATE, todayKey())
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
            .putString(KEY_HISTORY_DATE, todayKey())
            .putString(KEY_EVENT_ID, first.e_id.orEmpty())
            .putString(KEY_EVENT_DATE, first.date.orEmpty())
            .putString(KEY_EVENT_TITLE, first.title.orEmpty())
            .apply()
    }

    fun load(context: Context): Snapshot {
        val today = todayKey()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val huangLiFresh = prefs.getString(KEY_HUANGLI_DATE, "") == today
        val historyFresh = prefs.getString(KEY_HISTORY_DATE, "") == today
        return Snapshot(
            date = if (huangLiFresh || historyFresh) today else "",
            yangli = if (huangLiFresh) prefs.getString(KEY_YANGLI, "").orEmpty() else "",
            yinli = if (huangLiFresh) prefs.getString(KEY_YINLI, "").orEmpty() else "",
            yi = if (huangLiFresh) prefs.getString(KEY_YI, "").orEmpty() else "",
            ji = if (huangLiFresh) prefs.getString(KEY_JI, "").orEmpty() else "",
            eventId = if (historyFresh) prefs.getString(KEY_EVENT_ID, "").orEmpty() else "",
            eventDate = if (historyFresh) prefs.getString(KEY_EVENT_DATE, "").orEmpty() else "",
            eventTitle = if (historyFresh) prefs.getString(KEY_EVENT_TITLE, "").orEmpty() else ""
        )
    }

    fun isUpToDate(context: Context): Boolean {
        val today = todayKey()
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val huangLiFresh = prefs.getString(KEY_HUANGLI_DATE, "") == today &&
            !prefs.getString(KEY_YI, "").isNullOrEmpty()
        val historyFresh = prefs.getString(KEY_HISTORY_DATE, "") == today &&
            !prefs.getString(KEY_EVENT_TITLE, "").isNullOrEmpty()
        return huangLiFresh && historyFresh
    }
}
