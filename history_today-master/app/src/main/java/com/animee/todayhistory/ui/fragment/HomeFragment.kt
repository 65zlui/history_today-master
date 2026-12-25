package com.animee.todayhistory.ui.fragment

import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.util.Log
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.animee.todayhistory.MainActivity
import com.animee.todayhistory.MainContract
import com.animee.todayhistory.MainModel
import com.animee.todayhistory.MainPresenter
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.LaoHuangliBean
import com.animee.todayhistory.bean.LaoHuangliHoursBean
import com.animee.todayhistory.data.CheckInStore
import com.animee.todayhistory.data.DailyDataCache
import com.animee.todayhistory.databinding.FragmentHomeBinding
import com.animee.todayhistory.databinding.ItemShichenChipBinding
import com.animee.todayhistory.databinding.MainHeaderviewBinding
import com.animee.todayhistory.network.RetrofitClient
import com.animee.todayhistory.poster.PosterData
import com.animee.todayhistory.poster.PosterPreviewDialog
import com.animee.todayhistory.poster.PosterRenderer
import com.animee.todayhistory.ui.HistoryActivity
import com.animee.todayhistory.ui.HistoryAdapter
import com.animee.todayhistory.ui.HistoryDescActivity
import com.animee.todayhistory.ui.widget.AlmanacDatePickerDialog
import com.animee.todayhistory.util.DailyPoetryHelper
import com.animee.todayhistory.util.ShichenHelper
import com.animee.todayhistory.util.SolarTermAndFestivalHelper
import com.animee.todayhistory.widget.TodayHistoryWidgetProvider
import com.animee.todayhistory.widget.WidgetDataStore
import com.squareup.picasso.Picasso
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import io.reactivex.rxjava3.schedulers.Schedulers
import java.util.Calendar
import kotlin.math.abs

/**
 * 底部「黄历」Tab：保留原有 XML ListView、老黄历、每日一签、时辰吉凶、历史精选与左右滑切日期
 */
class HomeFragment : Fragment(), View.OnClickListener, MainContract.MainView {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var headerBinding: MainHeaderviewBinding

    private val mDatas = mutableListOf<HistoryBean.ResultBean>()
    private lateinit var adapter: HistoryAdapter
    private var presenter: MainPresenter? = null
    private val posterDisposables = CompositeDisposable()

    var currentHistoryBean: HistoryBean? = null
        private set
    var currentHuangLiBean: LaoHuangliBean? = null
        private set

    private lateinit var swipeDetector: GestureDetector
    private var hasHuangLiError = false
    private var hasHistoryError = false
    private var touchStartedInShichen = false

    private val shichenList = mutableListOf<LaoHuangliHoursBean.ResultBean>()
    private var selectedShichenIndex = -1
    private var currentShichenIndex = -1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val ctx = requireContext()

        adapter = HistoryAdapter(ctx, mDatas) { item ->
            // 这里可以处理收藏逻辑，暂留
        }
        binding.mainLv.adapter = adapter

        addHeaderAndFooterView()

