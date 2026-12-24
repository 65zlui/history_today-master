package com.animee.todayhistory.ui

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animee.todayhistory.R
import com.animee.todayhistory.data.CheckInStore
import com.animee.todayhistory.data.FavoritesStore
import com.animee.todayhistory.reminder.MorningBriefPrefs
import com.animee.todayhistory.reminder.MorningBriefScheduler
import com.animee.todayhistory.ui.widget.AlmanacTimePickerDialog
import com.animee.todayhistory.util.EraFilterHelper.HistoryFilter
import com.animee.todayhistory.widget.WidgetDataStore

private val ParchmentBg = ComposeColor(0xFFFDF5E6)
private val PaperCard = ComposeColor(0xFFFFFDF9)
private val FireRed = ComposeColor(0xFFB22222)
private val InkDark = ComposeColor(0xFF2F241D)
private val InkMuted = ComposeColor(0xFF6D5A4B)
private val BorderSand = ComposeColor(0xFFE5D3BE)

/**
 * 「我的」个人中心与设置页（Jetpack Compose）
 * 收拢：打卡统计、我的那一天、我的收藏、每日晨报提醒配置
 */
class MineActivity : ComponentActivity() {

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
            Toast.makeText(this, "未授予通知权限，无法推送每日晨报", Toast.LENGTH_SHORT).show()
        }
        pendingBriefAction = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshState()

        setContent {
            MaterialTheme {
                MineScreen(
                    streakDays = streakDaysState,
                    totalDays = totalDaysState,
                    favCount = favCountState,
                    briefSummary = briefSummaryState,
                    onBack = { finish() },
                    onOpenMyDay = {
                        startActivity(Intent(this, MyDayActivity::class.java))
                    },
                    onOpenFavorites = {
                        val intent = Intent(this, HistoryActivity::class.java).apply {
                            putExtra(HistoryActivity.EXTRA_INITIAL_FILTER, HistoryFilter.FAVORITES.name)
                        }
                        startActivity(intent)
                    },
                    onOpenMorningBrief = { showMorningBriefDialog() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun refreshState() {
        val checkIn = CheckInStore.getState(this)
        streakDaysState = checkIn.streakDays
        totalDaysState = checkIn.totalDays
        favCountState = FavoritesStore.getAll(this).size
        briefSummaryState = if (MorningBriefPrefs.isEnabled(this)) {
            val timeStr = MorningBriefPrefs.formatTime(
                MorningBriefPrefs.getHour(this),
                MorningBriefPrefs.getMinute(this)
            )
            "已开启 · 每日 $timeStr"
        } else {
            "未开启"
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
            refreshState()
        }

        refreshDialogState()

        val dialog = AlertDialog.Builder(this, R.style.AlmanacDialogTheme)
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        toggleSwitch.setOnClickListener {
            val wantEnable = toggleSwitch.isChecked
            if (wantEnable) {
                toggleSwitch.isChecked = false
                runWithNotificationPermission {
                    MorningBriefPrefs.setEnabled(this, true)
                    MorningBriefScheduler.createNotificationChannel(this)
                    MorningBriefScheduler.scheduleDaily(this)
                    refreshDialogState()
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
}

@Composable
internal fun MineScreen(
    streakDays: Int,
    totalDays: Int,
    favCount: Int,
    briefSummary: String,
    showBackButton: Boolean = true,
    bottomPaddingDp: Int = 16,
    onBack: () -> Unit,
    onOpenMyDay: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenMorningBrief: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ParchmentBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 8.dp)
        ) {
            if (showBackButton) {
                Text(
                    text = "‹ 返回",
                    color = FireRed,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable { onBack() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
            Text(
                text = "我的",
                color = InkDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = FireRed)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 打卡概览卡片
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FireRed,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(value = "$streakDays", label = "连续打卡(天)")
                    StatColumn(value = "$totalDays", label = "累计翻历(天)")
                    StatColumn(value = "$favCount", label = "我的收藏(条)")
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            MenuCard(
                title = "我的那一天",
                subtitle = "记录生日与纪念日，查看同年今日与天数",
                badge = null,
                onClick = onOpenMyDay
            )

            MenuCard(
                title = "我的收藏",
                subtitle = "随时回顾收藏的历史事件",
                badge = if (favCount > 0) "$favCount 条" else null,
                onClick = onOpenFavorites
            )

            MenuCard(
                title = "每日历史晨报",
                subtitle = "定时推送今日宜忌与历史上的今天",
                badge = briefSummary,
                onClick = onOpenMorningBrief
            )
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = ComposeColor.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = ComposeColor(0xFFFFE4B5),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun MenuCard(
    title: String,
    subtitle: String,
    badge: String?,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PaperCard,
        border = BorderStroke(1.dp, BorderSand),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = InkDark,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = InkMuted,
                    fontSize = 12.sp
                )
            }
            if (!badge.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = badge,
                    color = FireRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "›",
                color = InkMuted,
                fontSize = 20.sp
            )
        }
    }
}
