package com.animee.todayhistory.data

import android.content.Context
import com.animee.todayhistory.bean.HistoryBean
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * 本地历史事件收藏存储（基于 SharedPreferences + Gson）
 */
object FavoritesStore {

    private const val PREF_NAME = "history_favorites_prefs"
    private const val KEY_ITEMS = "key_favorite_items"
    private val gson = Gson()

    fun getAll(context: Context): List<HistoryBean.ResultBean> {
        val json = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, null)
            .orEmpty()
        if (json.isBlank()) return emptyList()
        return try {
            val type = object : TypeToken<List<HistoryBean.ResultBean>>() {}.type
            gson.fromJson<List<HistoryBean.ResultBean>>(json, type).orEmpty()
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun getIds(context: Context): Set<String> {
        return getAll(context).mapNotNull { it.e_id?.takeIf(String::isNotBlank) }.toSet()
    }

    fun isFavorite(context: Context, eventId: String?): Boolean {
        if (eventId.isNullOrBlank()) return false
        return getAll(context).any { it.e_id == eventId }
    }

    /**
     * 切换收藏状态，返回切换后的状态（true = 已收藏，false = 已取消）
     */
    fun toggle(context: Context, item: HistoryBean.ResultBean): Boolean {
        val id = item.e_id?.takeIf { it.isNotBlank() } ?: return false
        val current = getAll(context).toMutableList()
        val existingIndex = current.indexOfFirst { it.e_id == id }
        val nowFavorited = if (existingIndex >= 0) {
            current.removeAt(existingIndex)
            false
        } else {
            current.add(0, item)
            true
        }
        save(context, current)
        return nowFavorited
    }

    private fun save(context: Context, list: List<HistoryBean.ResultBean>) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, gson.toJson(list))
            .apply()
    }
}
