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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.data.QuizProgressStore
import com.animee.todayhistory.data.QuizProgressStore.HistorianRank
import com.animee.todayhistory.util.AlmanacInsightHelper
import com.animee.todayhistory.util.AlmanacInsightHelper.InsightCardData
import com.animee.todayhistory.util.DynastyHelper.Dynasty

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
    refreshTrigger: Int = 0,
    onBack: () -> Unit,
    onOpenEventDetail: (eventId: String, eventDate: String?) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val context = LocalContext.current
    var progressState by remember(refreshTrigger) { mutableStateOf(QuizProgressStore.getState(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ParchmentBg)
    ) {
        // 顶部栏
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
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
                text = "趣味",
                color = InkDark,
                fontSize = 18.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Claude 风格三段胶囊切换条
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFF2EBD9),
            border = BorderStroke(1.dp, BorderSand)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                TabPill(
                    text = "朝代段位",
                    selected = selectedTab == 2,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        progressState = QuizProgressStore.getState(context)
                        selectedTab = 2
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> PlainTalkTab(
                dateLabel = dateLabel,
                yinli = yinli,
                oneLiner = oneLiner,
                cards = cards,
                bottomPaddingDp = bottomPaddingDp
            )
            1 -> QuizTab(
                events = events,
                bottomPaddingDp = bottomPaddingDp,
                onOpenEventDetail = onOpenEventDetail,
                onCorrectAnswer = { eventId, eventDate ->
                    progressState = QuizProgressStore.recordCorrectAnswer(context, eventId, eventDate)
                }
            )
            else -> RankAndDynastyTab(
                progressState = progressState,
                bottomPaddingDp = bottomPaddingDp,
                onGoQuiz = { selectedTab = 1 }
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
            .height(36.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(999.dp),
        color = if (selected) PaperCard else Color.Transparent,
        border = if (selected) BorderStroke(0.5.dp, BorderSand) else null
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                color = if (selected) FireRed else InkMuted,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

private fun rankAvatarRes(rank: HistorianRank): Int {
    return when (rank) {
        HistorianRank.SHUTONG -> R.drawable.cat_rank_shutong
        HistorianRank.XIUCAI -> R.drawable.cat_rank_xiucai
        HistorianRank.HANLIN -> R.drawable.cat_rank_hanlin
        HistorianRank.TAISHILING -> R.drawable.cat_rank_taishiling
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
    onOpenEventDetail: (eventId: String, eventDate: String?) -> Unit,
    onCorrectAnswer: (eventId: String?, eventDate: String?) -> Unit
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
                                            onCorrectAnswer(question.eventId, question.eventDate)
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

@Composable
private fun RankAndDynastyTab(
    progressState: QuizProgressStore.ProgressState,
    bottomPaddingDp: Int,
    onGoQuiz: () -> Unit
) {
    var previewRank by remember(progressState.rank) { mutableStateOf(progressState.rank) }
    var expandedDynastyId by remember { mutableStateOf<String?>(Dynasty.TANG_SONG.id) }
    val dynasties = Dynasty.entries
    val isPreviewingOther = previewRank != progressState.rank

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomPaddingDp.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 小猫史官段位卡
        item {
            val rank = progressState.rank
            val progress = QuizProgressStore.overallRankProgress(progressState.totalCorrect)
            val nextThreshold = rank.nextThreshold
            val remain = if (nextThreshold != null) (nextThreshold - progressState.totalCorrect).coerceAtLeast(0) else 0

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PaperCard,
                border = BorderStroke(1.dp, BorderSand),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = rankAvatarRes(previewRank)),
                            contentDescription = previewRank.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, BorderSand, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPreviewingOther) {
                                    "预览段位：${previewRank.title}"
                                } else {
                                    "当前段位：${rank.title}"
                                },
                                color = InkDark,
                                fontSize = 20.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = when {
                                    isPreviewingOther -> "累计答对 ${previewRank.minCorrect} 题即可解锁"
                                    rank.nextTitle != null -> "已答对 ${progressState.totalCorrect} 题 · 距「${rank.nextTitle}」还差 $remain 题"
                                    else -> "已答对 ${progressState.totalCorrect} 题 · 已登顶最高史官段位"
                                },
                                color = InkMuted,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFFF2EBD9))
                    ) {
                        if (progress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progress)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(FireRed)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HistorianRank.entries.forEach { step ->
                            val isCurrent = step == rank
                            val isPreviewed = step == previewRank
                            val unlocked = progressState.totalCorrect >= step.minCorrect
                            Text(
                                text = step.title,
                                color = when {
                                    isCurrent || isPreviewed -> FireRed
                                    unlocked -> InkDark
                                    else -> InkMuted
                                },
                                fontSize = 12.sp,
                                fontWeight = if (isCurrent || isPreviewed) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { previewRank = step }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        // 朝代时间轴标题
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "朝代时间轴",
                    color = InkDark,
                    fontSize = 17.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "点击展开 · 答对解锁",
                    color = InkMuted,
                    fontSize = 11.sp
                )
            }
        }

        // 竖向朝代节点列表
        itemsIndexed(dynasties, key = { _, d -> d.id }) { index, dynasty ->
            val unlocked = (progressState.dynastyCounts[dynasty] ?: 0).coerceAtMost(dynasty.targetCount)
            val isExpanded = expandedDynastyId == dynasty.id
            val isFirst = index == 0
            val isLast = index == dynasties.lastIndex

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧时间轴竖线 + 圆点
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(modifier = Modifier.fillMaxHeight()) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .align(Alignment.CenterHorizontally)
                                .background(if (isFirst) Color.Transparent else if (unlocked > 0) FireRed else BorderSand)
                        )
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .weight(1f)
                                .align(Alignment.CenterHorizontally)
                                .background(if (isLast) Color.Transparent else if (unlocked > 0) FireRed else BorderSand)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(if (isExpanded) 14.dp else 10.dp)
                            .clip(CircleShape)
                            .background(if (unlocked > 0 || isExpanded) FireRed else ParchmentBg)
                            .border(
                                width = 2.dp,
                                color = if (unlocked > 0 || isExpanded) FireRed else BorderSand,
                                shape = CircleShape
                            )
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PaperCard,
                    border = BorderStroke(
                        width = if (isExpanded) 1.dp else 0.8.dp,
                        color = if (isExpanded) FireRed.copy(alpha = 0.45f) else BorderSand
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            expandedDynastyId = if (isExpanded) null else dynasty.id
                        }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dynasty.label,
                                color = InkDark,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (unlocked > 0) SoftRedBg else Color(0xFFF2EBD9)
                            ) {
                                Text(
                                    text = if (unlocked > 0) "已解锁 $unlocked/${dynasty.targetCount}" else "待探索 0/${dynasty.targetCount}",
                                    color = if (unlocked > 0) FireRed else InkMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = isExpanded) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                Text(
                                    text = dynasty.periodDesc,
                                    color = InkMuted,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "去答历史题 →",
                                    color = FireRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onGoQuiz() }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
