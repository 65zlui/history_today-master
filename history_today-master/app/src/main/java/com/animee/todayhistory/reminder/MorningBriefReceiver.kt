package com.animee.todayhistory.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.animee.todayhistory.MainPresenter
import com.animee.todayhistory.network.RetrofitClient
import com.animee.todayhistory.widget.TodayHistoryWidgetProvider
import com.animee.todayhistory.widget.WidgetDataStore
import io.reactivex.rxjava3.core.Observable
import io.reactivex.rxjava3.schedulers.Schedulers

/**
 * 接收定时闹钟与开机广播，发送每日历史晨报通知
 */
class MorningBriefReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                if (MorningBriefPrefs.isEnabled(context)) {
                    MorningBriefScheduler.scheduleDaily(context)
                }
            }
            MorningBriefScheduler.ACTION_SEND_BRIEF -> {
                if (!MorningBriefPrefs.isEnabled(context)) return

                // 先排期次日提醒，确保链式触发不中断
                MorningBriefScheduler.scheduleDaily(context)

                if (WidgetDataStore.isUpToDate(context)) {
                    MorningBriefScheduler.showNotification(context, WidgetDataStore.load(context))
                    return
                }

                // 缓存不是今天的，后台拉取最新数据并顺便同步桌面小组件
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
                            WidgetDataStore.saveHuangLi(context, bean)
                        }
                    },
                    historyObs.doOnNext { bean ->
                        if (bean.error_code == 0 && !bean.result.isNullOrEmpty()) {
                            WidgetDataStore.saveTopHistory(context, bean)
                        }
                    }
                ).subscribe(
                    { /* handled in doOnNext */ },
                    { error ->
                        Log.e(TAG, "Morning brief fetch error", error)
                        MorningBriefScheduler.showNotification(context, WidgetDataStore.load(context))
                        pendingResult.finish()
                    },
                    {
                        TodayHistoryWidgetProvider.updateAllWidgets(context)
                        MorningBriefScheduler.showNotification(context, WidgetDataStore.load(context))
                        pendingResult.finish()
                    }
                )
            }
        }
    }

    companion object {
        private const val TAG = "MorningBriefReceiver"
    }
}
