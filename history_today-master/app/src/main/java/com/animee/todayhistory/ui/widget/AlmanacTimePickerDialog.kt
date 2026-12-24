package com.animee.todayhistory.ui.widget

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import com.animee.todayhistory.databinding.DialogAlmanacTimePickerBinding

/**
 * 传统黄历风格的自定义时间选择弹窗（时/分滚轮）
 */
class AlmanacTimePickerDialog(
    context: Context,
    initialHour: Int,
    initialMinute: Int,
    private val onTimeSelected: (hour: Int, minute: Int) -> Unit
) : Dialog(context) {

    private val binding: DialogAlmanacTimePickerBinding

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        // 使用 DataBindingUtil 或 inflate
        binding = DialogAlmanacTimePickerBinding.inflate(LayoutInflater.from(context))
        setContentView(binding.root)

        setupWindow()
        setupTimePickers(initialHour, initialMinute)

        // 初始化数据（使用裁剪后的滚轮值）
        updateBinding(binding.timePickerHour.value, binding.timePickerMinute.value)

        binding.timeBtnCancel.setOnClickListener { dismiss() }
        binding.timeBtnConfirm.setOnClickListener {
            onTimeSelected(binding.timePickerHour.value, binding.timePickerMinute.value)
            dismiss()
        }
    }

    private fun setupWindow() {
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.84f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun setupTimePickers(h: Int, m: Int) {
        val hourLabels = Array(24) { String.format("%02d", it) }
        val minuteLabels = Array(60) { String.format("%02d", it) }

        binding.timePickerHour.apply {
            minValue = 0
            maxValue = 23
            displayedValues = hourLabels
            value = h.coerceIn(0, 23)
            wrapSelectorWheel = true
            setOnValueChangedListener { _, _, newVal ->
                updateBinding(newVal, binding.timePickerMinute.value)
            }
        }

        binding.timePickerMinute.apply {
            minValue = 0
            maxValue = 59
            displayedValues = minuteLabels
            value = m.coerceIn(0, 59)
            wrapSelectorWheel = true
            setOnValueChangedListener { _, _, newVal ->
                updateBinding(binding.timePickerHour.value, newVal)
            }
        }
    }

    private fun updateBinding(h: Int, m: Int) {
        binding.hour = h
        binding.minute = m
        // 强制执行绑定，立即更新预览 TextView
        binding.executePendingBindings()
    }
}