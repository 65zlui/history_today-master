package com.animee.todayhistory.ui

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import androidx.core.content.ContextCompat
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.databinding.ItemMainTimelineBinding

class HistoryAdapter(
    var context: Context?,
    var mDatas: MutableList<HistoryBean.ResultBean>,
    private val onFavoriteToggle: ((HistoryBean.ResultBean) -> Unit)? = null
) : BaseAdapter() {

    private var favoriteIds: Set<String> = emptySet()

    fun setFavoriteIds(ids: Set<String>) {
        favoriteIds = ids
        notifyDataSetChanged()
    }

    override fun getCount(): Int = mDatas.size

    override fun getItem(position: Int): Any = mDatas[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val holder: ViewHolder
        if (convertView == null) {
            val binding = ItemMainTimelineBinding.inflate(LayoutInflater.from(context), parent, false)
            holder = ViewHolder(binding)
            binding.root.tag = holder
        } else {
            holder = convertView.tag as ViewHolder
        }

        val resultBean = mDatas[position]
        holder.binding.apply {
            // DataBinding: 绑定数据模型
            bean = resultBean
            itemMainLl.visibility = View.VISIBLE

            val toggleCallback = onFavoriteToggle
            if (toggleCallback != null) {
                val isFav = !resultBean.e_id.isNullOrBlank() && favoriteIds.contains(resultBean.e_id)
                itemMainFavBtn.visibility = View.VISIBLE
                itemMainFavBtn.text = if (isFav) "★" else "☆"
                val fireRed = context?.let { ContextCompat.getColor(it, R.color.fireRed) }
                    ?: Color.parseColor("#B22222")
                itemMainFavBtn.setTextColor(if (isFav) fireRed else Color.parseColor("#C2A88B"))
                itemMainFavBtn.setOnClickListener {
                    toggleCallback(resultBean)
                }
            } else {
                itemMainFavBtn.visibility = View.GONE
                itemMainFavBtn.setOnClickListener(null)
            }
            // 确保立即更新
            executePendingBindings()
        }

        return holder.binding.root
    }

    private class ViewHolder(val binding: ItemMainTimelineBinding)
}
