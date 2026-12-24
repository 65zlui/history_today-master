package com.animee.todayhistory.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.animee.todayhistory.MainActivity
import com.animee.todayhistory.MainPresenter
import com.animee.todayhistory.R
import com.animee.todayhistory.network.RetrofitClient
import com.animee.todayhistory.ui.HistoryDescActivity
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * 「今日黄历 & 历史上的今天」桌面小组件
 */
class TodayHistoryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, appWidgetId)
        }
        if (!WidgetDataStore.isUpToDate(context)) {
            fetchAndRefresh(context)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            fetchAndRefresh(context)
        }
    }

    private fun fetchAndRefresh(context: Context) {
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        val apiService = RetrofitClient.getApiService()
        val todayStr = WidgetDataStore.todayKey()
        val historyDate = WidgetDataStore.todayHistoryQueryDate()

        val huangLiObs = apiService.getLaoHuangli(todayStr, MainPresenter.LAOHUANGLI_KEY)
            .subscribeOn(Schedulers.io())
            .onErrorResumeNext { Observable.empty() }
        val historyObs = apiService.getTodayHistory(historyDate, MainPresenter.HISTORY_KEY)
            .subscribeOn(Schedulers.io())
            .onErrorResumeNext { Observable.empty() }

        Observable.merge(
            huangLiObs.doOnNext { bean ->
                if (bean.error_code == 0 && bean.result != null) {
                    WidgetDataStore.saveHuangLi(appContext, bean)
                }
            },
            historyObs.doOnNext { bean ->
                if (bean.error_code == 0 && !bean.result.isNullOrEmpty()) {
                    WidgetDataStore.saveTopHistory(appContext, bean)
                }
            }
        )
            .timeout(8, TimeUnit.SECONDS)
            .subscribe(
                { /* handled in doOnNext */ },
                { error ->
                    Log.e(TAG, "Widget refresh error", error)
                    try {
                        updateAllWidgets(appContext)
                    } finally {
                        pendingResult.finish()
                    }
                },
                {
                    try {
                        updateAllWidgets(appContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            )
    }

    companion object {
        private const val TAG = "TodayHistoryWidget"
        const val ACTION_REFRESH = "com.animee.todayhistory.widget.ACTION_REFRESH"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TodayHistoryWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                renderWidget(context, manager, id)
            }
        }

        private fun renderWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_today_history)
            val snapshot = WidgetDataStore.load(context)

            val cal = Calendar.getInstance()
            val weeks = arrayOf("星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六")
            val weekText = weeks[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            val dayText = String.format("%02d", cal.get(Calendar.DAY_OF_MONTH))
            val monthYearText = "${cal.get(Calendar.YEAR)}年${cal.get(Calendar.MONTH) + 1}月"

            views.setTextViewText(R.id.widget_tv_day, dayText)
            views.setTextViewText(R.id.widget_tv_month_week, "$monthYearText · $weekText")
            views.setTextViewText(
                R.id.widget_tv_nongli,
                if (snapshot.yinli.isNotEmpty()) snapshot.yinli else "点击打开查看黄历"
            )
            views.setTextViewText(
                R.id.widget_tv_yi,
                if (snapshot.yi.isNotEmpty()) snapshot.yi else "暂无数据"
            )
            views.setTextViewText(
                R.id.widget_tv_ji,
                if (snapshot.ji.isNotEmpty()) snapshot.ji else "暂无数据"
            )

            val historyText = if (snapshot.eventTitle.isNotEmpty()) {
                if (snapshot.eventDate.isNotEmpty()) {
                    "${snapshot.eventDate}  ${snapshot.eventTitle}"
                } else {
                    snapshot.eventTitle
                }
            } else {
                "点击刷新今日历史事件"
            }
            views.setTextViewText(R.id.widget_tv_history, historyText)

            // 点击左侧日期区域打开首页
            val mainIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val mainPendingIntent = PendingIntent.getActivity(
                context,
                0,
                mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_left_area, mainPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_root, mainPendingIntent)

            // 点击历史事件区域优先直达详情页
            val historyPendingIntent = if (snapshot.eventId.isNotEmpty()) {
                val descIntent = Intent(context, HistoryDescActivity::class.java).apply {
                    putExtra("hisId", snapshot.eventId)
                    putExtra("hisDate", snapshot.eventDate)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                PendingIntent.getActivity(
                    context,
                    1,
                    descIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                mainPendingIntent
            }
            views.setOnClickPendingIntent(R.id.widget_history_area, historyPendingIntent)

            // 点击右上角刷新按钮触发主动更新
            val refreshIntent = Intent(context, TodayHistoryWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                2,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
