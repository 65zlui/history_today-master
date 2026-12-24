package com.animee.todayhistory.ui.widget

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.animee.todayhistory.R
import com.animee.todayhistory.databinding.DialogAlmanacDatePickerBinding
import com.animee.todayhistory.util.CalendarGridHelper
import com.animee.todayhistory.util.SolarTermAndFestivalHelper
import java.util.Calendar

/**
 * 传统黄历风格的自定义月历网格日期选择弹窗
 * @param initialYear 初始年份
 * @param initialMonth 初始月份（1..12）
 * @param initialDay 初始日期（1..31）
 * @param onDateSelected 确认回调，monthZeroBased 为 0..11（与 DatePickerDialog / MainModel.UpdateTime 保持一致）
 */
class AlmanacDatePickerDialog(
    context: Context,
    initialYear: Int,
    initialMonth: Int,
    initialDay: Int,
    private val onDateSelected: (year: Int, monthZeroBased: Int, dayOfMonth: Int) -> Unit
) : Dialog(context) {

    private var displayYear = initialYear.coerceIn(1900, 2100)
    private var displayMonth = initialMonth.coerceIn(1, 12)
    private var selectedYear = displayYear
    private var selectedMonth = displayMonth
    private var selectedDay = run {
        val maxDay = Calendar.getInstance().apply {
            clear()
            set(displayYear, displayMonth - 1, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        initialDay.coerceIn(1, maxDay)
    }

    private val todayYear: Int
    private val todayMonth: Int
    private val todayDay: Int

    private val binding: DialogAlmanacDatePickerBinding
    private val cellViews = ArrayList<TextView>(42)
    private val subLabelViews = ArrayList<TextView>(42)

    private val fireRed = ContextCompat.getColor(context, R.color.fireRed)
    private val textPrimary = Color.parseColor("#3E2E23")
    private val textMuted = Color.parseColor("#C2B3A3")

    init {
        val now = Calendar.getInstance()
        todayYear = now.get(Calendar.YEAR)
        todayMonth = now.get(Calendar.MONTH) + 1
        todayDay = now.get(Calendar.DAY_OF_MONTH)

        requestWindowFeature(Window.FEATURE_NO_TITLE)
        binding = DialogAlmanacDatePickerBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.90f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        binding.calBtnPrevYear.setOnClickListener {
            displayYear = (displayYear - 1).coerceAtLeast(1900)
            renderCalendar()
        }
        binding.calBtnNextYear.setOnClickListener {
            displayYear = (displayYear + 1).coerceAtMost(2100)
            renderCalendar()
        }
        binding.calBtnPrevMonth.setOnClickListener {
            shiftMonth(-1)
        }
        binding.calBtnNextMonth.setOnClickListener {
            shiftMonth(1)
        }
        binding.calBtnToday.setOnClickListener {
            displayYear = todayYear
            displayMonth = todayMonth
            selectedYear = todayYear
            selectedMonth = todayMonth
            selectedDay = todayDay
            renderCalendar()
        }
        binding.calBtnCancel.setOnClickListener {
            dismiss()
        }
        binding.calBtnConfirm.setOnClickListener {
            onDateSelected(selectedYear, selectedMonth - 1, selectedDay)
            dismiss()
        }

        buildGridCells()
        renderCalendar()
    }

    private fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(displayYear, displayMonth - 1, 1)
            add(Calendar.MONTH, delta)
        }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        when {
            y < 1900 -> {
                displayYear = 1900
                displayMonth = 1
            }
            y > 2100 -> {
                displayYear = 2100
                displayMonth = 12
            }
            else -> {
                displayYear = y
                displayMonth = m
            }
        }
        renderCalendar()
    }

    private fun buildGridCells() {
        val cellSizePx = dpToPx(32)
        val rowPaddingPx = dpToPx(2)
        val labelTopMarginPx = dpToPx(1)

        binding.calGridContainer.removeAllViews()
        cellViews.clear()
        subLabelViews.clear()

        for (row in 0 until 6) {
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, rowPaddingPx, 0, rowPaddingPx)
            }
            for (col in 0 until 7) {
                val cellWrapper = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
                val tv = TextView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(cellSizePx, cellSizePx)
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                }
                val subTv = TextView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = labelTopMarginPx
                    }
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
                }
                cellWrapper.addView(tv)
                cellWrapper.addView(subTv)
                rowLayout.addView(cellWrapper)
                cellViews.add(tv)
                subLabelViews.add(subTv)
            }
            binding.calGridContainer.addView(rowLayout)
        }
    }

    private fun renderCalendar() {
        binding.calTvYearMonth.text = "${displayYear}年${displayMonth}月"
        binding.calTvSelectedInfo.text = buildSelectedInfoText()

        val cells = CalendarGridHelper.buildMonthCells(displayYear, displayMonth)
        for (i in cells.indices) {
            val cell = cells[i]
            val tv = cellViews[i]
            val subTv = subLabelViews[i]
            tv.text = cell.day.toString()

            val shortLabel = SolarTermAndFestivalHelper.getShortCalendarLabel(cell.year, cell.month, cell.day)
            if (shortLabel != null) {
                subTv.text = shortLabel
                subTv.setTextColor(if (cell.isCurrentMonth) fireRed else textMuted)
            } else {
                subTv.text = ""
            }

            val isSelected = cell.year == selectedYear &&
                cell.month == selectedMonth &&
                cell.day == selectedDay
            val isToday = cell.year == todayYear &&
                cell.month == todayMonth &&
                cell.day == todayDay

            when {
                isSelected -> {
                    tv.setBackgroundResource(R.drawable.calendar_day_selected)
                    tv.setTextColor(Color.WHITE)
                    tv.setTypeface(null, Typeface.BOLD)
                }
                isToday -> {
                    tv.setBackgroundResource(R.drawable.calendar_day_today)
                    tv.setTextColor(fireRed)
                    tv.setTypeface(null, Typeface.BOLD)
                }
                !cell.isCurrentMonth -> {
                    tv.background = null
                    tv.setTextColor(textMuted)
                    tv.setTypeface(null, Typeface.NORMAL)
                }
                else -> {
                    tv.background = null
                    val isWeekend = (i % 7 == 0) || (i % 7 == 6)
                    tv.setTextColor(if (isWeekend) fireRed else textPrimary)
                    tv.setTypeface(null, Typeface.NORMAL)
                }
            }

            val clickListener = View.OnClickListener {
                selectedYear = cell.year
                selectedMonth = cell.month
                selectedDay = cell.day
                if (!cell.isCurrentMonth) {
                    displayYear = cell.year
                    displayMonth = cell.month
                }
                renderCalendar()
            }
            tv.setOnClickListener(clickListener)
            (tv.parent as? View)?.setOnClickListener(clickListener)
        }
    }

    private fun buildSelectedInfoText(): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(selectedYear, selectedMonth - 1, selectedDay)
        }
        val weeks = arrayOf("星期日", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六")
        val weekStr = weeks[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        val tag = SolarTermAndFestivalHelper.getShortCalendarLabel(selectedYear, selectedMonth, selectedDay)
        val suffix = if (tag != null) " · $tag" else ""
        return "已选：${selectedYear}年${selectedMonth}月${selectedDay}日 $weekStr$suffix"
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }
}
