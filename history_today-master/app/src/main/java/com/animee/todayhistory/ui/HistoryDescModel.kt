package com.animee.todayhistory.ui

import com.animee.todayhistory.bean.HistoryDescBean
import com.animee.todayhistory.network.RetrofitClient
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.core.Observable

object HistoryDescModel {
    private const val HISTORY_KEY = "c53a9df1c3c9fe91a73bafea02234b18"

    fun getHistoryDesc(id: String): Observable<HistoryDescBean> {
        return RetrofitClient.getApiService()
            .getHistoryDesc(id, HISTORY_KEY)
            .observeOn(AndroidSchedulers.mainThread())
    }
}
