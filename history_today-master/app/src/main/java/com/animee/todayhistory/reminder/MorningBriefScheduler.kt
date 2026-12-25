package com.animee.todayhistory.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.animee.todayhistory.MainActivity
import com.animee.todayhistory.R
import com.animee.todayhistory.ui.HistoryDescActivity
import com.animee.todayhistory.widget.WidgetDataStore
import java.util.Calendar

/**
 * 每日历史晨报调度与通知展示工具
 */
object MorningBriefScheduler {

    const val CHANNEL_ID = "daily_morning_brief_v2"
    private const val LEGACY_CHANNEL_ID = "daily_morning_brief"
    private const val CHANNEL_NAME = "每日历史晨报"
    private const val NOTIFICATION_ID = 10086
    private const val ALARM_REQUEST_CODE = 10087
    const val ACTION_SEND_BRIEF = "com.animee.todayhistory.reminder.ACTION_SEND_BRIEF"

    fun computeNextTriggerTimeMillis(
        hour: Int,
        minute: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val target = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        return target.timeInMillis
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    /**
     * 排期每日晨报。
     * @return true 表示已使用精确闹钟；false 表示缺少精确闹钟权限，已回退为非精确闹钟。
     */
    fun scheduleDaily(context: Context): Boolean {
        val hour = MorningBriefPrefs.getHour(context)
        val minute = MorningBriefPrefs.getMinute(context)
        val triggerAt = computeNextTriggerTimeMillis(hour, minute)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(context)

        if (canScheduleExactAlarms(context)) {
            return try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
                true
            } catch (e: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
                false
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
        return false
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "每天定时推送今日黄历宜忌与历史上的今天精选事件"
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildBriefText(snapshot: WidgetDataStore.Snapshot): Pair<String, String> {
        val title = if (snapshot.yinli.isNotEmpty()) {
            "今日晨报 · ${snapshot.yinli}"
        } else {
            "今日历史晨报"
        }

        val parts = mutableListOf<String>()
        if (snapshot.yi.isNotEmpty()) {
            val yiShort = snapshot.yi.trim().take(24)
            parts.add("宜：$yiShort")
        }
        if (snapshot.ji.isNotEmpty()) {
            val jiShort = snapshot.ji.trim().take(20)
            parts.add("忌：$jiShort")
        }
        if (snapshot.eventTitle.isNotEmpty()) {
            val prefix = if (snapshot.eventDate.isNotEmpty()) "${snapshot.eventDate} " else ""
            parts.add("历史上的今天：$prefix${snapshot.eventTitle}")
        }

        val body = if (parts.isNotEmpty()) {
            parts.joinToString("\n")
        } else {
            "点击查看今日老黄历宜忌与历史上的今天"
        }
        return title to body
    }

    fun showNotification(context: Context, snapshot: WidgetDataStore.Snapshot) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannel(context)

        val (title, body) = buildBriefText(snapshot)
        val contentIntent = if (snapshot.eventId.isNotEmpty()) {
            Intent(context, HistoryDescActivity::class.java).apply {
                putExtra("hisId", snapshot.eventId)
                putExtra("hisDate", snapshot.eventDate)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_brief)
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MorningBriefReceiver::class.java).apply {
            action = ACTION_SEND_BRIEF
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
