package com.animee.todayhistory.ui.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.animee.todayhistory.MainActivity
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.ui.HistoryDescActivity
import com.animee.todayhistory.ui.InsightScreen
import com.animee.todayhistory.util.AlmanacInsightHelper

/**
 * 底部「趣味」Tab（Jetpack Compose），复用 InsightScreen
 */
class InsightFragment : Fragment() {

    private var dateLabelState by mutableStateOf("")
    private var yinliState by mutableStateOf("")
    private var oneLinerState by mutableStateOf("")
    private var cardsState by mutableStateOf<List<AlmanacInsightHelper.InsightCardData>>(emptyList())
    private var eventsState by mutableStateOf<List<HistoryBean.ResultBean>>(emptyList())
    private var progressRefreshTrigger by mutableIntStateOf(0)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        refreshFromHome()
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                MaterialTheme {
                    InsightScreen(
                        dateLabel = dateLabelState,
                        yinli = yinliState,
                        oneLiner = oneLinerState,
                        cards = cardsState,
                        events = eventsState,
                        initialTab = 0,
                        showBackButton = false,
                        bottomPaddingDp = 104,
                        refreshTrigger = progressRefreshTrigger,
                        onBack = {},
                        onOpenEventDetail = { eventId, eventDate ->
                            val ctx = context ?: return@InsightScreen
                            val detailIntent = Intent(ctx, HistoryDescActivity::class.java).apply {
                                putExtra("hisId", eventId)
                                putExtra("hisDate", eventDate)
                            }
                            startActivity(detailIntent)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshFromHome()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) {
            refreshFromHome()
        }
    }

    fun refreshFromHome() {
        progressRefreshTrigger++
        val snapshot = (activity as? MainActivity)?.getHomeSnapshot() ?: return
        val r = snapshot.huangLi?.result
        dateLabelState = snapshot.date
        yinliState = r?.yinli.orEmpty()
        oneLinerState = AlmanacInsightHelper.buildDailyOneLiner(r?.yi, r?.ji, r?.chongsha)
        cardsState = listOf(
            AlmanacInsightHelper.explainBaiji(r?.baiji),
            AlmanacInsightHelper.explainChongsha(r?.chongsha),
            AlmanacInsightHelper.explainGods("吉神宜趋", r?.jishen, isPositive = true),
            AlmanacInsightHelper.explainGods("凶神宜忌", r?.xiongshen, isPositive = false)
        )
        eventsState = snapshot.history?.result.orEmpty()
    }
}
