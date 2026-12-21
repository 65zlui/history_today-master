package com.animee.todayhistory.poster

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.animee.todayhistory.R

/**
 * 海报预览弹窗：与「每日历史晨报」弹窗保持同一套做法——
 * AlertDialog + AlmanacDialogTheme + XML 布局 + 透明窗口背景（由布局自身的圆角红边米黄背景显示）
 */
class PosterPreviewDialog(
    private val context: Context,
    private val bitmap: Bitmap
) {

    fun show() {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_poster_preview, null)

        val preview = view.findViewById<ImageView>(R.id.poster_preview_iv)
        preview.maxHeight = (context.resources.displayMetrics.heightPixels * 0.55f).toInt()
        preview.setImageBitmap(bitmap)

        val dialog = AlertDialog.Builder(context, R.style.AlmanacDialogTheme)
            .setView(view)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        view.findViewById<TextView>(R.id.poster_save_btn).setOnClickListener {
            val ok = PosterShare.saveToGallery(context, bitmap)
            Toast.makeText(
                context,
                if (ok) "已保存到相册 Pictures/HistoryToday" else "当前系统版本请使用「分享」后保存",
                Toast.LENGTH_SHORT
            ).show()
        }
        view.findViewById<TextView>(R.id.poster_share_btn).setOnClickListener {
            context.startActivity(PosterShare.buildShareIntent(context, bitmap))
        }

        dialog.show()
    }
}
