package com.animee.todayhistory.ui

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean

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
        val view: View
        val holder: ViewHolder
        if (convertView == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_main_timeline, parent, false)
            holder = ViewHolder(view)
            view.tag = holder
        } else {
            view = convertView
            holder = view.tag as ViewHolder
        }

        val resultBean = mDatas[position]
        holder.timeLayout.visibility = View.VISIBLE
        holder.timeTv.text = resultBean.date
        holder.titleTv.text = resultBean.title

        val toggleCallback = onFavoriteToggle
        if (toggleCallback != null) {
            val isFav = resultBean.e_id != null && favoriteIds.contains(resultBean.e_id)
            holder.favBtn.visibility = View.VISIBLE
            holder.favBtn.text = if (isFav) "★" else "☆"
            val fireRed = context?.let { ContextCompat.getColor(it, R.color.fireRed) }
                ?: Color.parseColor("#B22222")
            holder.favBtn.setTextColor(if (isFav) fireRed else Color.parseColor("#C2A88B"))
            holder.favBtn.setOnClickListener {
                toggleCallback(resultBean)
            }
        } else {
            holder.favBtn.visibility = View.GONE
            holder.favBtn.setOnClickListener(null)
        }

        return view
    }

    internal class ViewHolder(itemView: View) {
        val timeTv: TextView = itemView.findViewById(R.id.item_main_time)
        val titleTv: TextView = itemView.findViewById(R.id.item_main_title)
        val timeLayout: LinearLayout = itemView.findViewById(R.id.item_main_ll)
        val favBtn: TextView = itemView.findViewById(R.id.item_main_fav_btn)
    }
}
