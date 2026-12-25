package com.animee.todayhistory

import com.animee.todayhistory.BuildConfig
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.LaoHuangliBean
import com.animee.todayhistory.bean.LaoHuangliHoursBean
import com.animee.todayhistory.network.RetrofitClient
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.disposables.Disposable

class MainPresenter(private var mainView: MainContract.MainView?) : MainContract.Presenter {

    private val apiService = RetrofitClient.getApiService()
    private val compositeDisposable = CompositeDisposable()
    private var huangLiDisposable: Disposable? = null
    private var hoursDisposable: Disposable? = null
    private var historyDisposable: Disposable? = null

    init {
        if (MainModel.getLaohuangliDate().isEmpty()) {
            MainModel.getTime()
        }
    }

    override fun getHuangLi() {
        huangLiDisposable?.dispose()
        val date = MainModel.getLaohuangliDate()
        val disposable = apiService.getLaoHuangli(date, LAOHUANGLI_KEY)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { bean -> mainView?.getHuangLiSuccess(bean) },
                { throwable -> mainView?.getHuangLiError(throwable) }
            )
        huangLiDisposable = disposable
        compositeDisposable.add(disposable)
    }

    override fun getHuangLiHours() {
        hoursDisposable?.dispose()
        val date = MainModel.getLaohuangliDate()
        val disposable = apiService.getLaoHuangliHours(date, LAOHUANGLI_KEY)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { bean -> mainView?.getHuangLiHoursSuccess(bean) },
                { throwable -> mainView?.getHuangLiHoursError(throwable) }
            )
        hoursDisposable = disposable
        compositeDisposable.add(disposable)
    }

    override fun getHistory() {
        historyDisposable?.dispose()
        val date = MainModel.getHistoryDate()
        val disposable = apiService.getTodayHistory(date, HISTORY_KEY)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { bean -> mainView?.getHistorySuccess(bean) },
                { throwable -> mainView?.getHistoryError(throwable) }
            )
        historyDisposable = disposable
        compositeDisposable.add(disposable)
    }

    override fun updateTime(year: Int, month: Int, dayOfMonth: Int) {
        MainModel.updateTime(year, month, dayOfMonth)
    }

    override fun loadGet(his: String) {
        // no-op: kept for contract compatibility
    }

    fun onDestroy() {
        if (!compositeDisposable.isDisposed) {
            compositeDisposable.dispose()
        }
        mainView = null
    }

    companion object {
        internal val HISTORY_KEY: String = BuildConfig.JUHE_HISTORY_KEY
        internal val LAOHUANGLI_KEY: String = BuildConfig.JUHE_LAOHUANGLI_KEY
    }
}
