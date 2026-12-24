package com.animee.todayhistory.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.data.FavoritesStore
import com.animee.todayhistory.ui.HistoryDescActivity

private val FavParchmentBg = Color(0xFFFDF5E6)
private val FavPaperCard = Color(0xFFFFFDF9)
private val FavFireRed = Color(0xFFB22222)
private val FavInkDark = Color(0xFF2F241D)
private val FavInkMuted = Color(0xFF6D5A4B)
private val FavBorderSand = Color(0xFFE5D3BE)

/**
 * 底部「收藏」Tab（Jetpack Compose）
 */
class FavoritesFragment : Fragment() {

    private var favoritesState by mutableStateOf<List<HistoryBean.ResultBean>>(emptyList())

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        refreshFavorites()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                MaterialTheme {
                    FavoritesScreen(
                        items = favoritesState,
                        onOpenDetail = { item ->
                            val intent = Intent(requireContext(), HistoryDescActivity::class.java).apply {
                                putExtra("hisId", item.e_id)
                                putExtra("hisDate", item.date)
                            }
                            startActivity(intent)
                        },
                        onRemoveFavorite = { item ->
                            FavoritesStore.toggle(requireContext(), item)
                            Toast.makeText(requireContext(), "已取消收藏", Toast.LENGTH_SHORT).show()
                            refreshFavorites()
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshFavorites()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            refreshFavorites()
        }
    }

    private fun refreshFavorites() {
        val ctx = context ?: return
        favoritesState = FavoritesStore.getAll(ctx)
    }
}

@Composable
private fun FavoritesScreen(
    items: List<HistoryBean.ResultBean>,
    onOpenDetail: (HistoryBean.ResultBean) -> Unit,
    onRemoveFavorite: (HistoryBean.ResultBean) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            items
        } else {
            items.filter {
                it.title?.contains(trimmed, ignoreCase = true) == true ||
                    it.date?.contains(trimmed, ignoreCase = true) == true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FavParchmentBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "我的收藏",
                color = FavInkDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            Text(
                text = "共 ${filtered.size} 条",
                color = FavInkMuted,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = FavFireRed)

        // 搜索栏
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.dp, FavBorderSand),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .height(40.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "搜索收藏标题或年份",
                            color = Color(0xFF9A8876),
                            fontSize = 13.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = FavInkDark, fontSize = 13.sp),
                        cursorBrush = SolidColor(FavFireRed),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    Text(
                        text = "×",
                        color = FavInkMuted,
                        fontSize = 18.sp,
                        modifier = Modifier
                            .clickable { query = "" }
                            .padding(horizontal = 6.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 104.dp, start = 24.dp, end = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (query.isNotBlank()) {
                        "未找到与「$query」相关的收藏"
                    } else {
                        "还没有收藏的历史事件\n在事件列表或详情页点 ☆ 即可收藏"
                    },
                    color = FavInkMuted,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(
                    filtered,
                    key = { index, item -> "${item.e_id?.takeIf { it.isNotBlank() } ?: item.title.orEmpty()}_$index" }
                ) { _, item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = FavPaperCard,
                        border = BorderStroke(1.dp, FavBorderSand),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDetail(item) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (!item.date.isNullOrBlank()) {
                                    Text(
                                        text = item.date,
                                        color = FavFireRed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                }
                                Text(
                                    text = item.title.orEmpty(),
                                    color = FavInkDark,
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "★",
                                color = FavFireRed,
                                fontSize = 20.sp,
                                modifier = Modifier
                                    .clickable { onRemoveFavorite(item) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
