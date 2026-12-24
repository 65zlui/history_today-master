package com.animee.todayhistory.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.data.FavoritesStore
import com.animee.todayhistory.databinding.ActivityHistoryBinding
import com.animee.todayhistory.util.EraFilterHelper
import com.animee.todayhistory.util.EraFilterHelper.HistoryFilter

class HistoryActivity : AppCompatActivity(), View.OnClickListener {

    private lateinit var binding: ActivityHistoryBinding

    private val allSourceDatas = mutableListOf<HistoryBean.ResultBean>()
    private val mDatas = mutableListOf<HistoryBean.ResultBean>()
    private lateinit var adapter: HistoryAdapter
    private var historyBean: HistoryBean? = null

    private var currentFilter = HistoryFilter.ALL
    private var currentQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.historyIvBack.setOnClickListener(this)
        binding.historySearchClearBtn.setOnClickListener {
            binding.historySearchEt.setText("")
        }

        adapter = HistoryAdapter(this, mDatas) { item ->
            if (item.e_id.isNullOrBlank()) {
                Toast.makeText(this, "缺少事件编号，无法收藏", Toast.LENGTH_SHORT).show()
                return@HistoryAdapter
            }
            val nowFav = FavoritesStore.toggle(this, item)
            Toast.makeText(this, if (nowFav) "已加入收藏" else "已取消收藏", Toast.LENGTH_SHORT).show()
            applyFilterAndSearch()
        }
        binding.historyLv.adapter = adapter

        try {
            val bundle = intent.extras
            @Suppress("DEPRECATION")
            historyBean = bundle?.getSerializable("history") as? HistoryBean
            historyBean?.result?.let { list ->
                allSourceDatas.addAll(list)
            }
        } catch (_: Exception) {
            // 留空，交由 applyFilterAndSearch 统一展示空态
        }

        val initialFilterName = intent.getStringExtra(EXTRA_INITIAL_FILTER)
        if (!initialFilterName.isNullOrBlank()) {
            HistoryFilter.values().firstOrNull { it.name == initialFilterName }?.let {
                currentFilter = it
            }
        }

        binding.historySearchEt.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                currentQuery = s?.toString().orEmpty()
                binding.historySearchClearBtn.visibility = if (currentQuery.isNotEmpty()) View.VISIBLE else View.GONE
                applyFilterAndSearch()
            }
        })

        renderFilterChips()
        applyFilterAndSearch()

        binding.historyLv.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            if (position in mDatas.indices) {
                val intent = Intent(this, HistoryDescActivity::class.java)
                intent.putExtra("hisId", mDatas[position].e_id)
                intent.putExtra("hisDate", mDatas[position].date)
                startActivity(intent)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // 从详情页返回时同步收藏状态
        applyFilterAndSearch()
    }

    private fun renderFilterChips() {
        binding.historyFilterContainer.removeAllViews()
        val fireRed = ContextCompat.getColor(this, R.color.fireRed)
        val padH = dpToPx(14)
        val padV = dpToPx(6)
        val marginEnd = dpToPx(8)

        for (filter in HistoryFilter.values()) {
            val isSelected = filter == currentFilter
            val chip = TextView(this).apply {
                text = filter.label
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(padH, padV, padH, padV)
                setBackgroundResource(
                    if (isSelected) R.drawable.shichen_chip_selected else R.drawable.shichen_chip_normal
                )
                setTextColor(if (isSelected) Color.WHITE else fireRed)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    this.marginEnd = marginEnd
                }
                setOnClickListener {
                    if (currentFilter != filter) {
                        currentFilter = filter
                        renderFilterChips()
                        applyFilterAndSearch()
                    }
                }
            }
            binding.historyFilterContainer.addView(chip)
        }
    }

    private fun applyFilterAndSearch() {
        val favorites = FavoritesStore.getAll(this)
        val favoriteIds = favorites.mapNotNull { it.e_id?.takeIf(String::isNotBlank) }.toSet()
        val filtered = EraFilterHelper.filterList(
            source = allSourceDatas,
            favorites = favorites,
            filter = currentFilter,
            query = currentQuery
        )

        mDatas.clear()
        mDatas.addAll(filtered)
        adapter.setFavoriteIds(favoriteIds)

        // DataBinding: 设置变量
        binding.countText = "共 ${mDatas.size} 条"
        binding.isEmpty = mDatas.isEmpty()
        if (mDatas.isEmpty()) {
            binding.emptyText = when {
                currentQuery.isNotBlank() -> "未找到与「$currentQuery」相关的事件"
                currentFilter == HistoryFilter.FAVORITES -> "还没有收藏的历史事件\n点击卡片右侧 ☆ 即可收藏"
                currentFilter != HistoryFilter.ALL -> "当前年代分类下暂无历史事件"
                else -> "暂无数据"
            }
        }
        binding.executePendingBindings()
    }

    override fun onClick(v: View?) {
        if (v?.id == binding.historyIvBack.id) {
            finish()
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        const val EXTRA_INITIAL_FILTER = "extra_initial_filter"
    }
}
