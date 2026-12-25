package com.animee.todayhistory

import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.LaoHuangliBean
import com.animee.todayhistory.databinding.ActivityMainBinding
import com.animee.todayhistory.ui.fragment.FavoritesFragment
import com.animee.todayhistory.ui.fragment.HomeFragment
import com.animee.todayhistory.ui.fragment.InsightFragment
import com.animee.todayhistory.ui.fragment.MineFragment
import com.animee.todayhistory.ui.widget.AlmanacNavTab
import com.animee.todayhistory.ui.widget.FloatingAlmanacNavBar

/**
 * 单 Activity 主容器：顶部/主体由 4 个 Fragment（show/hide 保留状态）承载，
 * 底部常驻 Compose 悬浮圆角宣纸岛导航栏
 */
class MainActivity : AppCompatActivity() {

    data class HomeSnapshot(
        val date: String,
        val huangLi: LaoHuangliBean?,
        val history: HistoryBean?
    )

    private lateinit var binding: ActivityMainBinding
    private var selectedTabState by mutableStateOf(AlmanacNavTab.HOME)

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.AppTheme)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            binding.splashOverlay.visibility = View.VISIBLE
            binding.splashOverlay.alpha = 1f
            binding.splashLogoIv.scaleX = 0.94f
            binding.splashLogoIv.scaleY = 0.94f
            binding.splashLogoIv.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(220L)
                .start()
            binding.splashOverlay.postDelayed({
                if (!isFinishing && !isDestroyed) {
                    binding.splashOverlay.animate()
                        .alpha(0f)
                        .setDuration(260L)
                        .withEndAction {
                            binding.splashOverlay.visibility = View.GONE
                        }
                        .start()
                }
            }, 550L)
        }

        if (savedInstanceState == null) {
            if (MainModel.getLaohuangliDate().isEmpty()) {
                MainModel.getTime()
            }
            supportFragmentManager.beginTransaction()
                .add(binding.mainFragmentContainer.id, HomeFragment(), TAG_HOME)
                .commitNow()
            selectedTabState = AlmanacNavTab.HOME
        } else {
            val savedDate = savedInstanceState.getString(KEY_SELECTED_DATE)
            if (!savedDate.isNullOrBlank()) {
                val parts = savedDate.split("-")
                val y = parts.getOrNull(0)?.toIntOrNull()
                val m = parts.getOrNull(1)?.toIntOrNull()
                val d = parts.getOrNull(2)?.toIntOrNull()
                if (y != null && m != null && d != null) {
                    MainModel.updateTime(y, m - 1, d)
                }
            } else if (MainModel.getLaohuangliDate().isEmpty()) {
                MainModel.getTime()
            }
            val savedTabName = savedInstanceState.getString(KEY_SELECTED_TAB)
            selectedTabState = AlmanacNavTab.values()
                .firstOrNull { it.name == savedTabName } ?: AlmanacNavTab.HOME
        }

        binding.mainBottomNav.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        binding.mainBottomNav.setContent {
            MaterialTheme {
                FloatingAlmanacNavBar(
                    selectedTab = selectedTabState,
                    onSelectTab = { tab -> selectTab(tab) }
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SELECTED_TAB, selectedTabState.name)
        outState.putString(KEY_SELECTED_DATE, MainModel.getLaohuangliDate())
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (selectedTabState == AlmanacNavTab.HOME) {
            val consumed = (supportFragmentManager.findFragmentByTag(TAG_HOME) as? HomeFragment)
                ?.handleDispatchTouchEvent(ev) == true
            if (consumed) {
                val cancel = MotionEvent.obtain(ev)
                cancel.action = MotionEvent.ACTION_CANCEL
                super.dispatchTouchEvent(cancel)
                cancel.recycle()
                return true
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    fun selectTab(tab: AlmanacNavTab) {
        if (tab == selectedTabState) {
            if (tab == AlmanacNavTab.HOME) {
                (supportFragmentManager.findFragmentByTag(TAG_HOME) as? HomeFragment)?.scrollToTop()
            }
            return
        }

        val fm = supportFragmentManager
        val targetTag = tagFor(tab)
        val transaction = fm.beginTransaction()

        AlmanacNavTab.values().forEach { item ->
            val existing = fm.findFragmentByTag(tagFor(item))
            if (existing != null && item != tab) {
                transaction.hide(existing)
            }
        }

        var target = fm.findFragmentByTag(targetTag)
        if (target == null) {
            target = createFragmentFor(tab)
            transaction.add(binding.mainFragmentContainer.id, target, targetTag)
        } else {
            transaction.show(target)
        }

        transaction.commit()
        selectedTabState = tab
    }

    fun getHomeSnapshot(): HomeSnapshot {
        val home = supportFragmentManager.findFragmentByTag(TAG_HOME) as? HomeFragment
        return HomeSnapshot(
            date = MainModel.getLaohuangliDate(),
            huangLi = home?.currentHuangLiBean,
            history = home?.currentHistoryBean
        )
    }

    fun onHomeDataUpdated() {
        (supportFragmentManager.findFragmentByTag(TAG_INSIGHT) as? InsightFragment)
            ?.refreshFromHome()
    }

    private fun tagFor(tab: AlmanacNavTab): String = when (tab) {
        AlmanacNavTab.HOME -> TAG_HOME
        AlmanacNavTab.FAVORITES -> TAG_FAVORITES
        AlmanacNavTab.INSIGHT -> TAG_INSIGHT
        AlmanacNavTab.MINE -> TAG_MINE
    }

    private fun createFragmentFor(tab: AlmanacNavTab): Fragment = when (tab) {
        AlmanacNavTab.HOME -> HomeFragment()
        AlmanacNavTab.FAVORITES -> FavoritesFragment()
        AlmanacNavTab.INSIGHT -> InsightFragment()
        AlmanacNavTab.MINE -> MineFragment()
    }

    companion object {
        private const val TAG_HOME = "tab_home"
        private const val TAG_FAVORITES = "tab_favorites"
        private const val TAG_INSIGHT = "tab_insight"
        private const val TAG_MINE = "tab_mine"
        private const val KEY_SELECTED_TAB = "key_selected_tab"
        private const val KEY_SELECTED_DATE = "key_selected_date"
    }
}
