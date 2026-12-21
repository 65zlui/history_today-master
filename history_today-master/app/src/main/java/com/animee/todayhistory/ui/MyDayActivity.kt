package com.animee.todayhistory.ui

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.animee.todayhistory.MainPresenter
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.data.MyDayPrefs
import com.animee.todayhistory.network.RetrofitClient
import com.animee.todayhistory.ui.widget.AlmanacDatePickerDialog
import com.animee.todayhistory.util.MyDayHelper
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import java.util.Calendar

/**
 * 「我的那一天」生日 / 纪念日专属页面
 */
class MyDayActivity : AppCompatActivity() {

    private lateinit var savedScroll: HorizontalScrollView
    private lateinit var savedContainer: LinearLayout
    private lateinit var labelTv: TextView
    private lateinit var dateTv: TextView
    private lateinit var prefixTv: TextView
    private lateinit var daysTv: TextView
    private lateinit var daysUnitTv: TextView
    private lateinit var anniversaryTv: TextView

    private lateinit var nongliTv: TextView
    private lateinit var wuxingTv: TextView
    private lateinit var yiTv: TextView
    private lateinit var jiTv: TextView

    private lateinit var eventsTitleTv: TextView
    private lateinit var eventsStatusTv: TextView
    private lateinit var eventsContainer: LinearLayout

    private val apiService = RetrofitClient.getApiService()
    private val compositeDisposable = CompositeDisposable()

