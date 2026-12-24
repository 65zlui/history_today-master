package com.animee.todayhistory.poster

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.animee.todayhistory.R
import com.animee.todayhistory.databinding.DialogPosterPreviewBinding

/**
 * 海报预览弹窗：与「每日历史晨报」弹窗保持同一套做法——
 * AlertDialog + AlmanacDialogTheme + XML 布局 + 透明窗口背景（由布局自身的圆角红边米黄背景显示）
 */
class PosterPreviewDialog(
    private val context: Context,
    private val bitmap: Bitmap
) {

    fun show(): AlertDialog? {
        if (context is Activity && (context.isFinishing || context.isDestroyed)) {
            if (!bitmap.isRecycled) bitmap.recycle()
            return null
        }

        val binding = DialogPosterPreviewBinding.inflate(LayoutInflater.from(context))

        binding.posterPreviewIv.maxHeight = (context.resources.displayMetrics.heightPixels * 0.55f).toInt()
        binding.posterPreviewIv.setImageBitmap(bitmap)

        val dialog = AlertDialog.Builder(context, R.style.AlmanacDialogTheme)
            .setView(binding.root)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setOnDismissListener {
            binding.posterPreviewIv.setImageDrawable(null)
            if (!bitmap.isRecycled) bitmap.recycle()
        }

        binding.posterSaveBtn.setOnClickListener {
            val ok = PosterShare.saveToGallery(context, bitmap)
            val msg = when {
                ok -> "已保存到相册 Pictures/HistoryToday"
                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> "当前系统版本请使用「分享」后保存"
                else -> "保存失败，请稍后重试"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
        binding.posterShareBtn.setOnClickListener {
            try {
                context.startActivity(PosterShare.buildShareIntent(context, bitmap))
            } catch (_: Exception) {
                Toast.makeText(context, "暂时无法调起分享，请稍后重试", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
        return dialog
    }
}
