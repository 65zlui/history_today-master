package com.animee.todayhistory.ui.fragment

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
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
import com.animee.todayhistory.databinding.DialogMorningBriefBinding
import com.animee.todayhistory.reminder.MorningBriefPrefs
import com.animee.todayhistory.reminder.MorningBriefScheduler
import com.animee.todayhistory.ui.HistoricalPeersActivity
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

    private var briefDialog: AlertDialog? = null
    private var exactAlarmDialog: AlertDialog? = null
    private var timePickerDialog: AlmanacTimePickerDialog? = null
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
                        onOpenHistoricalPeers = {
                            startActivity(Intent(requireContext(), HistoricalPeersActivity::class.java))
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
        context?.let { ctx ->
            if (MorningBriefPrefs.isEnabled(ctx) && MorningBriefScheduler.canScheduleExactAlarms(ctx)) {
                MorningBriefScheduler.scheduleDaily(ctx)
            }
        }
        refreshState()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            refreshState()
        }
    }

    override fun onDestroyView() {
        timePickerDialog?.dismiss()
        timePickerDialog = null
        briefDialog?.dismiss()
        briefDialog = null
        exactAlarmDialog?.dismiss()
        exactAlarmDialog = null
        pendingBriefAction = null
        super.onDestroyView()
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
        val binding = DialogMorningBriefBinding.inflate(LayoutInflater.from(ctx))

        fun refreshDialogState() {
            val curCtx = context ?: return
            val enabled = MorningBriefPrefs.isEnabled(curCtx)
            val timeStr = MorningBriefPrefs.formatTime(
                MorningBriefPrefs.getHour(curCtx),
                MorningBriefPrefs.getMinute(curCtx)
            )
            binding.isEnabled = enabled
            binding.statusText = if (enabled) "将在每日 $timeStr 推送提醒" else "当前未开启"
            binding.timeText = timeStr
            binding.executePendingBindings()
            refreshState()
        }

        refreshDialogState()

        briefDialog?.dismiss()
        val dialog = AlertDialog.Builder(ctx, R.style.AlmanacDialogTheme)
            .setView(binding.root)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        briefDialog = dialog

        binding.dialogBriefSwitch.setOnClickListener {
            val curCtx = context ?: return@setOnClickListener
            val wantEnable = binding.dialogBriefSwitch.isChecked
            if (wantEnable) {
                binding.dialogBriefSwitch.isChecked = false
                runWithNotificationPermission {
                    val safeCtx = context ?: return@runWithNotificationPermission
                    MorningBriefPrefs.setEnabled(safeCtx, true)
                    MorningBriefScheduler.createNotificationChannel(safeCtx)
                    val isExact = MorningBriefScheduler.scheduleDaily(safeCtx)
                    refreshDialogState()
                    val timeStr = MorningBriefPrefs.formatTime(
                        MorningBriefPrefs.getHour(safeCtx),
                        MorningBriefPrefs.getMinute(safeCtx)
                    )
                    Toast.makeText(safeCtx, "已开启每日 $timeStr 晨报提醒", Toast.LENGTH_SHORT).show()
                    if (!isExact) {
                        promptExactAlarmPermission()
                    }
                }
            } else {
                MorningBriefPrefs.setEnabled(curCtx, false)
                MorningBriefScheduler.cancel(curCtx)
                refreshDialogState()
                Toast.makeText(curCtx, "已关闭每日晨报提醒", Toast.LENGTH_SHORT).show()
            }
        }

        binding.dialogBriefTimeRow.setOnClickListener {
            val curCtx = context ?: return@setOnClickListener
            val curHour = MorningBriefPrefs.getHour(curCtx)
            val curMinute = MorningBriefPrefs.getMinute(curCtx)
            timePickerDialog?.dismiss()
            val picker = AlmanacTimePickerDialog(
                curCtx,
                curHour,
                curMinute
            ) { selectedHour, selectedMinute ->
                val safeCtx = context ?: return@AlmanacTimePickerDialog
                MorningBriefPrefs.setTime(safeCtx, selectedHour, selectedMinute)
                var isExact = true
                if (MorningBriefPrefs.isEnabled(safeCtx)) {
                    isExact = MorningBriefScheduler.scheduleDaily(safeCtx)
                }
                refreshDialogState()
                val formatted = MorningBriefPrefs.formatTime(selectedHour, selectedMinute)
                Toast.makeText(safeCtx, "提醒时间已设为 $formatted", Toast.LENGTH_SHORT).show()
                if (MorningBriefPrefs.isEnabled(safeCtx) && !isExact) {
                    promptExactAlarmPermission()
                }
            }
            timePickerDialog = picker
            picker.show()
        }

        binding.dialogBriefPreviewBtn.setOnClickListener {
            runWithNotificationPermission {
                val safeCtx = context ?: return@runWithNotificationPermission
                MorningBriefScheduler.showNotification(safeCtx, WidgetDataStore.load(safeCtx))
                Toast.makeText(safeCtx, "已发送预览通知", Toast.LENGTH_SHORT).show()
            }
        }

        binding.dialogBriefDoneBtn.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun promptExactAlarmPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val ctx = context ?: return
        exactAlarmDialog?.dismiss()
        exactAlarmDialog = AlertDialog.Builder(ctx, R.style.AlmanacDialogTheme)
            .setTitle("开启准点提醒")
            .setMessage("为保证晨报在设定时间准点弹出（不被系统省电冻结延迟），请开启「闹钟和提醒」权限。")
            .setPositiveButton("去开启") { _, _ ->
                val safeCtx = context ?: return@setPositiveButton
                try {
                    val intent = Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${safeCtx.packageName}")
                    )
                    startActivity(intent)
                } catch (_: Exception) {
                    Toast.makeText(safeCtx, "请在系统设置中开启「闹钟和提醒」权限", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("暂不", null)
            .show()
    }
}
