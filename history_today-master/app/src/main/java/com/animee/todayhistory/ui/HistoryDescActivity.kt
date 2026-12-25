package com.animee.todayhistory.ui

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.HistoryDescBean
import com.animee.todayhistory.data.FavoritesStore
import com.animee.todayhistory.databinding.ActivityHistoryDescBinding
import com.animee.todayhistory.poster.PosterData
import com.animee.todayhistory.poster.PosterPreviewDialog
import com.animee.todayhistory.poster.PosterRenderer
import com.animee.todayhistory.util.ArticleTextFormatter
import com.animee.todayhistory.widget.WidgetDataStore
import com.squareup.picasso.Picasso
import java.util.Calendar
import kotlin.math.abs

class HistoryDescActivity : AppCompatActivity(), View.OnClickListener, HistoryDescContract.View {

    private val TAG = "HistoryDescActivity"
    private lateinit var binding: ActivityHistoryDescBinding

    private var activeDialog: Dialog? = null
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var eventId: String? = null
    private var eventDate: String? = null
    private var resultBean: HistoryDescBean.ResultBean? = null
    private var validPics: List<HistoryDescBean.ResultBean.PicUrlBean> = emptyList()
    private var selectedPicIndex = 0
    private var fontLevelIndex = 1 // 0=小号, 1=标准, 2=大号, 3=特大

    private var presenter: HistoryDescPresenter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryDescBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initViews()
        restoreFontPreference()

        eventId = intent.getStringExtra("hisId")
        eventDate = intent.getStringExtra("hisDate")
        
        // DataBinding: 设置初始日期变量
        binding.eventDate = eventDate

