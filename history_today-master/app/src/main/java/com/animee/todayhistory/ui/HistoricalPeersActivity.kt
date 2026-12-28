package com.animee.todayhistory.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.appcompat.app.AlertDialog as AppCompatAlertDialog
import com.animee.todayhistory.data.MyDayPrefs
import com.animee.todayhistory.poster.PosterPreviewDialog
import com.animee.todayhistory.poster.PosterRenderer
import com.animee.todayhistory.util.HistoricalPeersHelper
import com.animee.todayhistory.util.HistoricalPeersHelper.HistoricalPeer
import java.util.Calendar

private val PeersParchmentBg = Color(0xFFFDF5E6)
private val PeersPaperCard = Color(0xFFFFFDF9)
private val PeersFireRed = Color(0xFFB22222)
private val PeersSoftRed = Color(0xFFFBEAEA)
private val PeersInkDark = Color(0xFF2F241D)
private val PeersInkMuted = Color(0xFF6D5A4B)
private val PeersBorderSand = Color(0xFFE5D3BE)

/**
 * 「历史上的同龄人」页面（Jetpack Compose · Claude Android 极简编辑风排布）
 */
class HistoricalPeersActivity : ComponentActivity() {

    private var posterDialog: AppCompatAlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val initialPair = resolveInitialAgeAndYear(currentYear)

