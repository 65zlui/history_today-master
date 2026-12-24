package com.animee.todayhistory

import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.util.Log
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.LaoHuangliBean
import com.animee.todayhistory.bean.LaoHuangliHoursBean
import com.animee.todayhistory.data.CheckInStore
import com.animee.todayhistory.data.DailyDataCache
import com.animee.todayhistory.network.RetrofitClient
import com.animee.todayhistory.poster.PosterData
import com.animee.todayhistory.poster.PosterPreviewDialog
import com.animee.todayhistory.poster.PosterRenderer
import com.animee.todayhistory.ui.HistoryActivity
import com.animee.todayhistory.ui.HistoryAdapter
import com.animee.todayhistory.ui.HistoryDescActivity
import com.animee.todayhistory.ui.InsightActivity
import com.animee.todayhistory.ui.MineActivity
import com.animee.todayhistory.ui.widget.AlmanacDatePickerDialog
import com.animee.todayhistory.ui.widget.AlmanacNavTab
import com.animee.todayhistory.ui.widget.FloatingAlmanacNavBar
import com.animee.todayhistory.util.DailyPoetryHelper
import com.animee.todayhistory.util.EraFilterHelper.HistoryFilter
import com.animee.todayhistory.util.ShichenHelper
import com.animee.todayhistory.util.SolarTermAndFestivalHelper
import com.animee.todayhistory.widget.TodayHistoryWidgetProvider
import com.animee.todayhistory.widget.WidgetDataStore
import com.squareup.picasso.Picasso
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import java.util.*
import kotlin.math.abs

class MainActivity : AppCompatActivity(), View.OnClickListener, MainContract.MainView {

    private lateinit var mainLv: ListView
    private val mDatas = mutableListOf<HistoryBean.ResultBean>()
    private lateinit var adapter: HistoryAdapter
    private var historyBean: HistoryBean? = null
    private var huangLiBean: LaoHuangliBean? = null
    private var presenter: MainPresenter? = null
    private val posterDisposables = CompositeDisposable()

    // Header views
    private lateinit var yinliTv: TextView
    private lateinit var dayTv: TextView
    private lateinit var weekTv: TextView
    private lateinit var yangliTv: TextView
    private lateinit var baijiTv: TextView
    private lateinit var wuxingTv: TextView
    private lateinit var chongshaTv: TextView
    private lateinit var jishenTv: TextView
    private lateinit var xiongshenTv: TextView
    private lateinit var yiTv: TextView
    private lateinit var jiTv: TextView
    private lateinit var festivalTv: TextView
    private lateinit var checkInTv: TextView
    private lateinit var poetryTextTv: TextView
    private lateinit var poetrySourceTv: TextView
    private lateinit var errorBanner: LinearLayout
    private lateinit var errorTv: TextView
    private lateinit var swipeDetector: GestureDetector
    private var hasHuangLiError = false
    private var hasHistoryError = false
    private var touchStartedInShichen = false

    // Shichen timeline views
    private lateinit var shichenSection: LinearLayout
    private lateinit var shichenCurrentTagTv: TextView
    private lateinit var shichenTitleTv: TextView
    private lateinit var shichenDesTv: TextView
    private lateinit var shichenYiTv: TextView
    private lateinit var shichenJiTv: TextView
    private lateinit var shichenScroll: HorizontalScrollView
    private lateinit var shichenContainer: LinearLayout
    private val shichenList = mutableListOf<LaoHuangliHoursBean.ResultBean>()
    private var selectedShichenIndex = -1
    private var currentShichenIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        initViews()
        addHeaderAndFooterView()

