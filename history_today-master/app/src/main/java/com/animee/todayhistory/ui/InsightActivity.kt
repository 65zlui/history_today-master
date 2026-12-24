package com.animee.todayhistory.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.util.AlmanacInsightHelper
import com.animee.todayhistory.util.AlmanacInsightHelper.InsightCardData

private val ParchmentBg = Color(0xFFFDF5E6)
private val PaperCard = Color(0xFFFFFDF9)
private val FireRed = Color(0xFFB22222)
private val InkDark = Color(0xFF2F241D)
private val InkMuted = Color(0xFF6D5A4B)
private val BorderSand = Color(0xFFE5D3BE)
private val AuspiciousGreen = Color(0xFF2E7D32)
private val SoftGreenBg = Color(0xFFEAF5EB)
private val SoftRedBg = Color(0xFFFBEAEA)

/**
 * 趣味解读 & 历史冷知识小问答（首个 Jetpack Compose 试点页面）
 */
class InsightActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val dateLabel = intent.getStringExtra(EXTRA_DATE).orEmpty()
        val yinli = intent.getStringExtra(EXTRA_YINLI).orEmpty()
        val yi = intent.getStringExtra(EXTRA_YI).orEmpty()
        val ji = intent.getStringExtra(EXTRA_JI).orEmpty()
        val baiji = intent.getStringExtra(EXTRA_BAIJI).orEmpty()
        val chongsha = intent.getStringExtra(EXTRA_CHONGSHA).orEmpty()
        val jishen = intent.getStringExtra(EXTRA_JISHEN).orEmpty()
        val xiongshen = intent.getStringExtra(EXTRA_XIONGSHEN).orEmpty()
        val initialTab = intent.getIntExtra(EXTRA_INITIAL_TAB, 0)

        @Suppress("DEPRECATION")
        val historyBean = intent.getSerializableExtra(EXTRA_HISTORY) as? HistoryBean
        val events = historyBean?.result.orEmpty()

        val oneLiner = AlmanacInsightHelper.buildDailyOneLiner(yi, ji, chongsha)
        val cards = listOf(
            AlmanacInsightHelper.explainBaiji(baiji),
            AlmanacInsightHelper.explainChongsha(chongsha),
            AlmanacInsightHelper.explainGods("吉神宜趋", jishen, isPositive = true),
            AlmanacInsightHelper.explainGods("凶神宜忌", xiongshen, isPositive = false)
        )

        setContent {
            MaterialTheme {
                InsightScreen(
                    dateLabel = dateLabel,
                    yinli = yinli,
                    oneLiner = oneLiner,
                    cards = cards,
                    events = events,
                    initialTab = initialTab,
                    onBack = { finish() },
                    onOpenEventDetail = { eventId, eventDate ->
                        val detailIntent = Intent(this, HistoryDescActivity::class.java).apply {
                            putExtra("hisId", eventId)
                            putExtra("hisDate", eventDate)
                        }
                        startActivity(detailIntent)
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_DATE = "extra_date"
        const val EXTRA_YINLI = "extra_yinli"
        const val EXTRA_YI = "extra_yi"
        const val EXTRA_JI = "extra_ji"
        const val EXTRA_BAIJI = "extra_baiji"
        const val EXTRA_CHONGSHA = "extra_chongsha"
        const val EXTRA_JISHEN = "extra_jishen"
        const val EXTRA_XIONGSHEN = "extra_xiongshen"
        const val EXTRA_HISTORY = "extra_history"
        const val EXTRA_INITIAL_TAB = "extra_initial_tab"
    }
}

@Composable
internal fun InsightScreen(
    dateLabel: String,
    yinli: String,
    oneLiner: String,
    cards: List<InsightCardData>,
    events: List<HistoryBean.ResultBean>,
    initialTab: Int,
    showBackButton: Boolean = true,
    bottomPaddingDp: Int = 28,
    onBack: () -> Unit,
    onOpenEventDetail: (eventId: String, eventDate: String?) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ParchmentBg)
    ) {
        // 顶部栏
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
                text = "趣味解读",
                color = InkDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = "Compose",
                color = InkMuted,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = FireRed)

        // 双 Tab 胶囊切换
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TabPill(
                text = "黄历白话",
                selected = selectedTab == 0,
                modifier = Modifier.weight(1f),
                onClick = { selectedTab = 0 }
            )
            TabPill(
                text = "历史问答",
                selected = selectedTab == 1,
                modifier = Modifier.weight(1f),
                onClick = { selectedTab = 1 }
            )
        }

        if (selectedTab == 0) {
            PlainTalkTab(
                dateLabel = dateLabel,
                yinli = yinli,
                oneLiner = oneLiner,
                cards = cards,
                bottomPaddingDp = bottomPaddingDp
            )
        } else {
            QuizTab(
                events = events,
                bottomPaddingDp = bottomPaddingDp,
                onOpenEventDetail = onOpenEventDetail
            )
        }
    }
}

