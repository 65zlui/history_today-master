package com.animee.todayhistory.ui

import com.animee.todayhistory.bean.HistoryDescBean
import io.reactivex.rxjava3.disposables.CompositeDisposable

class HistoryDescPresenter(private var view: HistoryDescContract.View?) : HistoryDescContract.Presenter {

    private val compositeDisposable = CompositeDisposable()

    override fun loadGet(id: String) {
        compositeDisposable.clear()
        val disposable = HistoryDescModel.getHistoryDesc(id)
            .subscribe(
                { bean -> view?.showResult(bean) },
                { throwable ->
                    val detail = throwable.message?.takeIf { it.isNotBlank() } ?: "网络异常，请稍后重试"
                    val errorBean = HistoryDescBean(
                        reason = "数据加载失败：$detail",
                        error_code = 1,
                        result = emptyList()
                    )
                    view?.showResult(errorBean)
                }
            )
        compositeDisposable.add(disposable)
    }

    fun onDestroy() {
        if (!compositeDisposable.isDisposed) {
            compositeDisposable.dispose()
        }
        view = null
    }
}
