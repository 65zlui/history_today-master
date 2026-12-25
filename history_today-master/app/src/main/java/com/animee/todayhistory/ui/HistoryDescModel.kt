package com.animee.todayhistory.ui

import com.animee.todayhistory.BuildConfig
import com.animee.todayhistory.bean.HistoryDescBean
import com.animee.todayhistory.network.RetrofitClient
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Observable

object HistoryDescModel {
    private val HISTORY_KEY: String = BuildConfig.JUHE_HISTORY_KEY

    fun getHistoryDesc(id: String): Observable<HistoryDescBean> {
        return RetrofitClient.getApiService()
            .getHistoryDesc(id, HISTORY_KEY)
            .observeOn(AndroidSchedulers.mainThread())
    }
}
