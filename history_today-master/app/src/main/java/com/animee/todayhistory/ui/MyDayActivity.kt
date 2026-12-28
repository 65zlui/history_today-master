package com.animee.todayhistory.ui

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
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
import com.animee.todayhistory.databinding.ActivityMyDayBinding
import com.animee.todayhistory.databinding.DialogSaveSpecialDayBinding
import com.animee.todayhistory.network.RetrofitClient
import com.animee.todayhistory.ui.widget.AlmanacDatePickerDialog
import com.animee.todayhistory.util.HistoricalPeersHelper
import com.animee.todayhistory.util.MyDayHelper
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import java.util.Calendar
import java.util.Locale

/**
 * 「我的那一天」生日 / 纪念日专属页面
 */
class MyDayActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyDayBinding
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
        binding = ActivityMyDayBinding.inflate(layoutInflater)
        setContentView(binding.root)

        bindViews()
        initInitialDate()
        renderSavedChips()
        renderHeroCard()
        fetchDayData()
    }

    private var activeDialog: android.app.Dialog? = null

    override fun onDestroy() {
        activeDialog?.dismiss()
        activeDialog = null
        super.onDestroy()
        if (!compositeDisposable.isDisposed) {
            compositeDisposable.dispose()
        }
    }

    private fun bindViews() {
        binding.myDayBackIv.setOnClickListener { finish() }
        binding.myDayAddBtn.setOnClickListener { openDatePicker(forNewSave = true) }
        binding.myDayPickBtn.setOnClickListener { openDatePicker(forNewSave = false) }
        binding.myDaySaveBtn.setOnClickListener { showSaveDialog() }
        binding.myDayShareBtn.setOnClickListener { shareMyDay() }
        binding.myDayPeersBtn.setOnClickListener {
            val age = HistoricalPeersHelper.calculateAge(selectedYear, selectedMonth, selectedDay)
            val intent = Intent(this, HistoricalPeersActivity::class.java).apply {
                putExtra(HistoricalPeersActivity.EXTRA_AGE, age)
                putExtra(HistoricalPeersActivity.EXTRA_BIRTH_YEAR, selectedYear)
            }
            startActivity(intent)
        }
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
        activeDialog?.dismiss()
        val dialog = AlmanacDatePickerDialog(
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
        }
        activeDialog = dialog
        dialog.show()
    }

    private fun showSaveDialog() {
        val dialogBinding = DialogSaveSpecialDayBinding.inflate(LayoutInflater.from(this))

        dialogBinding.dateStr = String.format(Locale.getDefault(), "%d年%d月%d日 %s", 
            selectedYear, selectedMonth, selectedDay, 
            MyDayHelper.getWeekLabel(selectedYear, selectedMonth, selectedDay))
        
        if (activeSavedId != null) {
            dialogBinding.saveDayLabelEt.setText(currentLabel)
            dialogBinding.saveDayLabelEt.setSelection(currentLabel.length)
        }

        activeDialog?.dismiss()
        val dialog = AlertDialog.Builder(this, R.style.AlmanacDialogTheme)
            .setView(dialogBinding.root)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        activeDialog = dialog

        dialogBinding.saveDayCancelBtn.setOnClickListener { dialog.dismiss() }
        dialogBinding.saveDayConfirmBtn.setOnClickListener {
            val label = dialogBinding.saveDayLabelEt.text?.toString()?.trim().orEmpty()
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
            binding.myDaySavedScroll.visibility = View.GONE
            return
        }
        binding.myDaySavedScroll.visibility = View.VISIBLE
        binding.myDaySavedContainer.removeAllViews()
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
                    activeDialog?.dismiss()
                    val deleteDialog = AlertDialog.Builder(this@MyDayActivity, R.style.AlmanacDialogTheme)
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
                        .create()
                    activeDialog = deleteDialog
                    deleteDialog.show()
                    true
                }
            }
            binding.myDaySavedContainer.addView(chip)
        }
    }

    private fun renderHeroCard() {
        binding.label = currentLabel
        val week = MyDayHelper.getWeekLabel(selectedYear, selectedMonth, selectedDay)
        binding.dateLabel = String.format(Locale.getDefault(), "%d年%d月%d日 %s", selectedYear, selectedMonth, selectedDay, week)

        val diff = MyDayHelper.daysSince(selectedYear, selectedMonth, selectedDay)
        when {
            diff > 0 -> {
                binding.prefix = "距今已过"
                binding.daysCount = MyDayHelper.formatDaysCount(diff)
                binding.showDaysUnit = true
            }
            diff == 0L -> {
                binding.prefix = "就在"
                binding.daysCount = "今天"
                binding.showDaysUnit = false
            }
            else -> {
                binding.prefix = "距离那天还有"
                binding.daysCount = MyDayHelper.formatDaysCount(diff)
                binding.showDaysUnit = true
            }
        }

        val untilNext = MyDayHelper.daysUntilNextAnniversary(selectedMonth, selectedDay)
        val years = MyDayHelper.fullYearsPassed(selectedYear, selectedMonth, selectedDay)
        val yearText = if (diff > 0 && years > 0) "已满 $years 周年 · " else ""
        binding.anniversaryInfo = if (untilNext == 0L) {
            "${yearText}就是今天，值得纪念！"
        } else {
            "${yearText}距下次纪念日还有 $untilNext 天"
        }

        binding.eventsTitle = String.format(Locale.getDefault(), "%d年 · %d月%d日 历史事件", selectedYear, selectedMonth, selectedDay)
        binding.executePendingBindings()
    }

    private fun fetchDayData() {
        compositeDisposable.clear()
        val dateStr = String.format(Locale.getDefault(), "%04d-%02d-%02d", selectedYear, selectedMonth, selectedDay)
        val historyDateStr = String.format(Locale.getDefault(), "%d/%d", selectedMonth, selectedDay)

        binding.nongli = "正在查询当天黄历..."
        binding.wuxingInfo = ""
        binding.yi = ""
        binding.ji = ""
        latestNongli = ""

        binding.eventsStatus = "正在翻阅史料..."
        binding.myDayEventsContainer.removeAllViews()
        latestSameYearCount = 0
        binding.executePendingBindings()

        val huangLiDisposable = apiService.getLaoHuangli(dateStr, MainPresenter.LAOHUANGLI_KEY)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { bean ->
                    val r = bean.result
                    if (bean.error_code == 0 && r != null) {
                        latestNongli = r.yinli.orEmpty()
                        binding.nongli = "农历 ${r.yinli.orEmpty()}"
                        binding.wuxingInfo = String.format(Locale.getDefault(), "五行：%s  ·  冲煞：%s", r.wuxing.orEmpty(), r.chongsha.orEmpty())
                        binding.yi = r.yi.orEmpty().ifBlank { "无" }
                        binding.ji = r.ji.orEmpty().ifBlank { "无" }
                    } else {
                        binding.nongli = "该日期暂无老黄历数据（接口年份范围有限）"
                    }
                    binding.executePendingBindings()
                },
                {
                    binding.nongli = "老黄历加载失败，请稍后重试"
                    binding.executePendingBindings()
                }
            )
        compositeDisposable.add(huangLiDisposable)

        val historyDisposable = apiService.getTodayHistory(historyDateStr, MainPresenter.HISTORY_KEY)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { bean ->
                    val list = bean.result.orEmpty()
                    if (bean.error_code != 0 || list.isEmpty()) {
                        binding.eventsStatus = "未找到该日期的历史事件"
                        binding.executePendingBindings()
                        return@subscribe
                    }

                    val (sameYear, others) = MyDayHelper.splitBySameYear(list, selectedYear)
                    latestSameYearCount = sameYear.size
                    binding.eventsStatus = if (sameYear.isNotEmpty()) {
                        String.format(Locale.getDefault(), "发现 %d 件与你「同年今日」的历史事件", sameYear.size)
                    } else {
                        String.format(Locale.getDefault(), "暂未收录 %d 年当天的事件，为你展示同月同日的 %d 件大事", selectedYear, others.size)
                    }
                    binding.executePendingBindings()

                    val ordered = mutableListOf<Pair<HistoryBean.ResultBean, Boolean>>()
                    sameYear.forEach { ordered.add(it to true) }
                    others.take(12).forEach { ordered.add(it to false) }
                    renderEventCards(ordered)
                },
                {
                    binding.eventsStatus = "历史事件加载失败，请稍后重试"
                    binding.executePendingBindings()
                }
            )
        compositeDisposable.add(historyDisposable)
    }

    private fun renderEventCards(items: List<Pair<HistoryBean.ResultBean, Boolean>>) {
        binding.myDayEventsContainer.removeAllViews()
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
            binding.myDayEventsContainer.addView(card)
        }
    }

    private fun shareMyDay() {
        val diff = MyDayHelper.daysSince(selectedYear, selectedMonth, selectedDay)
        val spanLine = when {
            diff > 0 -> String.format(Locale.getDefault(), "距今已过 %s 天", MyDayHelper.formatDaysCount(diff))
            diff == 0L -> "就在今天"
            else -> String.format(Locale.getDefault(), "距离那天还有 %s 天", MyDayHelper.formatDaysCount(diff))
        }
        val text = buildString {
            append("【我的那一天 · $currentLabel】\n")
            append(String.format(Locale.getDefault(), "%d年%d月%d日 ", selectedYear, selectedMonth, selectedDay))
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