        binding.mainLv.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            val dataPosition = position - binding.mainLv.headerViewsCount
            if (dataPosition in mDatas.indices) {
                val intent = Intent(ctx, HistoryDescActivity::class.java)
                intent.putExtra("hisId", mDatas[dataPosition].e_id)
                intent.putExtra("hisDate", mDatas[dataPosition].date)
                startActivity(intent)
            }
        }

        presenter = MainPresenter(this)
        val checkInState = CheckInStore.checkInToday(ctx)
        headerBinding.mainHeaderTvCheckin.text = "连续打卡 ${checkInState.streakDays} 天"
        headerBinding.mainHeaderTvCheckin.setOnClickListener {
            val s = CheckInStore.getState(requireContext())
            Toast.makeText(
                requireContext(),
                "已连续打卡 ${s.streakDays} 天 · 累计翻历 ${s.totalDays} 天",
                Toast.LENGTH_SHORT
            ).show()
        }

        initSwipeDetector()
        loadCurrentDateData(forceRefresh = false)
    }

    override fun onDestroyView() {
        presenter?.onDestroy()
        presenter = null
        posterDisposables.clear()
        _binding = null
        super.onDestroyView()
    }

    fun scrollToTop() {
        if (_binding != null) {
            binding.mainLv.smoothScrollToPosition(0)
        }
    }

    fun handleDispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!isAdded || _binding == null || !::swipeDetector.isInitialized) return false
        if (ev.action == MotionEvent.ACTION_DOWN) {
            touchStartedInShichen = isTouchInsideShichen(ev)
        }
        return swipeDetector.onTouchEvent(ev)
    }

    private fun isTouchInsideShichen(ev: MotionEvent): Boolean {
        if (!::headerBinding.isInitialized || headerBinding.mainHeaderShichenScroll.visibility != View.VISIBLE) return false
        val rect = Rect()
        headerBinding.mainHeaderShichenScroll.getGlobalVisibleRect(rect)
        return rect.contains(ev.rawX.toInt(), ev.rawY.toInt())
    }

    private fun initSwipeDetector() {
        val ctx = requireContext()
        val minSwipePx = 110 * ctx.resources.displayMetrics.density
        val minVelocity = 300 * ctx.resources.displayMetrics.density
        swipeDetector = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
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
                    val safeCtx = context ?: return false
                    val delta = if (dx < 0) 1 else -1
                    val (y, m, d) = MainModel.shiftDay(delta)
                    Toast.makeText(
                        safeCtx,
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

    private fun addHeaderAndFooterView() {
        headerBinding = MainHeaderviewBinding.inflate(layoutInflater)
        initHeaderListeners()
        binding.mainLv.addHeaderView(headerBinding.root)

        val footerView = layoutInflater.inflate(R.layout.main_footer, null)
        footerView.tag = "footer"
        footerView.setOnClickListener(this)
        binding.mainLv.addFooterView(footerView)
    }

    private fun initHeaderListeners() {
        headerBinding.mainHeaderBtnCalendar.setOnClickListener {
            popCalendarDialog()
        }
        headerBinding.mainHeaderBtnPoster.setOnClickListener {
            openPosterPreview()
        }
        headerBinding.mainHeaderRetryBtn.setOnClickListener {
            loadCurrentDateData(forceRefresh = true)
        }
    }

    private fun loadCurrentDateData(forceRefresh: Boolean) {
        val ctx = context ?: return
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

        val cachedHl = if (!forceRefresh) DailyDataCache.getHuangLi(ctx, hlDate) else null
        if (cachedHl != null) {
            getHuangLiSuccess(cachedHl)
        } else {
            presenter?.getHuangLi()
        }

        val cachedHours = if (!forceRefresh) DailyDataCache.getHuangLiHours(ctx, hlDate) else null
        if (cachedHours != null) {
            getHuangLiHoursSuccess(cachedHours)
        } else {
            presenter?.getHuangLiHours()
        }

        val cachedHistory = if (!forceRefresh) DailyDataCache.getHistory(ctx, hisDate) else null
        if (cachedHistory != null) {
            getHistorySuccess(cachedHistory)
        } else {
            presenter?.getHistory()
        }
    }

    private fun updateDateDecorations(year: Int, month: Int, day: Int, yinli: String?) {
        val quote = DailyPoetryHelper.quoteForDate(month, day)
        headerBinding.mainHeaderPoetryText.text = quote.text
        headerBinding.mainHeaderPoetrySource.text = "—— ${quote.source}"

        val tags = SolarTermAndFestivalHelper.getDayTags(year, month, day, yinli)
        if (tags.isNotEmpty()) {
            headerBinding.mainHeaderTvFestival.text = tags.joinToString(" · ")
            headerBinding.mainHeaderTvFestival.visibility = View.VISIBLE
        } else {
            headerBinding.mainHeaderTvFestival.visibility = View.GONE
        }
    }

    private fun updateErrorBanner() {
        if (hasHuangLiError || hasHistoryError) {
            headerBinding.mainHeaderErrorBanner.visibility = View.VISIBLE
            headerBinding.mainHeaderErrorTv.text = when {
                hasHuangLiError && hasHistoryError -> "黄历与历史加载失败，请检查网络"
                hasHuangLiError -> "老黄历加载失败，请重试"
                else -> "历史事件加载失败，请重试"
            }
        } else {
            headerBinding.mainHeaderErrorBanner.visibility = View.GONE
        }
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
            val intent = Intent(requireContext(), HistoryActivity::class.java)
            currentHistoryBean?.let {
                val bundle = Bundle().apply {
                    putSerializable("history", it)
                }
                intent.putExtras(bundle)
            }
            startActivity(intent)
        }
    }

    private fun popCalendarDialog() {
        val ctx = context ?: return
        val calendar = Calendar.getInstance()
        val parts = MainModel.getLaohuangliDate().split("-")
        val initYear = parts.getOrNull(0)?.toIntOrNull() ?: calendar.get(Calendar.YEAR)
        val initMonth = parts.getOrNull(1)?.toIntOrNull() ?: (calendar.get(Calendar.MONTH) + 1)
        val initDay = parts.getOrNull(2)?.toIntOrNull() ?: calendar.get(Calendar.DAY_OF_MONTH)

        AlmanacDatePickerDialog(
            ctx,
            initYear,
            initMonth,
            initDay
        ) { year, monthZeroBased, dayOfMonth ->
            presenter?.updateTime(year, monthZeroBased, dayOfMonth)
            loadCurrentDateData(forceRefresh = false)
        }.show()
    }

    private fun openPosterPreview() {
        val ctx = context ?: return
        val result = currentHuangLiBean?.result
        if (result == null) {
            Toast.makeText(ctx, "黄历数据还在加载，请稍后再试", Toast.LENGTH_SHORT).show()
            return
        }
        val parts = MainModel.getLaohuangliDate().split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val month = parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
        val day = parts.getOrNull(2)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val event = currentHistoryBean?.result?.firstOrNull()

        fun buildData(content: String?) = PosterData.create(
            year = year, month = month, day = day,
            yinli = result.yinli, yi = result.yi, ji = result.ji, chongsha = result.chongsha,
            eventDate = event?.date, eventTitle = event?.title, eventContent = content
        )

        val eventId = event?.e_id
        if (eventId.isNullOrBlank()) {
            PosterPreviewDialog(ctx, PosterRenderer.render(buildData(null))).show()
            return
        }

        Toast.makeText(ctx, "正在生成海报…", Toast.LENGTH_SHORT).show()
        posterDisposables.clear()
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
                    val act = activity ?: return@subscribe
                    if (act.isFinishing || act.isDestroyed) return@subscribe
                    PosterPreviewDialog(act, PosterRenderer.render(buildData(content), photo)).show()
                }
        )
    }

    // ===== MainContract.MainView implementations =====

    override fun getHuangLiSuccess(bean: LaoHuangliBean) {
        val ctx = context ?: return
        if (bean.error_code != 0 || bean.result == null) {
            hasHuangLiError = true
            updateErrorBanner()
            return
        }
        hasHuangLiError = false
        updateErrorBanner()
        DailyDataCache.saveHuangLi(ctx, MainModel.getLaohuangliDate(), bean)

        currentHuangLiBean = bean
        val resultBean = bean.result
        val yangliArr = resultBean.yangli?.split("-") ?: return
        if (yangliArr.size < 3) return
        val y = yangliArr[0].toIntOrNull() ?: return
        val m = yangliArr[1].toIntOrNull() ?: return
        val d = yangliArr[2].toIntOrNull() ?: return
        val weekLabel = getWeek(y, m, d)
        
        // DataBinding: 设置变量，XML 会自动刷新大部分 UI
        headerBinding.hl = resultBean
        headerBinding.week = weekLabel
        headerBinding.day = yangliArr[2]
        headerBinding.executePendingBindings()

        updateDateDecorations(y, m, d, resultBean.yinli)

        if (MainModel.isSelectedDateToday() && bean.error_code == 0) {
            WidgetDataStore.saveHuangLi(ctx, bean)
            TodayHistoryWidgetProvider.updateAllWidgets(ctx)
        }
        (activity as? MainActivity)?.onHomeDataUpdated()
    }

    override fun getHuangLiError(throwable: Throwable) {
        Log.e("HomeFragment", "LaoHuangLi error", throwable)
        if (_binding == null || !isAdded) return
        hasHuangLiError = true
        updateErrorBanner()
    }

    override fun getHistorySuccess(bean: HistoryBean) {
        val ctx = context ?: return
        if (bean.error_code != 0 || bean.result.isNullOrEmpty()) {
            hasHistoryError = true
            updateErrorBanner()
            return
        }
        hasHistoryError = false
        updateErrorBanner()
        DailyDataCache.saveHistory(ctx, MainModel.getHistoryDate(), bean)

        currentHistoryBean = bean
        mDatas.clear()
        bean.result.let { list ->
            for (i in 0 until minOf(5, list.size)) {
                mDatas.add(list[i])
            }
        }
        adapter.notifyDataSetChanged()

        if (MainModel.isSelectedDateToday()) {
            WidgetDataStore.saveTopHistory(ctx, bean)
            TodayHistoryWidgetProvider.updateAllWidgets(ctx)
        }
        (activity as? MainActivity)?.onHomeDataUpdated()
    }

    override fun getHistoryError(throwable: Throwable) {
        Log.e("HomeFragment", "TodayInHistory error", throwable)
        if (_binding == null || !isAdded) return
        hasHistoryError = true
        updateErrorBanner()
    }

    override fun getHuangLiHoursSuccess(bean: LaoHuangliHoursBean) {
        val ctx = context ?: return
        val list = bean.result
        if (bean.error_code != 0 || list.isNullOrEmpty()) {
            headerBinding.mainHeaderShichenSection.visibility = View.GONE
            return
        }
        DailyDataCache.saveHuangLiHours(ctx, MainModel.getLaohuangliDate(), bean)

        shichenList.clear()
        shichenList.addAll(list)
        headerBinding.mainHeaderShichenSection.visibility = View.VISIBLE

        val isToday = ShichenHelper.isTodayDate(MainModel.getLaohuangliDate())
        currentShichenIndex = if (isToday) ShichenHelper.findCurrentShichenIndex(shichenList) else -1
        selectedShichenIndex = if (currentShichenIndex in shichenList.indices) currentShichenIndex else 0

        renderShichenChips()
        renderShichenDetail(selectedShichenIndex)

        val targetIndex = selectedShichenIndex
        headerBinding.mainHeaderShichenScroll.post {
            if (_binding == null || !isAdded) return@post
            val targetView = headerBinding.mainHeaderShichenContainer.getChildAt(targetIndex)
            if (targetView != null) {
                val scrollX = (targetView.left - (headerBinding.mainHeaderShichenScroll.width - targetView.width) / 2)
                    .coerceAtLeast(0)
                headerBinding.mainHeaderShichenScroll.smoothScrollTo(scrollX, 0)
            }
        }
    }

    override fun getHuangLiHoursError(throwable: Throwable) {
        Log.e("HomeFragment", "HuangLiHours error", throwable)
        if (!isAdded) return
        headerBinding.mainHeaderShichenSection.visibility = View.GONE
    }

    private fun renderShichenChips() {
        val ctx = context ?: return
        headerBinding.mainHeaderShichenContainer.removeAllViews()
        val fireRed = ContextCompat.getColor(ctx, R.color.fireRed)

        for (i in shichenList.indices) {
            val item = shichenList[i]
            val display = ShichenHelper.parseDisplay(item.hours)
            val chipBinding = ItemShichenChipBinding.inflate(layoutInflater, headerBinding.mainHeaderShichenContainer, false)

            chipBinding.chipShichenName.text = display.name
            chipBinding.chipShichenTime.text = if (display.timeRange.isNotEmpty()) display.timeRange else item.hours.orEmpty()

            val isSelected = i == selectedShichenIndex
            val isCurrent = i == currentShichenIndex
            chipBinding.root.setBackgroundResource(
                if (isSelected) R.drawable.shichen_chip_selected else R.drawable.shichen_chip_normal
            )
            chipBinding.chipShichenName.setTextColor(if (isSelected) Color.WHITE else fireRed)
            chipBinding.chipShichenTime.setTextColor(if (isSelected) Color.parseColor("#FFF0DF") else Color.parseColor("#6D5A4B"))
            chipBinding.chipShichenBadge.visibility = if (isCurrent) View.VISIBLE else View.INVISIBLE
            chipBinding.chipShichenBadge.setTextColor(if (isSelected) Color.parseColor("#FFE4B5") else fireRed)

            chipBinding.root.setOnClickListener {
                if (selectedShichenIndex != i) {
                    selectedShichenIndex = i
                    renderShichenChips()
                    renderShichenDetail(i)
                }
            }
            headerBinding.mainHeaderShichenContainer.addView(chipBinding.root)
        }
    }

    private fun renderShichenDetail(index: Int) {
        val item = shichenList.getOrNull(index) ?: return
        val display = ShichenHelper.parseDisplay(item.hours)
        val rangeText = if (display.timeRange.isNotEmpty()) " ${display.timeRange}" else ""
        headerBinding.mainHeaderShichenTitle.text = "${display.name}$rangeText"
        headerBinding.mainHeaderShichenDes.text = if (!item.des.isNullOrBlank()) item.des else "暂无该时辰解释"
        headerBinding.mainHeaderShichenYi.text = if (!item.yi.isNullOrBlank()) item.yi else "无"
        headerBinding.mainHeaderShichenJi.text = if (!item.ji.isNullOrBlank()) item.ji else "无"

        headerBinding.mainHeaderShichenCurrentTag.text = when {
            index == currentShichenIndex -> "当前时辰"
            currentShichenIndex >= 0 -> "点击时间条切换 · 高亮为当前"
            else -> "已选日期时辰"
        }
    }
}
