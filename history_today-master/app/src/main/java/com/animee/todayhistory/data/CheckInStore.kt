package com.animee.todayhistory.data

import android.content.Context
import java.util.Calendar

/**
 * 每日打卡与连续翻历天数统计（SharedPreferences）
 */
object CheckInStore {

    data class CheckInState(
        val streakDays: Int,
        val totalDays: Int,
        val checkedInToday: Boolean,
        val isNewToday: Boolean
    )

    private const val PREF_NAME = "daily_checkin_prefs"
    private const val KEY_LAST_DATE = "key_last_date"
    private const val KEY_STREAK = "key_streak"
    private const val KEY_TOTAL = "key_total"

    fun checkInToday(
        context: Context,
        now: Calendar = Calendar.getInstance()
    ): CheckInState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val todayStr = formatDate(now)
        val lastDate = prefs.getString(KEY_LAST_DATE, null)
        var streak = prefs.getInt(KEY_STREAK, 0)
        var total = prefs.getInt(KEY_TOTAL, 0)

        if (lastDate == todayStr) {
            return CheckInState(
                streakDays = streak.coerceAtLeast(1),
                totalDays = total.coerceAtLeast(1),
                checkedInToday = true,
                isNewToday = false
            )
        }

        val yesterdayCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        val yesterdayStr = formatDate(yesterdayCal)
        streak = if (lastDate == yesterdayStr) streak + 1 else 1
        total += 1

        prefs.edit()
            .putString(KEY_LAST_DATE, todayStr)
            .putInt(KEY_STREAK, streak)
            .putInt(KEY_TOTAL, total)
            .apply()

        return CheckInState(
            streakDays = streak,
            totalDays = total,
            checkedInToday = true,
            isNewToday = true
        )
    }

    fun getState(context: Context, now: Calendar = Calendar.getInstance()): CheckInState {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val todayStr = formatDate(now)
        val lastDate = prefs.getString(KEY_LAST_DATE, null)
        val streak = prefs.getInt(KEY_STREAK, 0)
        val total = prefs.getInt(KEY_TOTAL, 0)
        val yesterdayCal = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        val effectiveStreak = if (lastDate == todayStr || lastDate == formatDate(yesterdayCal)) streak else 0
        return CheckInState(
            streakDays = effectiveStreak,
            totalDays = total,
            checkedInToday = lastDate == todayStr,
            isNewToday = false
        )
    }

    private fun formatDate(cal: Calendar): String {
        return String.format(
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
