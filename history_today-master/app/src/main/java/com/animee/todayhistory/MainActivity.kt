package com.animee.todayhistory

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.LaoHuangliBean
import com.animee.todayhistory.bean.LaoHuangliHoursBean
import com.animee.todayhistory.reminder.MorningBriefPrefs
import com.animee.todayhistory.reminder.MorningBriefScheduler
import com.animee.todayhistory.poster.PosterData
import com.animee.todayhistory.poster.PosterPreviewDialog
import com.animee.todayhistory.poster.PosterRenderer
import com.animee.todayhistory.ui.HistoryActivity
import com.animee.todayhistory.ui.HistoryAdapter
import com.animee.todayhistory.ui.HistoryDescActivity
import com.animee.todayhistory.ui.InsightActivity
import com.animee.todayhistory.ui.MyDayActivity
import com.animee.todayhistory.ui.widget.AlmanacDatePickerDialog
import com.animee.todayhistory.ui.widget.AlmanacTimePickerDialog
import com.animee.todayhistory.util.ShichenHelper
import com.animee.todayhistory.widget.TodayHistoryWidgetProvider
import com.animee.todayhistory.widget.WidgetDataStore
import java.util.*

class MainActivity : AppCompatActivity(), View.OnClickListener, MainContract.MainView {

    private lateinit var mainLv: ListView
    private lateinit var imgBtn: ImageButton
    private val mDatas = mutableListOf<HistoryBean.ResultBean>()
    private lateinit var adapter: HistoryAdapter
    private var historyBean: HistoryBean? = null
    private var huangLiBean: LaoHuangliBean? = null
    private var presenter: MainPresenter? = null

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
    private lateinit var briefBtn: TextView