        presenter = HistoryDescPresenter(this)
        loadDetail()
    }

    private fun initViews() {
        binding.descBackIv.setOnClickListener(this)
        binding.descShareIv.setOnClickListener(this)
        binding.descFontBtn.setOnClickListener(this)
        binding.descRetryBtn.setOnClickListener(this)
        binding.descBtnFavorite.setOnClickListener(this)
        binding.descBtnCopy.setOnClickListener(this)
        binding.descBtnShareBottom.setOnClickListener(this)
        binding.descIvPic.setOnClickListener(this)
        binding.descIvPic.setOnTouchListener { v, event -> handleGallerySwipe(v, event) }

        binding.descScrollView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            updateReadingProgress(scrollY)
        }
    }

    private fun loadDetail() {
        val id = eventId
        if (id.isNullOrBlank()) {
            showErrorState("缺少事件编号，无法加载详情")
            return
        }
        binding.descLoadingLayout.visibility = View.VISIBLE
        binding.descErrorLayout.visibility = View.GONE
        binding.descScrollView.visibility = View.GONE
        binding.descReadingProgress.progress = 0
        presenter?.loadGet(id)
    }

    override fun onDestroy() {
        activeDialog?.dismiss()
        activeDialog = null
        Picasso.get().cancelRequest(binding.descIvPic)
        super.onDestroy()
        presenter?.onDestroy()
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.desc_back_iv -> finish()
            R.id.desc_share_iv, R.id.desc_btn_share_bottom -> showShareChooser()
            R.id.desc_font_btn -> cycleFontSize()
            R.id.desc_retry_btn -> loadDetail()
            R.id.desc_btn_favorite -> toggleFavorite()
            R.id.desc_btn_copy -> copyFullArticle()
            R.id.desc_iv_pic -> showFullImagePreview()
        }
    }

    private fun restoreFontPreference() {
        val prefs = getSharedPreferences(PREF_READER, Context.MODE_PRIVATE)
        fontLevelIndex = prefs.getInt(KEY_FONT_LEVEL, 1).coerceIn(0, FONT_SIZES_SP.lastIndex)
        applyFontSize()
    }

    private fun cycleFontSize() {
        fontLevelIndex = (fontLevelIndex + 1) % FONT_SIZES_SP.size
        getSharedPreferences(PREF_READER, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FONT_LEVEL, fontLevelIndex)
            .apply()
        applyFontSize()
        Toast.makeText(this, "正文字号：${FONT_LABELS[fontLevelIndex]}", Toast.LENGTH_SHORT).show()
    }

    private fun applyFontSize() {
        binding.descTvContent.setTextSize(TypedValue.COMPLEX_UNIT_SP, FONT_SIZES_SP[fontLevelIndex])
        binding.descFontBtn.text = "A ${FONT_LABELS[fontLevelIndex]}"
        binding.descScrollView.post { updateReadingProgress(binding.descScrollView.scrollY) }
    }

    private fun updateReadingProgress(scrollY: Int) {
        val child = binding.descScrollView.getChildAt(0) ?: return
        val visibleHeight = binding.descScrollView.height - binding.descScrollView.paddingTop - binding.descScrollView.paddingBottom
        val maxScroll = (child.height - visibleHeight).coerceAtLeast(0)
        if (maxScroll == 0) {
            binding.descReadingProgress.progress = 100
        } else {
            val percent = ((scrollY * 100f) / maxScroll).toInt().coerceIn(0, 100)
            binding.descReadingProgress.progress = percent
        }
    }

    private fun copyFullArticle() {
        val bean = resultBean ?: return
        val body = ArticleTextFormatter.formatBody(bean.content)
        val fullText = buildString {
            if (!eventDate.isNullOrBlank()) {
                append(eventDate).append("\n")
            }
            append(bean.title?.trim().orEmpty())
            if (body.isNotEmpty()) {
                append("\n\n").append(body)
            }
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("历史上的今天", fullText))
        Toast.makeText(this, "已复制全文到剪贴板", Toast.LENGTH_SHORT).show()
    }

    private fun showShareChooser() {
        if (resultBean == null) {
            shareContent()
            return
        }
        activeDialog?.dismiss()
        val dialog = AlertDialog.Builder(this, R.style.AlmanacDialogTheme)
            .setTitle("分享方式")
            .setItems(arrayOf("生成撕历海报（图片）", "分享文字摘要")) { _, which ->
                if (which == 0) showPosterPreview() else shareContent()
            }
            .create()
        activeDialog = dialog
        dialog.show()
    }

    private fun showPosterPreview() {
        val bean = resultBean ?: return
        val snapshot = WidgetDataStore.load(this)
        val cal = Calendar.getInstance()
        val data = PosterData.create(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            yinli = snapshot.yinli, yi = snapshot.yi, ji = snapshot.ji, chongsha = null,
            eventDate = eventDate, eventTitle = bean.title, eventContent = bean.content
        )
        val photo = (binding.descIvPic.drawable as? BitmapDrawable)?.bitmap
        activeDialog?.dismiss()
        activeDialog = PosterPreviewDialog(this, PosterRenderer.render(data, photo)).show()
    }

    private fun shareContent() {
        val bean = resultBean
        val text = if (bean != null) {
            ArticleTextFormatter.buildShareSummary(bean.title, eventDate, bean.content)
        } else {
            "【历史上的今天】快来一起探索历史上的今天吧！"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            startActivity(Intent.createChooser(intent, "分享历史上的今天"))
        } catch (_: Exception) {
            Toast.makeText(this, "暂时无法调起分享，请稍后重试", Toast.LENGTH_SHORT).show()
        }
    }

    override fun showResult(bean: HistoryDescBean) {
        binding.descLoadingLayout.visibility = View.GONE

        if (bean.error_code != 0) {
            val msg = bean.reason?.takeIf { it.isNotBlank() } ?: "数据加载失败，请稍后重试"
            showErrorState(msg)
            return
        }

        if (!bean.result.isNullOrEmpty()) {
            val item = bean.result[0]
            resultBean = item
            Log.d(TAG, item.toString())

            binding.descErrorLayout.visibility = View.GONE
            binding.descScrollView.visibility = View.VISIBLE

            // DataBinding: 绑定 item 数据，XML 会自动更新 Title, Content, Meta 和 DateBadge
            binding.item = item
            binding.executePendingBindings()

            updateFavoriteButton()

            setupGallery(item.picUrl)
            binding.descScrollView.post { updateReadingProgress(binding.descScrollView.scrollY) }
        } else {
            showErrorState("未找到相关历史事件详情")
        }
    }

    private fun showErrorState(message: String) {
        binding.descLoadingLayout.visibility = View.GONE
        binding.descScrollView.visibility = View.GONE
        binding.descErrorLayout.visibility = View.VISIBLE
        binding.descErrorTv.text = message
    }

    private fun setupGallery(picList: List<HistoryDescBean.ResultBean.PicUrlBean>?) {
        validPics = picList.orEmpty().filter { !it.url.isNullOrBlank() }
        if (validPics.isEmpty()) {
            binding.descGallerySection.visibility = View.GONE
            return
        }

        binding.descGallerySection.visibility = View.VISIBLE
        selectedPicIndex = 0
        renderSelectedPic()

        if (validPics.size > 1) {
            binding.descThumbScroll.visibility = View.VISIBLE
            renderThumbnails()
        } else {
            binding.descThumbScroll.visibility = View.GONE
        }
    }

    private fun renderSelectedPic() {
        val pic = validPics.getOrNull(selectedPicIndex) ?: return
        val url = pic.url ?: return
        Picasso.get()
            .load(url)
            .fit()
            .centerCrop()
            .into(binding.descIvPic)

        val caption = pic.pic_title?.trim().orEmpty()
        val counter = if (validPics.size > 1) "(${selectedPicIndex + 1}/${validPics.size}) " else ""
        if (caption.isNotEmpty() || validPics.size > 1) {
            binding.descTvPicCaption.text = "${counter}${caption.ifEmpty { "点击图片查看大图" }}"
            binding.descTvPicCaption.visibility = View.VISIBLE
        } else {
            binding.descTvPicCaption.text = "点击图片查看大图"
            binding.descTvPicCaption.visibility = View.VISIBLE
        }
    }

    private fun renderThumbnails() {
        binding.descThumbContainer.removeAllViews()
        val sizePx = dpToPx(64)
        val marginPx = dpToPx(8)
        val padPx = dpToPx(2)
        val fireRed = ContextCompat.getColor(this, R.color.fireRed)

        for (i in validPics.indices) {
            val pic = validPics[i]
            val wrapper = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(sizePx, sizePx).apply {
                    marginEnd = marginPx
                }
                setPadding(padPx, padPx, padPx, padPx)
                setBackgroundColor(if (i == selectedPicIndex) fireRed else Color.parseColor("#E5D3BE"))
            }
            val thumb = ImageView(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                scaleType = ImageView.ScaleType.CENTER_CROP
            }
            Picasso.get().load(pic.url).fit().centerCrop().into(thumb)
            wrapper.addView(thumb)
            wrapper.setOnClickListener {
                if (selectedPicIndex != i) {
                    selectedPicIndex = i
                    renderSelectedPic()
                    renderThumbnails()
                }
            }
            binding.descThumbContainer.addView(wrapper)
        }
    }

    private fun showFullImagePreview() {
        val pic = validPics.getOrNull(selectedPicIndex) ?: return
        val url = pic.url ?: return

        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#E6000000"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setOnClickListener { dialog.dismiss() }
        }

        val fullIv = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            ).apply {
                val p = dpToPx(16)
                setMargins(p, dpToPx(48), p, dpToPx(64))
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        Picasso.get().load(url).into(fullIv)
        container.addView(fullIv)

        val captionText = pic.pic_title?.trim().orEmpty()
        if (captionText.isNotEmpty()) {
            val captionTv = TextView(this).apply {
                text = captionText
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                val p = dpToPx(16)
                setPadding(p, p, p, p)
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM
                )
            }
            container.addView(captionTv)
        }

        dialog.setContentView(container)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        activeDialog?.dismiss()
        activeDialog = dialog
        dialog.setOnDismissListener {
            Picasso.get().cancelRequest(fullIv)
        }
        dialog.show()
    }

    private fun toggleFavorite() {
        val bean = resultBean ?: return
        val id = bean.e_id ?: eventId ?: return
        val item = HistoryBean.ResultBean(
            date = eventDate,
            title = bean.title,
            e_id = id
        )
        val nowFav = FavoritesStore.toggle(this, item)
        updateFavoriteButton()
        Toast.makeText(this, if (nowFav) "已加入收藏" else "已取消收藏", Toast.LENGTH_SHORT).show()
    }

    private fun updateFavoriteButton() {
        val id = resultBean?.e_id ?: eventId
        val isFav = FavoritesStore.isFavorite(this, id)
        val fireRed = ContextCompat.getColor(this, R.color.fireRed)
        binding.descBtnFavorite.text = if (isFav) "★ 已收藏" else "☆ 收藏"
        binding.descBtnFavorite.setBackgroundResource(
            if (isFav) R.drawable.shichen_chip_selected else R.drawable.shichen_chip_normal
        )
        binding.descBtnFavorite.setTextColor(if (isFav) Color.WHITE else fireRed)
    }

    private fun handleGallerySwipe(view: View, event: MotionEvent): Boolean {
        if (validPics.size <= 1) return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchStartX = event.x
                touchStartY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = abs(event.x - touchStartX)
                val dy = abs(event.y - touchStartY)
                if (dx > dy && dx > dpToPx(8)) {
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                }
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - touchStartX
                if (abs(dx) > dpToPx(48)) {
                    if (dx < 0 && selectedPicIndex < validPics.lastIndex) {
                        selectedPicIndex++
                        renderSelectedPic()
                        renderThumbnails()
                    } else if (dx > 0 && selectedPicIndex > 0) {
                        selectedPicIndex--
                        renderSelectedPic()
                        renderThumbnails()
                    }
                    return true
                }
            }
        }
        return false
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    companion object {
        private const val PREF_READER = "history_reader_prefs"
        private const val KEY_FONT_LEVEL = "key_font_level"
        private val FONT_SIZES_SP = floatArrayOf(15f, 17f, 19f, 21f)
        private val FONT_LABELS = arrayOf("小号", "标准", "大号", "特大")
    }
}