        setContent {
            MaterialTheme {
                HistoricalPeersScreen(
                    initialAge = initialPair.first,
                    currentYear = currentYear,
                    initialBirthYear = initialPair.second,
                    onBack = { finish() },
                    onShareText = { age, birthYear, peers ->
                        val text = buildString {
                            append("与我同岁（$age 岁")
                            if (birthYear != null) append(" · ${birthYear}年生")
                            append("）的历史瞬间：\n")
                            peers.take(3).forEach {
                                append("· ${it.dynasty} · ${it.name}：${it.headline}\n")
                            }
                            append("—— 来自「历史上的今天」")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        try {
                            startActivity(Intent.createChooser(sendIntent, "分享历史上的同龄人"))
                        } catch (_: Exception) {
                        }
                    },
                    onGeneratePoster = { age, birthYear, peers ->
                        if (isFinishing || isDestroyed) return@HistoricalPeersScreen
                        val bitmap = PosterRenderer.renderPeersPoster(age, birthYear, peers)
                        posterDialog?.dismiss()
                        posterDialog = PosterPreviewDialog(this, bitmap).show()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        posterDialog?.dismiss()
        posterDialog = null
        super.onDestroy()
    }

    private fun resolveInitialAgeAndYear(currentYear: Int): Pair<Int, Int> {
        val extraAge = intent.getIntExtra(EXTRA_AGE, -1)
        val extraBirthYear = intent.getIntExtra(EXTRA_BIRTH_YEAR, -1)
        if (extraAge in 10..80) {
            val birth = if (extraBirthYear in (currentYear - 80)..(currentYear - 10) &&
                kotlin.math.abs((currentYear - extraBirthYear) - extraAge) <= 1
            ) {
                extraBirthYear
            } else {
                currentYear - extraAge
            }
            return extraAge to birth
        }
        val saved = MyDayPrefs.getAll(this)
        val lastId = MyDayPrefs.getLastSelectedId(this)
        val entry = saved.firstOrNull { it.id == lastId } ?: saved.firstOrNull()
        if (entry != null) {
            val computed = HistoricalPeersHelper.calculateAge(entry.year, entry.month, entry.day)
            val birth = if (entry.year in (currentYear - 80)..(currentYear - 10) &&
                kotlin.math.abs((currentYear - entry.year) - computed) <= 1
            ) {
                entry.year
            } else {
                currentYear - computed
            }
            return computed to birth
        }
        return 22 to (currentYear - 22)
    }

    companion object {
        const val EXTRA_AGE = "extra_age"
        const val EXTRA_BIRTH_YEAR = "extra_birth_year"
    }
}

@Composable
private fun HistoricalPeersScreen(
    initialAge: Int,
    currentYear: Int,
    initialBirthYear: Int,
    onBack: () -> Unit,
    onShareText: (age: Int, birthYear: Int?, peers: List<HistoricalPeer>) -> Unit,
    onGeneratePoster: (age: Int, birthYear: Int?, peers: List<HistoricalPeer>) -> Unit
) {
    var selectedAge by rememberSaveable { mutableIntStateOf(initialAge.coerceIn(10, 80)) }
    var useInitialBirthYear by rememberSaveable { mutableStateOf(true) }
    var showAgeDialog by rememberSaveable { mutableStateOf(false) }
    var selectedPeer by remember { mutableStateOf<HistoricalPeer?>(null) }

    val birthYear = if (useInitialBirthYear) initialBirthYear else (currentYear - selectedAge)
    val peers = remember(selectedAge) { HistoricalPeersHelper.peersForAge(selectedAge, minCount = 3, maxCount = 5) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PeersParchmentBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 极简顶栏（返回 / 居中衬线标题 / 分享）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = "←",
                    color = PeersInkDark,
                    fontSize = 22.sp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
                        .clickable { onBack() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                Text(
                    text = "历史上的同龄人",
                    color = PeersInkDark,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
                Text(
                    text = "分享",
                    color = PeersFireRed,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onShareText(selectedAge, birthYear, peers) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero 区域
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "与你同岁的历史瞬间",
                            color = PeersInkMuted,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$selectedAge 岁",
                            color = PeersFireRed,
                            fontSize = 52.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = PeersPaperCard,
                            border = BorderStroke(1.dp, PeersBorderSand),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showAgeDialog = true }
                        ) {
                            Text(
                                text = "${birthYear}年生 · 切换年龄 ▾",
                                color = PeersInkDark,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // 细线编辑风人物卡片流
                items(peers, key = { "${it.name}_${it.age}" }) { peer ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PeersPaperCard,
                        border = BorderStroke(1.dp, PeersBorderSand),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPeer = peer }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = PeersSoftRed
                                ) {
                                    Text(
                                        text = peer.dynasty,
                                        color = PeersFireRed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = if (peer.age == selectedAge) peer.yearLabel else "时年 ${peer.age} 岁 · ${peer.yearLabel}",
                                    color = PeersInkMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = peer.name,
                                color = PeersInkDark,
                                fontSize = 20.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = peer.headline,
                                    color = PeersInkMuted,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "看故事 →",
                                    color = PeersFireRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "点击任意人物可展开完整典故",
                        color = PeersInkMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                }
            }
        }

        // 底部唯一朱砂红胶囊主按钮
        Button(
            onClick = { onGeneratePoster(selectedAge, birthYear, peers) },
            colors = ButtonDefaults.buttonColors(containerColor = PeersFireRed),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .height(50.dp)
        ) {
            Text(
                text = "生成同龄人撕历海报",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // 切换年龄弹窗
    if (showAgeDialog) {
        val quickAges = listOf(18, 22, 25, 30, 35, 40)
        AlertDialog(
            onDismissRequest = { showAgeDialog = false },
            containerColor = PeersPaperCard,
            title = {
                Text(
                    text = "切换年龄",
                    color = PeersInkDark,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (selectedAge > 10) {
                                    selectedAge--
                                    useInitialBirthYear = false
                                }
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PeersBorderSand),
                            modifier = Modifier.size(44.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("−", color = PeersFireRed, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "$selectedAge 岁",
                            color = PeersFireRed,
                            fontSize = 32.sp,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = {
                                if (selectedAge < 80) {
                                    selectedAge++
                                    useInitialBirthYear = false
                                }
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PeersBorderSand),
                            modifier = Modifier.size(44.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("+", color = PeersFireRed, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAges.take(3).forEach { q ->
                            QuickAgeChip(
                                age = q,
                                selected = selectedAge == q,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    selectedAge = q
                                    useInitialBirthYear = false
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAges.drop(3).forEach { q ->
                            QuickAgeChip(
                                age = q,
                                selected = selectedAge == q,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    selectedAge = q
                                    useInitialBirthYear = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAgeDialog = false }) {
                    Text("确定", color = PeersFireRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // 典故详情弹窗
    selectedPeer?.let { peer ->
        AlertDialog(
            onDismissRequest = { selectedPeer = null },
            containerColor = PeersPaperCard,
            title = {
                Column {
                    Text(
                        text = "${peer.dynasty} · ${peer.age}岁 · ${peer.yearLabel}",
                        color = PeersFireRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = peer.name,
                        color = PeersInkDark,
                        fontSize = 22.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = peer.headline,
                        color = PeersInkDark,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = peer.story,
                        color = PeersInkMuted,
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedPeer = null }) {
                    Text("知道了", color = PeersFireRed, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun QuickAgeChip(
    age: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) PeersSoftRed else PeersParchmentBg,
        border = BorderStroke(1.dp, if (selected) PeersFireRed else PeersBorderSand),
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "${age}岁",
                color = if (selected) PeersFireRed else PeersInkDark,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}
