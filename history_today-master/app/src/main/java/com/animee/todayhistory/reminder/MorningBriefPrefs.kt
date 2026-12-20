package com.animee.todayhistory.reminder

import android.content.Context

/**
 * 每日历史晨报开关与提醒时间配置
 */
object MorningBriefPrefs {

    private const val PREF_NAME = "morning_brief_prefs"
    private const val KEY_ENABLED = "key_enabled"
    private const val KEY_HOUR = "key_hour"
    private const val KEY_MINUTE = "key_minute"

    const val DEFAULT_HOUR = 8
    const val DEFAULT_MINUTE = 0

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun getHour(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_HOUR, DEFAULT_HOUR)
    }

    fun getMinute(context: Context): Int {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_MINUTE, DEFAULT_MINUTE)
    }

    fun setTime(context: Context, hour: Int, minute: Int) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    fun formatTime(hour: Int, minute: Int): String {
        return String.format("%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }
}
