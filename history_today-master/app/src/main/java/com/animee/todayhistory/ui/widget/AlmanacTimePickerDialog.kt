package com.animee.todayhistory.ui.widget

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import android.widget.NumberPicker
import android.widget.TextView
import com.animee.todayhistory.R

/**
 * 传统黄历风格的自定义时间选择弹窗（时/分滚轮）
 */
class AlmanacTimePickerDialog(
    context: Context,
    initialHour: Int,
    initialMinute: Int,
    private val onTimeSelected: (hour: Int, minute: Int) -> Unit
) : Dialog(context) {

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root = LayoutInflater.from(context).inflate(R.layout.dialog_almanac_time_picker, null)
        setContentView(root)
        window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window?.setLayout(
            (context.resources.displayMetrics.widthPixels * 0.84f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        val previewTv = root.findViewById<TextView>(R.id.time_tv_preview)
        val hourPicker = root.findViewById<NumberPicker>(R.id.time_picker_hour)
        val minutePicker = root.findViewById<NumberPicker>(R.id.time_picker_minute)

        val twoDigitFormatter = NumberPicker.Formatter { value -> String.format("%02d", value) }

        hourPicker.apply {
            minValue = 0
            maxValue = 23
            value = initialHour.coerceIn(0, 23)
            wrapSelectorWheel = true
            setFormatter(twoDigitFormatter)
        }
        minutePicker.apply {
            minValue = 0
            maxValue = 59
            value = initialMinute.coerceIn(0, 59)
            wrapSelectorWheel = true
            setFormatter(twoDigitFormatter)
        }

        fun updatePreview() {
            previewTv.text = String.format("%02d:%02d", hourPicker.value, minutePicker.value)
        }

        updatePreview()
        hourPicker.setOnValueChangedListener { _, _, _ -> updatePreview() }
        minutePicker.setOnValueChangedListener { _, _, _ -> updatePreview() }

        root.findViewById<TextView>(R.id.time_btn_cancel).setOnClickListener {
            dismiss()
        }
        root.findViewById<TextView>(R.id.time_btn_confirm).setOnClickListener {
            onTimeSelected(hourPicker.value, minutePicker.value)
            dismiss()
        }
    }
}
