package com.animee.todayhistory.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

/**
 * 「我的那一天」个人生日/纪念日存储（SharedPreferences + Gson）
 */
object MyDayPrefs {

    data class SpecialDay(
        val id: String = UUID.randomUUID().toString(),
        val label: String,
        val year: Int,
        val month: Int, // 1..12
        val day: Int    // 1..31
    )

    private const val PREF_NAME = "my_day_prefs"
    private const val KEY_LIST = "key_special_days"
    private const val KEY_LAST_ID = "key_last_selected_id"
    private val gson = Gson()

    fun getAll(context: Context): List<SpecialDay> {
        val json = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LIST, null)
            .orEmpty()
        if (json.isBlank()) return emptyList()
        return try {
            val type = object : TypeToken<List<SpecialDay>>() {}.type
            gson.fromJson<List<SpecialDay>>(json, type).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addOrUpdate(context: Context, item: SpecialDay) {
        val list = getAll(context).toMutableList()
        val index = list.indexOfFirst { it.id == item.id }
        if (index >= 0) {
            list[index] = item
        } else {
            list.add(0, item)
        }
        saveList(context, list)
        setLastSelectedId(context, item.id)
    }

    fun remove(context: Context, id: String) {
        val list = getAll(context).filterNot { it.id == id }
        saveList(context, list)
        if (getLastSelectedId(context) == id) {
            setLastSelectedId(context, list.firstOrNull()?.id)
        }
    }

    fun getLastSelectedId(context: Context): String? {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_ID, null)
    }

    fun setLastSelectedId(context: Context, id: String?) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_ID, id)
            .apply()
    }

    private fun saveList(context: Context, list: List<SpecialDay>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, gson.toJson(list))
            .apply()
    }
}