@Composable
private fun TabPill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) FireRed else Color.White,
        border = BorderStroke(1.dp, if (selected) FireRed else BorderSand)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = if (selected) Color.White else FireRed,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PlainTalkTab(
    dateLabel: String,
    yinli: String,
    oneLiner: String,
    cards: List<InsightCardData>,
    bottomPaddingDp: Int
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPaddingDp.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FireRed,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = buildString {
                            append("今日一句话")
                            if (dateLabel.isNotBlank()) append(" · $dateLabel")
                        },
                        color = Color(0xFFFFE4B5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = oneLiner,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp
                    )
                    if (yinli.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "农历 $yinli",
                            color = Color(0xFFFFF0DF),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        items(cards) { card ->
            ExpandableInsightCard(card = card)
        }

        item {
            Text(
                text = "说明：当前为本地白话规则解读，离线可用、不消耗额外额度。",
                color = InkMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun ExpandableInsightCard(card: InsightCardData) {
    var expanded by remember { mutableStateOf(true) }
    val accentColor = if (card.isPositive) AuspiciousGreen else FireRed

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PaperCard,
        border = BorderStroke(1.dp, BorderSand),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 16.dp)
                        .background(accentColor, RoundedCornerShape(2.dp))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = card.category,
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (expanded) "收起 ▲" else "展开 ▼",
                    color = InkMuted,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "原文：${card.original}",
                color = InkMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (card.isPositive) SoftGreenBg else SoftRedBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = card.plainText,
                                color = InkDark,
                                fontSize = 14.sp,
                                lineHeight = 22.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "小贴士：${card.tip}",
                                color = InkMuted,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizTab(
    events: List<HistoryBean.ResultBean>,
    bottomPaddingDp: Int,
    onOpenEventDetail: (eventId: String, eventDate: String?) -> Unit
) {
    var roundSeed by remember { mutableIntStateOf(0) }
    val questions = remember(events, roundSeed) {
        AlmanacInsightHelper.generateQuiz(events, maxQuestions = 5)
    }
    var currentIndex by remember(events, roundSeed) { mutableIntStateOf(0) }
    var selectedOption by remember(events, roundSeed, currentIndex) { mutableStateOf<Int?>(null) }
    var score by remember(events, roundSeed) { mutableIntStateOf(0) }
    var finished by remember(events, roundSeed) { mutableStateOf(false) }

    if (questions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "当前日期的历史事件较少，暂无法自动生成问答。\n请回到首页等待数据加载完成或换一个日期试试。",
                color = InkMuted,
                fontSize = 14.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPaddingDp.dp)
    ) {
        item {
            if (finished) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperCard,
                    border = BorderStroke(1.dp, FireRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "本轮挑战完成",
                            color = FireRed,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$score / ${questions.size}",
                            color = FireRed,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                score == questions.size -> "满分！你是行走的历史小百科"
                                score >= (questions.size + 1) / 2 -> "答得不错，对这段历史很有感觉"
                                else -> "没关系，点几篇史料看看就能轻松通关"
                            },
                            color = InkMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { roundSeed++ },
                            colors = ButtonDefaults.buttonColors(containerColor = FireRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("再来一局", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val question = questions[currentIndex]
                val answered = selectedOption != null

                // 进度条与得分
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "第 ${currentIndex + 1} / ${questions.size} 题",
                        color = InkMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "当前得分：$score",
                        color = FireRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = FireRed,
                    trackColor = BorderSand
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 题干卡片
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperCard,
                    border = BorderStroke(1.dp, BorderSand),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "冷知识小问答",
                            color = FireRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = question.prompt,
                            color = InkDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 27.sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // 四个选项
                        question.options.forEachIndexed { idx, option ->
                            val isSelected = selectedOption == idx
                            val isCorrect = idx == question.correctIndex

                            val bgColor = when {
                                !answered -> Color.White
                                isCorrect -> SoftGreenBg
                                isSelected && !isCorrect -> SoftRedBg
                                else -> Color.White
                            }
                            val borderColor = when {
                                !answered -> BorderSand
                                isCorrect -> AuspiciousGreen
                                isSelected && !isCorrect -> FireRed
                                else -> BorderSand
                            }
                            val textColor = when {
                                !answered -> InkDark
                                isCorrect -> AuspiciousGreen
                                isSelected && !isCorrect -> FireRed
                                else -> InkMuted
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .border(1.2.dp, borderColor, RoundedCornerShape(10.dp))
                                    .clickable(enabled = !answered) {
                                        selectedOption = idx
                                        if (idx == question.correctIndex) {
                                            score++
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = option,
                                    color = textColor,
                                    fontSize = 15.sp,
                                    fontWeight = if (answered && (isCorrect || isSelected)) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    }
                                )
                            }
                        }

                        // 解析与下一题
                        AnimatedVisibility(visible = answered) {
                            Column(modifier = Modifier.padding(top = 14.dp)) {
                                val right = selectedOption == question.correctIndex
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (right) SoftGreenBg else SoftRedBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = (if (right) "答对了！ " else "差一点！ ") + question.explanation,
                                        color = if (right) AuspiciousGreen else FireRed,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val eventId = question.eventId
                                    if (!eventId.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = { onOpenEventDetail(eventId, question.eventDate) },
                                            border = BorderStroke(1.dp, FireRed),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("看详情", color = FireRed, fontSize = 13.sp)
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            if (currentIndex < questions.lastIndex) {
                                                currentIndex++
                                            } else {
                                                finished = true
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = FireRed),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (currentIndex < questions.lastIndex) "下一题" else "查看成绩",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