    private var pendingBriefAction: (() -> Unit)? = null
    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingBriefAction?.invoke()
        } else {
            Toast.makeText(this, "未授予通知权限，无法推送每日晨报", Toast.LENGTH_SHORT).show()
        }
        pendingBriefAction = null
    }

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
        presenter?.getHuangLi()
        presenter?.getHuangLiHours()
        presenter?.getHistory()
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter?.onDestroy()
    }

    private fun initViews() {
        mainLv = findViewById(R.id.main_lv)
        imgBtn = findViewById(R.id.main_imgbtn)
        imgBtn.setOnClickListener(this)
        adapter = HistoryAdapter(this, mDatas)
        mainLv.adapter = adapter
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
        briefBtn = headerView.findViewById(R.id.main_header_btn_brief)
        briefBtn.setOnClickListener { showMorningBriefDialog() }
        headerView.findViewById<TextView>(R.id.main_header_btn_my_day).setOnClickListener {
            startActivity(Intent(this, MyDayActivity::class.java))
        }
        headerView.findViewById<TextView>(R.id.main_header_btn_insight).setOnClickListener {
            openInsightPage()
        }
        headerView.findViewById<TextView>(R.id.main_header_btn_poster).setOnClickListener {
            openPosterPreview()
        }
        updateBriefButtonText()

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
        when (v?.id) {
            R.id.main_imgbtn -> popCalendarDialog()
            else -> {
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
            presenter?.getHistory()
            presenter?.getHuangLi()
            presenter?.getHuangLiHours()
        }.show()
    }

    private fun updateBriefButtonText() {
        if (MorningBriefPrefs.isEnabled(this)) {
            val timeStr = MorningBriefPrefs.formatTime(
                MorningBriefPrefs.getHour(this),
                MorningBriefPrefs.getMinute(this)
            )
            briefBtn.text = "每日晨报：$timeStr"
        } else {
            briefBtn.text = "每日晨报：未开启"
        }
    }

    private fun runWithNotificationPermission(action: () -> Unit) {
        if (MorningBriefScheduler.hasNotificationPermission(this)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingBriefAction = action
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showMorningBriefDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_morning_brief, null)
        val statusTv = dialogView.findViewById<TextView>(R.id.dialog_brief_status_tv)
        val toggleSwitch = dialogView.findViewById<SwitchCompat>(R.id.dialog_brief_switch)
        val timeRow = dialogView.findViewById<LinearLayout>(R.id.dialog_brief_time_row)
        val timeTv = dialogView.findViewById<TextView>(R.id.dialog_brief_time_tv)
        val previewBtn = dialogView.findViewById<TextView>(R.id.dialog_brief_preview_btn)
        val doneBtn = dialogView.findViewById<TextView>(R.id.dialog_brief_done_btn)

        fun refreshDialogState() {
            val enabled = MorningBriefPrefs.isEnabled(this)
            val timeStr = MorningBriefPrefs.formatTime(
                MorningBriefPrefs.getHour(this),
                MorningBriefPrefs.getMinute(this)
            )
            toggleSwitch.isChecked = enabled
            statusTv.text = if (enabled) "将在每日 $timeStr 推送提醒" else "当前未开启"
            timeTv.text = "$timeStr  >"
        }

        refreshDialogState()

        val dialog = AlertDialog.Builder(this, R.style.AlmanacDialogTheme)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        toggleSwitch.setOnClickListener {
            val wantEnable = toggleSwitch.isChecked
            if (wantEnable) {
                // 先回退到真实状态，等权限授予后再打开
                toggleSwitch.isChecked = false
                runWithNotificationPermission {
                    MorningBriefPrefs.setEnabled(this, true)
                    MorningBriefScheduler.createNotificationChannel(this)
                    MorningBriefScheduler.scheduleDaily(this)
                    refreshDialogState()
                    updateBriefButtonText()
                    val timeStr = MorningBriefPrefs.formatTime(
                        MorningBriefPrefs.getHour(this),
                        MorningBriefPrefs.getMinute(this)
                    )
                    Toast.makeText(this, "已开启每日 $timeStr 晨报提醒", Toast.LENGTH_SHORT).show()
                }
            } else {
                MorningBriefPrefs.setEnabled(this, false)
                MorningBriefScheduler.cancel(this)
                refreshDialogState()
                updateBriefButtonText()
                Toast.makeText(this, "已关闭每日晨报提醒", Toast.LENGTH_SHORT).show()
            }
        }

        timeRow.setOnClickListener {
            val curHour = MorningBriefPrefs.getHour(this)
            val curMinute = MorningBriefPrefs.getMinute(this)
            AlmanacTimePickerDialog(
                this,
                curHour,
                curMinute
            ) { selectedHour, selectedMinute ->
                MorningBriefPrefs.setTime(this, selectedHour, selectedMinute)
                if (MorningBriefPrefs.isEnabled(this)) {
                    MorningBriefScheduler.scheduleDaily(this)
                }
                refreshDialogState()
                updateBriefButtonText()
                val formatted = MorningBriefPrefs.formatTime(selectedHour, selectedMinute)
                Toast.makeText(this, "提醒时间已设为 $formatted", Toast.LENGTH_SHORT).show()
            }.show()
        }

        previewBtn.setOnClickListener {
            runWithNotificationPermission {
                MorningBriefScheduler.showNotification(this, WidgetDataStore.load(this))
                Toast.makeText(this, "已发送预览通知", Toast.LENGTH_SHORT).show()
            }
        }

        doneBtn.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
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

        val data = PosterData.create(
            year = year, month = month, day = day,
            yinli = result.yinli, yi = result.yi, ji = result.ji, chongsha = result.chongsha,
            eventDate = event?.date, eventTitle = event?.title, eventContent = null
        )
        PosterPreviewDialog(this, PosterRenderer.render(data)).show()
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
        huangLiBean = bean
        val resultBean = bean.result ?: return
        val yangliArr = resultBean.yangli?.split("-") ?: return
        if (yangliArr.size < 3) return
        val week = getWeek(
            yangliArr[0].toIntOrNull() ?: return,
            yangliArr[1].toIntOrNull() ?: return,
            yangliArr[2].toIntOrNull() ?: return
        )
        yinliTv.text = "农历 ${resultBean.yinli} (阴历)"
        yangliTv.text = "公历 ${yangliArr[0]}年${yangliArr[1]}月${yangliArr[2]}日 $week(阳历)"
        dayTv.text = yangliArr[2]
        weekTv.text = week
        baijiTv.text = "彭祖百忌:${resultBean.baiji}"
        wuxingTv.text = "五行:${resultBean.wuxing}"
        chongshaTv.text = "冲煞:${resultBean.chongsha}"
        jishenTv.text = "吉神宜趋:${resultBean.jishen}"
        xiongshenTv.text = "凶神宜忌:${resultBean.xiongshen}"
        yiTv.text = "宜:${resultBean.yi}"
        jiTv.text = "忌:${resultBean.ji}"

        if (MainModel.isSelectedDateToday() && bean.error_code == 0) {
            WidgetDataStore.saveHuangLi(this, bean)
            TodayHistoryWidgetProvider.updateAllWidgets(this)
        }
    }

    override fun getHuangLiError(throwable: Throwable) {
        Log.e("MainActivity", "LaoHuangLi error", throwable)
    }

    override fun getHistorySuccess(bean: HistoryBean) {
        historyBean = bean
        mDatas.clear()
        bean.result?.let { list ->
            for (i in 0 until minOf(5, list.size)) {
                mDatas.add(list[i])
            }
        }
        adapter.notifyDataSetChanged()

        if (MainModel.isSelectedDateToday() && bean.error_code == 0 && !bean.result.isNullOrEmpty()) {
            WidgetDataStore.saveTopHistory(this, bean)
            TodayHistoryWidgetProvider.updateAllWidgets(this)
        }
    }

    override fun getHistoryError(throwable: Throwable) {
        Log.e("MainActivity", "TodayInHistory error", throwable)
    }

    override fun getHuangLiHoursSuccess(bean: LaoHuangliHoursBean) {
        val list = bean.result
        if (list.isNullOrEmpty()) {
            shichenSection.visibility = View.GONE
            return
        }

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
            timeTv.text = if (!item.hours.isNullOrBlank()) "${item.hours}时" else display.timeRange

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