        mainLv.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val dataPosition = position - mainLv.headerViewsCount
            if (dataPosition in mDatas.indices) {
                val intent = Intent(this, HistoryDescActivity::class.java)
                intent.putExtra("hisId", mDatas[dataPosition].e_id)
                intent.putExtra("hisDate", mDatas[dataPosition].date)
                startActivity(intent)
            }
        }

        presenter = MainPresenter(this)
        val checkInState = CheckInStore.checkInToday(this)
        checkInTv.text = "连续打卡 ${checkInState.streakDays} 天"
        checkInTv.setOnClickListener {
            val s = CheckInStore.getState(this)
            Toast.makeText(
                this,
                "已连续打卡 ${s.streakDays} 天 · 累计翻历 ${s.totalDays} 天",
                Toast.LENGTH_SHORT
            ).show()
        }
        initSwipeDetector()
        loadCurrentDateData(forceRefresh = false)
    }

    private fun initSwipeDetector() {
        val minSwipePx = 110 * resources.displayMetrics.density
        val minVelocity = 300 * resources.displayMetrics.density
        swipeDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (e1 == null || touchStartedInShichen) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (abs(dx) > minSwipePx && abs(dx) > abs(dy) * 1.8f && abs(velocityX) > minVelocity) {
                    val delta = if (dx < 0) 1 else -1
                    val (y, m, d) = MainModel.shiftDay(delta)
                    Toast.makeText(
                        this@MainActivity,
                        String.format("%04d年%02d月%02d日", y, m, d),
                        Toast.LENGTH_SHORT
                    ).show()
                    loadCurrentDateData(forceRefresh = false)
                    return true
                }
                return false
            }
        })
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.action == MotionEvent.ACTION_DOWN) {
            touchStartedInShichen = isTouchInsideView(shichenScroll, ev)
        }
        swipeDetector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    private fun isTouchInsideView(view: View, ev: MotionEvent): Boolean {
        if (!::shichenScroll.isInitialized || view.visibility != View.VISIBLE) return false
        val rect = Rect()
        view.getGlobalVisibleRect(rect)
        return rect.contains(ev.rawX.toInt(), ev.rawY.toInt())
    }

    private fun loadCurrentDateData(forceRefresh: Boolean) {
        hasHuangLiError = false
        hasHistoryError = false
        updateErrorBanner()

        val hlDate = MainModel.getLaohuangliDate()
        val hisDate = MainModel.getHistoryDate()

        val dateParts = hlDate.split("-")
        val decYear = dateParts.getOrNull(0)?.toIntOrNull()
        val decMonth = dateParts.getOrNull(1)?.toIntOrNull()
        val decDay = dateParts.getOrNull(2)?.toIntOrNull()
        if (decYear != null && decMonth != null && decDay != null) {
            updateDateDecorations(decYear, decMonth, decDay, null)
        }

        val cachedHl = if (!forceRefresh) DailyDataCache.getHuangLi(this, hlDate) else null
        if (cachedHl != null) {
            getHuangLiSuccess(cachedHl)
        } else {
            presenter?.getHuangLi()
        }

        val cachedHours = if (!forceRefresh) DailyDataCache.getHuangLiHours(this, hlDate) else null
        if (cachedHours != null) {
            getHuangLiHoursSuccess(cachedHours)
        } else {
            presenter?.getHuangLiHours()
        }

        val cachedHistory = if (!forceRefresh) DailyDataCache.getHistory(this, hisDate) else null
        if (cachedHistory != null) {
            getHistorySuccess(cachedHistory)
        } else {
            presenter?.getHistory()
        }
    }

    private fun updateDateDecorations(year: Int, month: Int, day: Int, yinli: String?) {
        val quote = DailyPoetryHelper.quoteForDate(month, day)
        poetryTextTv.text = quote.text
        poetrySourceTv.text = "—— ${quote.source}"

        val tags = SolarTermAndFestivalHelper.getDayTags(year, month, day, yinli)
        if (tags.isNotEmpty()) {
            festivalTv.text = tags.joinToString(" · ")
            festivalTv.visibility = View.VISIBLE
        } else {
            festivalTv.visibility = View.GONE
        }
    }

    private fun updateErrorBanner() {
        if (hasHuangLiError || hasHistoryError) {
            errorBanner.visibility = View.VISIBLE
            errorTv.text = when {
                hasHuangLiError && hasHistoryError -> "黄历与历史加载失败，请检查网络"
                hasHuangLiError -> "老黄历加载失败，请重试"
                else -> "历史事件加载失败，请重试"
            }
        } else {
            errorBanner.visibility = View.GONE
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter?.onDestroy()
        posterDisposables.dispose()
    }

    private fun initViews() {
        mainLv = findViewById(R.id.main_lv)
        adapter = HistoryAdapter(this, mDatas)
        mainLv.adapter = adapter

        val bottomNav = findViewById<ComposeView>(R.id.main_bottom_nav)
        bottomNav.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        bottomNav.setContent {
            MaterialTheme {
                FloatingAlmanacNavBar(
                    selectedTab = AlmanacNavTab.HOME,
                    onSelectTab = { tab ->
                        when (tab) {
                            AlmanacNavTab.HOME -> mainLv.smoothScrollToPosition(0)
                            AlmanacNavTab.FAVORITES -> {
                                val intent = Intent(this, HistoryActivity::class.java).apply {
                                    putExtra(HistoryActivity.EXTRA_INITIAL_FILTER, HistoryFilter.FAVORITES.name)
                                    historyBean?.let { putExtra("history", it) }
                                }
                                startActivity(intent)
                            }
                            AlmanacNavTab.INSIGHT -> openInsightPage()
                            AlmanacNavTab.MINE -> startActivity(Intent(this, MineActivity::class.java))
                        }
                    }
                )
            }
        }
    }

    private fun addHeaderAndFooterView() {
        val headerView = LayoutInflater.from(this).inflate(R.layout.main_headerview, null)
        initHeaderView(headerView)
        mainLv.addHeaderView(headerView)

        val footerView = LayoutInflater.from(this).inflate(R.layout.main_footer, null)
        footerView.tag = "footer"
        footerView.setOnClickListener(this)
        mainLv.addFooterView(footerView)
    }

    private fun initHeaderView(headerView: View) {
        yinliTv = headerView.findViewById(R.id.main_header_tv_nongli)
        dayTv = headerView.findViewById(R.id.main_header_tv_day)
        weekTv = headerView.findViewById(R.id.main_header_tv_week)
        yangliTv = headerView.findViewById(R.id.main_header_tv_yangli)
        baijiTv = headerView.findViewById(R.id.main_header_tv_baiji)
        wuxingTv = headerView.findViewById(R.id.main_header_tv_wuxing)
        chongshaTv = headerView.findViewById(R.id.main_header_tv_chongsha)
        jishenTv = headerView.findViewById(R.id.main_header_tv_jishen)
        xiongshenTv = headerView.findViewById(R.id.main_header_tv_xiongshen)
        yiTv = headerView.findViewById(R.id.main_header_tv_yi)
        jiTv = headerView.findViewById(R.id.main_header_tv_ji)
        festivalTv = headerView.findViewById(R.id.main_header_tv_festival)
        checkInTv = headerView.findViewById(R.id.main_header_tv_checkin)
        poetryTextTv = headerView.findViewById(R.id.main_header_poetry_text)
        poetrySourceTv = headerView.findViewById(R.id.main_header_poetry_source)
        headerView.findViewById<TextView>(R.id.main_header_btn_calendar).setOnClickListener {
            popCalendarDialog()
        }
        headerView.findViewById<TextView>(R.id.main_header_btn_poster).setOnClickListener {
            openPosterPreview()
        }
        errorBanner = headerView.findViewById(R.id.main_header_error_banner)
        errorTv = headerView.findViewById(R.id.main_header_error_tv)
        headerView.findViewById<TextView>(R.id.main_header_retry_btn).setOnClickListener {
            loadCurrentDateData(forceRefresh = true)
        }

        shichenSection = headerView.findViewById(R.id.main_header_shichen_section)
        shichenCurrentTagTv = headerView.findViewById(R.id.main_header_shichen_current_tag)
        shichenTitleTv = headerView.findViewById(R.id.main_header_shichen_title)
        shichenDesTv = headerView.findViewById(R.id.main_header_shichen_des)
        shichenYiTv = headerView.findViewById(R.id.main_header_shichen_yi)
        shichenJiTv = headerView.findViewById(R.id.main_header_shichen_ji)
        shichenScroll = headerView.findViewById(R.id.main_header_shichen_scroll)
        shichenContainer = headerView.findViewById(R.id.main_header_shichen_container)
    }

    private fun getWeek(year: Int, month: Int, day: Int): String {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day)
        val weeks = arrayOf("星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六")
        val index = cal.get(Calendar.DAY_OF_WEEK) - 1
        return weeks[if (index < 0) 0 else index]
    }

    override fun onClick(v: View?) {
        if (v?.tag == "footer") {
            val intent = Intent(this, HistoryActivity::class.java)
            historyBean?.let {
                val bundle = Bundle().apply {
                    putSerializable("history", it)
                }
                intent.putExtras(bundle)
            }
            startActivity(intent)
        }
    }

    private fun popCalendarDialog() {
        val calendar = Calendar.getInstance()
        val parts = MainModel.getLaohuangliDate().split("-")
        val initYear = parts.getOrNull(0)?.toIntOrNull() ?: calendar.get(Calendar.YEAR)
        val initMonth = parts.getOrNull(1)?.toIntOrNull() ?: (calendar.get(Calendar.MONTH) + 1)
        val initDay = parts.getOrNull(2)?.toIntOrNull() ?: calendar.get(Calendar.DAY_OF_MONTH)

        AlmanacDatePickerDialog(
            this,
            initYear,
            initMonth,
            initDay
        ) { year, monthZeroBased, dayOfMonth ->
            presenter?.UpdateTime(year, monthZeroBased, dayOfMonth)
            loadCurrentDateData(forceRefresh = false)
        }.show()
    }

    // ===== MainContract.MainView implementations =====

    private fun openPosterPreview() {
        val result = huangLiBean?.result
        if (result == null) {
            Toast.makeText(this, "黄历数据还在加载，请稍后再试", Toast.LENGTH_SHORT).show()
            return
        }
        val parts = MainModel.getLaohuangliDate().split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val month = parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
        val day = parts.getOrNull(2)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val event = historyBean?.result?.firstOrNull()

        fun buildData(content: String?) = PosterData.create(
            year = year, month = month, day = day,
            yinli = result.yinli, yi = result.yi, ji = result.ji, chongsha = result.chongsha,
            eventDate = event?.date, eventTitle = event?.title, eventContent = content
        )

        val eventId = event?.e_id
        if (eventId.isNullOrBlank()) {
            PosterPreviewDialog(this, PosterRenderer.render(buildData(null))).show()
            return
        }

        // 拉取首条事件详情，补齐正文摘要和配图；失败则降级为仅标题海报
        Toast.makeText(this, "正在生成海报…", Toast.LENGTH_SHORT).show()
        posterDisposables.add(
            RetrofitClient.getApiService().getHistoryDesc(eventId, MainPresenter.HISTORY_KEY)
                .subscribeOn(Schedulers.io())
                .map { bean ->
                    val item = bean.result?.firstOrNull()
                    val picUrl = item?.picUrl?.firstOrNull { !it.url.isNullOrBlank() }?.url
                    val photo = try {
                        if (picUrl != null) Picasso.get().load(picUrl).resize(600, 600).centerCrop().get() else null
                    } catch (_: Exception) {
                        null
                    }
                    Pair(item?.content, photo)
                }
                .onErrorReturn { Pair(null, null) }
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe { (content, photo) ->
                    PosterPreviewDialog(this, PosterRenderer.render(buildData(content), photo)).show()
                }
        )
    }

    private fun openInsightPage() {
        val result = huangLiBean?.result
        val intent = Intent(this, InsightActivity::class.java).apply {
            putExtra(InsightActivity.EXTRA_DATE, MainModel.getLaohuangliDate())
            putExtra(InsightActivity.EXTRA_YINLI, result?.yinli.orEmpty())
            putExtra(InsightActivity.EXTRA_YI, result?.yi.orEmpty())
            putExtra(InsightActivity.EXTRA_JI, result?.ji.orEmpty())
            putExtra(InsightActivity.EXTRA_BAIJI, result?.baiji.orEmpty())
            putExtra(InsightActivity.EXTRA_CHONGSHA, result?.chongsha.orEmpty())
            putExtra(InsightActivity.EXTRA_JISHEN, result?.jishen.orEmpty())
            putExtra(InsightActivity.EXTRA_XIONGSHEN, result?.xiongshen.orEmpty())
            historyBean?.let { putExtra(InsightActivity.EXTRA_HISTORY, it) }
        }
        startActivity(intent)
    }

    override fun getHuangLiSuccess(bean: LaoHuangliBean) {
        if (bean.error_code != 0 || bean.result == null) {
            hasHuangLiError = true
            updateErrorBanner()
            return
        }
        hasHuangLiError = false
        updateErrorBanner()
        DailyDataCache.saveHuangLi(this, MainModel.getLaohuangliDate(), bean)

        huangLiBean = bean
        val resultBean = bean.result
        val yangliArr = resultBean.yangli?.split("-") ?: return
        if (yangliArr.size < 3) return
        val y = yangliArr[0].toIntOrNull() ?: return
        val m = yangliArr[1].toIntOrNull() ?: return
        val d = yangliArr[2].toIntOrNull() ?: return
        val week = getWeek(y, m, d)
        updateDateDecorations(y, m, d, resultBean.yinli)
        yinliTv.text = "农历 ${resultBean.yinli} (阴历)"
        yangliTv.text = "${yangliArr[0]}年${yangliArr[1]}月${yangliArr[2]}日 $week"
        dayTv.text = yangliArr[2]
        weekTv.text = week
        baijiTv.text = "彭祖百忌：${resultBean.baiji}"
        wuxingTv.text = "五行：${resultBean.wuxing}"
        chongshaTv.text = "冲煞：${resultBean.chongsha}"
        jishenTv.text = "吉神宜趋：${resultBean.jishen}"
        xiongshenTv.text = "凶神宜忌：${resultBean.xiongshen}"
        yiTv.text = "宜：${resultBean.yi}"
        jiTv.text = "忌：${resultBean.ji}"

        if (MainModel.isSelectedDateToday() && bean.error_code == 0) {
            WidgetDataStore.saveHuangLi(this, bean)
            TodayHistoryWidgetProvider.updateAllWidgets(this)
        }
    }

    override fun getHuangLiError(throwable: Throwable) {
        Log.e("MainActivity", "LaoHuangLi error", throwable)
        hasHuangLiError = true
        updateErrorBanner()
    }

    override fun getHistorySuccess(bean: HistoryBean) {
        if (bean.error_code != 0 || bean.result.isNullOrEmpty()) {
            hasHistoryError = true
            updateErrorBanner()
            return
        }
        hasHistoryError = false
        updateErrorBanner()
        DailyDataCache.saveHistory(this, MainModel.getHistoryDate(), bean)

        historyBean = bean
        mDatas.clear()
        bean.result.let { list ->
            for (i in 0 until minOf(5, list.size)) {
                mDatas.add(list[i])
            }
        }
        adapter.notifyDataSetChanged()

        if (MainModel.isSelectedDateToday()) {
            WidgetDataStore.saveTopHistory(this, bean)
            TodayHistoryWidgetProvider.updateAllWidgets(this)
        }
    }

    override fun getHistoryError(throwable: Throwable) {
        Log.e("MainActivity", "TodayInHistory error", throwable)
        hasHistoryError = true
        updateErrorBanner()
    }

    override fun getHuangLiHoursSuccess(bean: LaoHuangliHoursBean) {
        val list = bean.result
        if (bean.error_code != 0 || list.isNullOrEmpty()) {
            shichenSection.visibility = View.GONE
            return
        }
        DailyDataCache.saveHuangLiHours(this, MainModel.getLaohuangliDate(), bean)

        shichenList.clear()
        shichenList.addAll(list)
        shichenSection.visibility = View.VISIBLE

        val isToday = ShichenHelper.isTodayDate(MainModel.getLaohuangliDate())
        currentShichenIndex = if (isToday) ShichenHelper.findCurrentShichenIndex(shichenList) else -1
        selectedShichenIndex = if (currentShichenIndex in shichenList.indices) currentShichenIndex else 0

        renderShichenChips()
        renderShichenDetail(selectedShichenIndex)

        // 自动滚动到当前/选中的时辰
        shichenScroll.post {
            val targetView = shichenContainer.getChildAt(selectedShichenIndex)
            if (targetView != null) {
                val scrollX = (targetView.left - (shichenScroll.width - targetView.width) / 2)
                    .coerceAtLeast(0)
                shichenScroll.smoothScrollTo(scrollX, 0)
            }
        }
    }

    override fun getHuangLiHoursError(throwable: Throwable) {
        Log.e("MainActivity", "HuangLiHours error", throwable)
        shichenSection.visibility = View.GONE
    }

    private fun renderShichenChips() {
        val inflater = LayoutInflater.from(this)
        shichenContainer.removeAllViews()
        val fireRed = ContextCompat.getColor(this, R.color.fireRed)

        for (i in shichenList.indices) {
            val item = shichenList[i]
            val display = ShichenHelper.parseDisplay(item.hours)
            val chip = inflater.inflate(R.layout.item_shichen_chip, shichenContainer, false)
            val nameTv = chip.findViewById<TextView>(R.id.chip_shichen_name)
            val timeTv = chip.findViewById<TextView>(R.id.chip_shichen_time)
            val badgeTv = chip.findViewById<TextView>(R.id.chip_shichen_badge)

            nameTv.text = display.name
            timeTv.text = if (display.timeRange.isNotEmpty()) display.timeRange else item.hours.orEmpty()

            val isSelected = i == selectedShichenIndex
            val isCurrent = i == currentShichenIndex
            chip.setBackgroundResource(
                if (isSelected) R.drawable.shichen_chip_selected else R.drawable.shichen_chip_normal
            )
            nameTv.setTextColor(if (isSelected) Color.WHITE else fireRed)
            timeTv.setTextColor(if (isSelected) Color.parseColor("#FFF0DF") else Color.parseColor("#6D5A4B"))
            badgeTv.visibility = if (isCurrent) View.VISIBLE else View.INVISIBLE
            badgeTv.setTextColor(if (isSelected) Color.parseColor("#FFE4B5") else fireRed)

            chip.setOnClickListener {
                if (selectedShichenIndex != i) {
                    selectedShichenIndex = i
                    renderShichenChips()
                    renderShichenDetail(i)
                }
            }
            shichenContainer.addView(chip)
        }
    }

    private fun renderShichenDetail(index: Int) {
        val item = shichenList.getOrNull(index) ?: return
        val display = ShichenHelper.parseDisplay(item.hours)
        val rangeText = if (display.timeRange.isNotEmpty()) " ${display.timeRange}" else ""
        shichenTitleTv.text = "${display.name}$rangeText"
        shichenDesTv.text = if (!item.des.isNullOrBlank()) item.des else "暂无该时辰解释"
        shichenYiTv.text = if (!item.yi.isNullOrBlank()) item.yi else "无"
        shichenJiTv.text = if (!item.ji.isNullOrBlank()) item.ji else "无"

        shichenCurrentTagTv.text = when {
            index == currentShichenIndex -> "当前时辰"
            currentShichenIndex >= 0 -> "点击时间条切换 · 高亮为当前"
            else -> "已选日期时辰"
        }
    }
}
