package com.animee.todayhistory.ui.base

import com.animee.todayhistory.BuildConfig

object ContentURL {
    //    获取指定日期对应的历史上的今天的网址
    fun getTodayHistoryURL(month: Int, day: Int): String {
        val date = month.toString() + "/" + day
        val url =
            "http://v.juhe.cn/todayOnhistory/queryEvent?date=" + date + "&key=" + BuildConfig.JUHE_HISTORY_KEY
        return url
    }

    //    获取指定日期的老黄历的网址
    fun getLaohuangliURL(time: String): String {
        val url =
            "http://v.juhe.cn/laohuangli/d?date=" + time + "&key=" + BuildConfig.JUHE_LAOHUANGLI_KEY
        return url
    }

    //    获取指定日期的时辰信息的网址
    fun getLaohuangliHoursURL(time: String): String {
        val url =
            "http://v.juhe.cn/laohuangli/h?date=" + time + "&key=" + BuildConfig.JUHE_LAOHUANGLI_KEY
        return url
    }

    //    根据指定事件id获取指定事件详情信息
    fun getHistoryDescURL(id: String): String {
        return "http://v.juhe.cn/todayOnhistory/queryDetail?key=" + BuildConfig.JUHE_HISTORY_KEY + "&e_id=" + id
    }
}
