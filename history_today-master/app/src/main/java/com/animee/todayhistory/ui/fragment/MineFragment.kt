package com.animee.todayhistory.ui.fragment

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.animee.todayhistory.MainActivity
import com.animee.todayhistory.R
import com.animee.todayhistory.data.CheckInStore
import com.animee.todayhistory.data.FavoritesStore
import com.animee.todayhistory.reminder.MorningBriefPrefs
import com.animee.todayhistory.reminder.MorningBriefScheduler
import com.animee.todayhistory.ui.MineScreen
import com.animee.todayhistory.ui.MyDayActivity
import com.animee.todayhistory.ui.widget.AlmanacNavTab
import com.animee.todayhistory.ui.widget.AlmanacTimePickerDialog
import com.animee.todayhistory.widget.WidgetDataStore

/**
 * 底部「我的」Tab（Jetpack Compose），复用 MineScreen
 */
class MineFragment : Fragment() {

    private var briefSummaryState by mutableStateOf("")
    private var streakDaysState by mutableStateOf(0)
    private var totalDaysState by mutableStateOf(0)
    private var favCountState by mutableStateOf(0)

    private var pendingBriefAction: (() -> Unit)? = null
    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingBriefAction?.invoke()
        } else {
            context?.let {
                Toast.makeText(it, "未授予通知权限，无法推送每日晨报", Toast.LENGTH_SHORT).show()
            }
        }
        pendingBriefAction = null
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        refreshState()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                MaterialTheme {
                    MineScreen(
                        streakDays = streakDaysState,
                        totalDays = totalDaysState,
                        favCount = favCountState,
                        briefSummary = briefSummaryState,
                        showBackButton = false,
                        bottomPaddingDp = 104,
                        onBack = {},
                        onOpenMyDay = {
                            startActivity(Intent(requireContext(), MyDayActivity::class.java))
                        },
                        onOpenFavorites = {
                            (activity as? MainActivity)?.selectTab(AlmanacNavTab.FAVORITES)
                        },
                        onOpenMorningBrief = {
                            showMorningBriefDialog()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            refreshState()
        }
    }

    private fun refreshState() {
        val ctx = context ?: return
        val checkIn = CheckInStore.getState(ctx)
        streakDaysState = checkIn.streakDays
        totalDaysState = checkIn.totalDays
        favCountState = FavoritesStore.getAll(ctx).size
        briefSummaryState = if (MorningBriefPrefs.isEnabled(ctx)) {
            val timeStr = MorningBriefPrefs.formatTime(
                MorningBriefPrefs.getHour(ctx),
                MorningBriefPrefs.getMinute(ctx)
            )
            "已开启 · 每日 $timeStr"
        } else {
            "未开启"
        }
    }

    private fun runWithNotificationPermission(action: () -> Unit) {
        val ctx = context ?: return
        if (MorningBriefScheduler.hasNotificationPermission(ctx)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingBriefAction = action
            requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun showMorningBriefDialog() {
        val ctx = context ?: return
        val dialogView = LayoutInflater.from(ctx).inflate(R.layout.dialog_morning_brief, null)
        val statusTv = dialogView.findViewById<TextView>(R.id.dialog_brief_status_tv)
        val toggleSwitch = dialogView.findViewById<SwitchCompat>(R.id.dialog_brief_switch)
        val timeRow = dialogView.findViewById<LinearLayout>(R.id.dialog_brief_time_row)
        val timeTv = dialogView.findViewById<TextView>(R.id.dialog_brief_time_tv)
        val previewBtn = dialogView.findViewById<TextView>(R.id.dialog_brief_preview_btn)
        val doneBtn = dialogView.findViewById<TextView>(R.id.dialog_brief_done_btn)

        fun refreshDialogState() {
            val enabled = MorningBriefPrefs.isEnabled(ctx)
            val timeStr = MorningBriefPrefs.formatTime(
                MorningBriefPrefs.getHour(ctx),
                MorningBriefPrefs.getMinute(ctx)
            )
            toggleSwitch.isChecked = enabled
            statusTv.text = if (enabled) "将在每日 $timeStr 推送提醒" else "当前未开启"
            timeTv.text = "$timeStr  >"
            refreshState()
        }

        refreshDialogState()

        val dialog = AlertDialog.Builder(ctx, R.style.AlmanacDialogTheme)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        toggleSwitch.setOnClickListener {
            val wantEnable = toggleSwitch.isChecked
            if (wantEnable) {
                toggleSwitch.isChecked = false
                runWithNotificationPermission {
                    MorningBriefPrefs.setEnabled(ctx, true)
                    MorningBriefScheduler.createNotificationChannel(ctx)
                    MorningBriefScheduler.scheduleDaily(ctx)
                    refreshDialogState()
                    val timeStr = MorningBriefPrefs.formatTime(
                        MorningBriefPrefs.getHour(ctx),
                        MorningBriefPrefs.getMinute(ctx)
                    )
                    Toast.makeText(ctx, "已开启每日 $timeStr 晨报提醒", Toast.LENGTH_SHORT).show()
                }
            } else {
                MorningBriefPrefs.setEnabled(ctx, false)
                MorningBriefScheduler.cancel(ctx)
                refreshDialogState()
                Toast.makeText(ctx, "已关闭每日晨报提醒", Toast.LENGTH_SHORT).show()
            }
        }

        timeRow.setOnClickListener {
            val curHour = MorningBriefPrefs.getHour(ctx)
            val curMinute = MorningBriefPrefs.getMinute(ctx)
            AlmanacTimePickerDialog(
                ctx,
                curHour,
                curMinute
            ) { selectedHour, selectedMinute ->
                MorningBriefPrefs.setTime(ctx, selectedHour, selectedMinute)
                if (MorningBriefPrefs.isEnabled(ctx)) {
                    MorningBriefScheduler.scheduleDaily(ctx)
                }
                refreshDialogState()
                val formatted = MorningBriefPrefs.formatTime(selectedHour, selectedMinute)
                Toast.makeText(ctx, "提醒时间已设为 $formatted", Toast.LENGTH_SHORT).show()
            }.show()
        }

        previewBtn.setOnClickListener {
            runWithNotificationPermission {
                MorningBriefScheduler.showNotification(ctx, WidgetDataStore.load(ctx))
                Toast.makeText(ctx, "已发送预览通知", Toast.LENGTH_SHORT).show()
            }
        }

        doneBtn.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