    private var selectedYear = 2000
    private var selectedMonth = 1 // 1..12
    private var selectedDay = 1
    private var currentLabel = "选定日期"
    private var activeSavedId: String? = null
    private var latestNongli: String = ""
    private var latestSameYearCount: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_day)

        bindViews()
        initInitialDate()
        renderSavedChips()
        renderHeroCard()
        fetchDayData()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!compositeDisposable.isDisposed) {
            compositeDisposable.dispose()
        }
    }

    private fun bindViews() {
        findViewById<ImageView>(R.id.my_day_back_iv).setOnClickListener { finish() }
        findViewById<TextView>(R.id.my_day_add_btn).setOnClickListener { openDatePicker(forNewSave = true) }
        findViewById<TextView>(R.id.my_day_pick_btn).setOnClickListener { openDatePicker(forNewSave = false) }
        findViewById<TextView>(R.id.my_day_save_btn).setOnClickListener { showSaveDialog() }
        findViewById<TextView>(R.id.my_day_share_btn).setOnClickListener { shareMyDay() }

        savedScroll = findViewById(R.id.my_day_saved_scroll)
        savedContainer = findViewById(R.id.my_day_saved_container)
        labelTv = findViewById(R.id.my_day_label_tv)
        dateTv = findViewById(R.id.my_day_date_tv)
        prefixTv = findViewById(R.id.my_day_prefix_tv)
        daysTv = findViewById(R.id.my_day_days_tv)
        daysUnitTv = findViewById(R.id.my_day_days_unit_tv)
        anniversaryTv = findViewById(R.id.my_day_anniversary_tv)

        nongliTv = findViewById(R.id.my_day_nongli_tv)
        wuxingTv = findViewById(R.id.my_day_wuxing_tv)
        yiTv = findViewById(R.id.my_day_yi_tv)
        jiTv = findViewById(R.id.my_day_ji_tv)

        eventsTitleTv = findViewById(R.id.my_day_events_title_tv)
        eventsStatusTv = findViewById(R.id.my_day_events_status_tv)
        eventsContainer = findViewById(R.id.my_day_events_container)
    }

    private fun initInitialDate() {
        val saved = MyDayPrefs.getAll(this)
        val lastId = MyDayPrefs.getLastSelectedId(this)
        val initial = saved.firstOrNull { it.id == lastId } ?: saved.firstOrNull()
        if (initial != null) {
            activeSavedId = initial.id
            currentLabel = initial.label
            selectedYear = initial.year
            selectedMonth = initial.month
            selectedDay = initial.day
        } else {
            val cal = Calendar.getInstance()
            selectedYear = cal.get(Calendar.YEAR) - 20
            selectedMonth = cal.get(Calendar.MONTH) + 1
            selectedDay = cal.get(Calendar.DAY_OF_MONTH)
            currentLabel = "我的那一天"
        }
    }

    private fun openDatePicker(forNewSave: Boolean) {
        AlmanacDatePickerDialog(
            this,
            selectedYear,
            selectedMonth,
            selectedDay
        ) { year, monthZeroBased, day ->
            selectedYear = year
            selectedMonth = monthZeroBased + 1
            selectedDay = day
            if (forNewSave) {
                activeSavedId = null
                currentLabel = "我的那一天"
                showSaveDialog()
            } else {
                activeSavedId = null
                currentLabel = "选定日期"
                renderSavedChips()
                renderHeroCard()
                fetchDayData()
            }
        }.show()
    }

    private fun showSaveDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_save_special_day, null)
        val dateHintTv = dialogView.findViewById<TextView>(R.id.save_day_date_tv)
        val labelEt = dialogView.findViewById<EditText>(R.id.save_day_label_et)
        val cancelBtn = dialogView.findViewById<TextView>(R.id.save_day_cancel_btn)
        val confirmBtn = dialogView.findViewById<TextView>(R.id.save_day_confirm_btn)

        dateHintTv.text = "${selectedYear}年${selectedMonth}月${selectedDay}日 ${MyDayHelper.getWeekLabel(selectedYear, selectedMonth, selectedDay)}"
        if (activeSavedId != null) {
            labelEt.setText(currentLabel)
            labelEt.setSelection(currentLabel.length)
        }

        val dialog = AlertDialog.Builder(this, R.style.AlmanacDialogTheme)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        cancelBtn.setOnClickListener { dialog.dismiss() }
        confirmBtn.setOnClickListener {
            val label = labelEt.text?.toString()?.trim().orEmpty()
            if (label.isEmpty()) {
                Toast.makeText(this, "请输入一个名字", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val item = MyDayPrefs.SpecialDay(
                id = activeSavedId ?: java.util.UUID.randomUUID().toString(),
                label = label,
                year = selectedYear,
                month = selectedMonth,
                day = selectedDay
            )
            MyDayPrefs.addOrUpdate(this, item)
            activeSavedId = item.id
            currentLabel = item.label
            renderSavedChips()
            renderHeroCard()
            fetchDayData()
            dialog.dismiss()
            Toast.makeText(this, "已保存「$label」", Toast.LENGTH_SHORT).show()
        }

        dialog.show()
    }

    private fun renderSavedChips() {
        val list = MyDayPrefs.getAll(this)
        if (list.isEmpty()) {
            savedScroll.visibility = View.GONE
            return
        }
        savedScroll.visibility = View.VISIBLE
        savedContainer.removeAllViews()
        val fireRed = ContextCompat.getColor(this, R.color.fireRed)
        val padH = dpToPx(12)
        val padV = dpToPx(6)
        val marginEnd = dpToPx(8)

        for (item in list) {
            val isSelected = item.id == activeSavedId
            val chip = TextView(this).apply {
                text = item.label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(padH, padV, padH, padV)
                setBackgroundResource(
                    if (isSelected) R.drawable.shichen_chip_selected else R.drawable.shichen_chip_normal
                )
                setTextColor(if (isSelected) Color.WHITE else fireRed)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    this.marginEnd = marginEnd
                }
                setOnClickListener {
                    activeSavedId = item.id
                    currentLabel = item.label
                    selectedYear = item.year
                    selectedMonth = item.month
                    selectedDay = item.day
                    MyDayPrefs.setLastSelectedId(this@MyDayActivity, item.id)
                    renderSavedChips()
                    renderHeroCard()
                    fetchDayData()
                }
                setOnLongClickListener {
                    AlertDialog.Builder(this@MyDayActivity, R.style.AlmanacDialogTheme)
                        .setTitle("删除纪念日")
                        .setMessage("确定删除「${item.label}」吗？")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("删除") { _, _ ->
                            MyDayPrefs.remove(this@MyDayActivity, item.id)
                            initInitialDate()
                            renderSavedChips()
                            renderHeroCard()
                            fetchDayData()
                        }
                        .show()
                    true
                }
            }
            savedContainer.addView(chip)
        }
    }

    private fun renderHeroCard() {
        labelTv.text = currentLabel
        val week = MyDayHelper.getWeekLabel(selectedYear, selectedMonth, selectedDay)
        dateTv.text = "${selectedYear}年${selectedMonth}月${selectedDay}日 $week"

        val diff = MyDayHelper.daysSince(selectedYear, selectedMonth, selectedDay)
        when {
            diff > 0 -> {
                prefixTv.text = "距今已过"
                daysTv.text = MyDayHelper.formatDaysCount(diff)
                daysUnitTv.visibility = View.VISIBLE
            }
            diff == 0L -> {
                prefixTv.text = "就在"
                daysTv.text = "今天"
                daysUnitTv.visibility = View.GONE
            }
            else -> {
                prefixTv.text = "距离那天还有"
                daysTv.text = MyDayHelper.formatDaysCount(diff)
                daysUnitTv.visibility = View.VISIBLE
            }
        }

        val untilNext = MyDayHelper.daysUntilNextAnniversary(selectedMonth, selectedDay)
        val years = MyDayHelper.fullYearsPassed(selectedYear, selectedMonth, selectedDay)
        val yearText = if (diff > 0 && years > 0) "已满 ${years} 周年 · " else ""
        anniversaryTv.text = if (untilNext == 0L) {
            "${yearText}就是今天，值得纪念！"
        } else {
            "${yearText}距下次纪念日还有 $untilNext 天"
        }

        eventsTitleTv.text = "${selectedYear}年 · ${selectedMonth}月${selectedDay}日 历史事件"
    }

    private fun fetchDayData() {
        val dateStr = String.format("%04d-%02d-%02d", selectedYear, selectedMonth, selectedDay)
        val historyDateStr = "$selectedMonth/$selectedDay"

        nongliTv.text = "正在查询当天黄历..."
        wuxingTv.text = ""
        yiTv.text = ""
        jiTv.text = ""
        latestNongli = ""

        eventsStatusTv.visibility = View.VISIBLE
        eventsStatusTv.text = "正在翻阅史料..."
        eventsContainer.removeAllViews()
        latestSameYearCount = 0

        val huangLiDisposable = apiService.getLaoHuangli(dateStr, MainPresenter.LAOHUANGLI_KEY)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { bean ->
                    val r = bean.result
                    if (bean.error_code == 0 && r != null) {
                        latestNongli = r.yinli.orEmpty()
                        nongliTv.text = "农历 ${r.yinli.orEmpty()}"
                        wuxingTv.text = "五行：${r.wuxing.orEmpty()}  ·  冲煞：${r.chongsha.orEmpty()}"
                        yiTv.text = "宜：${r.yi.orEmpty().ifBlank { "无" }}"
                        jiTv.text = "忌：${r.ji.orEmpty().ifBlank { "无" }}"
                    } else {
                        nongliTv.text = "该日期暂无老黄历数据（接口年份范围有限）"
                    }
                },
                {
                    nongliTv.text = "老黄历加载失败，请稍后重试"
                }
            )
        compositeDisposable.add(huangLiDisposable)

        val historyDisposable = apiService.getTodayHistory(historyDateStr, MainPresenter.HISTORY_KEY)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { bean ->
                    val list = bean.result.orEmpty()
                    if (bean.error_code != 0 || list.isEmpty()) {
                        eventsStatusTv.visibility = View.VISIBLE
                        eventsStatusTv.text = "未找到该日期的历史事件"
                        return@subscribe
                    }

                    val (sameYear, others) = MyDayHelper.splitBySameYear(list, selectedYear)
                    latestSameYearCount = sameYear.size
                    eventsStatusTv.visibility = View.VISIBLE
                    eventsStatusTv.text = if (sameYear.isNotEmpty()) {
                        "发现 ${sameYear.size} 件与你「同年今日」的历史事件"
                    } else {
                        "暂未收录 ${selectedYear} 年当天的事件，为你展示同月同日的 ${others.size} 件大事"
                    }

                    val ordered = mutableListOf<Pair<HistoryBean.ResultBean, Boolean>>()
                    sameYear.forEach { ordered.add(it to true) }
                    others.take(12).forEach { ordered.add(it to false) }
                    renderEventCards(ordered)
                },
                {
                    eventsStatusTv.visibility = View.VISIBLE
                    eventsStatusTv.text = "历史事件加载失败，请稍后重试"
                }
            )
        compositeDisposable.add(historyDisposable)
    }

    private fun renderEventCards(items: List<Pair<HistoryBean.ResultBean, Boolean>>) {
        eventsContainer.removeAllViews()
        val fireRed = ContextCompat.getColor(this, R.color.fireRed)
        val padH = dpToPx(12)
        val padV = dpToPx(10)
        val marginBottom = dpToPx(8)

        for ((event, isSameYear) in items) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(if (isSameYear) R.drawable.headerbg else R.drawable.article_paper_bg)
                setPadding(padH, padV, padH, padV)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    this.bottomMargin = marginBottom
                }
                setOnClickListener {
                    val intent = Intent(this@MyDayActivity, HistoryDescActivity::class.java)
                    intent.putExtra("hisId", event.e_id)
                    intent.putExtra("hisDate", event.date)
                    startActivity(intent)
                }
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            if (isSameYear) {
                val badge = TextView(this).apply {
                    text = "同年今日"
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                    setBackgroundResource(R.drawable.shichen_tag_ji)
                    setPadding(dpToPx(5), dpToPx(1), dpToPx(5), dpToPx(1))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginEnd = dpToPx(6)
                    }
                }
                topRow.addView(badge)
            }
            val dateView = TextView(this).apply {
                text = event.date.orEmpty()
                setTextColor(if (isSameYear) fireRed else Color.parseColor("#8A7665"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            }
            topRow.addView(dateView)

            val titleView = TextView(this).apply {
                text = event.title.orEmpty()
                setTextColor(Color.parseColor("#2F241D"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dpToPx(4)
                }
            }

            card.addView(topRow)
            card.addView(titleView)
            eventsContainer.addView(card)
        }
    }

    private fun shareMyDay() {
        val diff = MyDayHelper.daysSince(selectedYear, selectedMonth, selectedDay)
        val spanLine = when {
            diff > 0 -> "距今已过 ${MyDayHelper.formatDaysCount(diff)} 天"
            diff == 0L -> "就在今天"
            else -> "距离那天还有 ${MyDayHelper.formatDaysCount(diff)} 天"
        }
        val text = buildString {
            append("【我的那一天 · $currentLabel】\n")
            append("${selectedYear}年${selectedMonth}月${selectedDay}日 ")
            append(MyDayHelper.getWeekLabel(selectedYear, selectedMonth, selectedDay))
            if (latestNongli.isNotEmpty()) append("（农历 $latestNongli）")
            append("\n$spanLine")
            if (latestSameYearCount > 0) {
                append("\n那年今日历史上还发生了 $latestSameYearCount 件大事！")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "分享我的那一天"))
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
