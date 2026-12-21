package com.animee.todayhistory.ui

import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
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
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.animee.todayhistory.R
import com.animee.todayhistory.bean.HistoryBean
import com.animee.todayhistory.bean.HistoryDescBean
import com.animee.todayhistory.data.FavoritesStore
import com.animee.todayhistory.util.ArticleTextFormatter
import com.squareup.picasso.Picasso
import com.animee.todayhistory.poster.PosterData
import com.animee.todayhistory.poster.PosterPreviewDialog
import com.animee.todayhistory.poster.PosterRenderer
import com.animee.todayhistory.widget.WidgetDataStore
import android.graphics.drawable.BitmapDrawable
import androidx.appcompat.app.AlertDialog
import java.util.Calendar
import kotlin.math.abs

class HistoryDescActivity : AppCompatActivity(), View.OnClickListener, HistoryDescContact.View {

    private val TAG = "HistoryDescActivity"

    private lateinit var backIv: ImageView
    private lateinit var shareIv: ImageView
    private lateinit var fontBtn: TextView
    private lateinit var readingProgress: ProgressBar

    private lateinit var loadingLayout: LinearLayout
    private lateinit var errorLayout: LinearLayout
    private lateinit var errorTv: TextView
    private lateinit var retryBtn: TextView
    private lateinit var scrollView: ScrollView

    private lateinit var dateTv: TextView
    private lateinit var metaTv: TextView
    private lateinit var titleTv: TextView
    private lateinit var contentTv: TextView

    private lateinit var gallerySection: LinearLayout
    private lateinit var picIv: ImageView
    private lateinit var picCaptionTv: TextView
    private lateinit var thumbScroll: HorizontalScrollView
    private lateinit var thumbContainer: LinearLayout

    private lateinit var favBtn: TextView
    private lateinit var copyBtn: TextView
    private lateinit var shareBottomBtn: TextView
    private var touchStartX = 0f

    private var eventId: String? = null
    private var eventDate: String? = null
    private var resultBean: HistoryDescBean.ResultBean? = null
    private var validPics: List<HistoryDescBean.ResultBean.PicUrlBean> = emptyList()
    private var selectedPicIndex = 0
    private var fontLevelIndex = 1 // 0=小号, 1=标准, 2=大号, 3=特大

    private var presenter: HistoryDescPresenter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history_desc)

        initViews()
        restoreFontPreference()

        eventId = intent.getStringExtra("hisId")
        eventDate = intent.getStringExtra("hisDate")
        if (!eventDate.isNullOrBlank()) {
            dateTv.text = eventDate
            dateTv.visibility = View.VISIBLE
        }

        presenter = HistoryDescPresenter(this)
        loadDetail()
    }

    private fun initViews() {
        backIv = findViewById(R.id.desc_back_iv)
        shareIv = findViewById(R.id.desc_share_iv)
        fontBtn = findViewById(R.id.desc_font_btn)
        readingProgress = findViewById(R.id.desc_reading_progress)

        loadingLayout = findViewById(R.id.desc_loading_layout)
        errorLayout = findViewById(R.id.desc_error_layout)
        errorTv = findViewById(R.id.desc_error_tv)
        retryBtn = findViewById(R.id.desc_retry_btn)
        scrollView = findViewById(R.id.desc_scroll_view)

        dateTv = findViewById(R.id.desc_tv_date)
        metaTv = findViewById(R.id.desc_tv_meta)
        titleTv = findViewById(R.id.desc_tv_title)
        contentTv = findViewById(R.id.desc_tv_content)

        gallerySection = findViewById(R.id.desc_gallery_section)
        picIv = findViewById(R.id.desc_iv_pic)
        picCaptionTv = findViewById(R.id.desc_tv_pic_caption)
        thumbScroll = findViewById(R.id.desc_thumb_scroll)
        thumbContainer = findViewById(R.id.desc_thumb_container)

        favBtn = findViewById(R.id.desc_btn_favorite)
        copyBtn = findViewById(R.id.desc_btn_copy)
        shareBottomBtn = findViewById(R.id.desc_btn_share_bottom)

        backIv.setOnClickListener(this)
        shareIv.setOnClickListener(this)
        fontBtn.setOnClickListener(this)
        retryBtn.setOnClickListener(this)
        favBtn.setOnClickListener(this)
        copyBtn.setOnClickListener(this)
        shareBottomBtn.setOnClickListener(this)
        picIv.setOnClickListener(this)
        picIv.setOnTouchListener { _, event -> handleGallerySwipe(event) }

        scrollView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            updateReadingProgress(scrollY)
        }
    }

    private fun loadDetail() {
        val id = eventId
        if (id.isNullOrBlank()) {
            showErrorState("缺少事件编号，无法加载详情")
            return
        }
        loadingLayout.visibility = View.VISIBLE
        errorLayout.visibility = View.GONE
        scrollView.visibility = View.GONE
        readingProgress.progress = 0
        presenter?.loadGet(id)
    }

    override fun onDestroy() {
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
        contentTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, FONT_SIZES_SP[fontLevelIndex])
        fontBtn.text = "A ${FONT_LABELS[fontLevelIndex]}"
    }

    private fun updateReadingProgress(scrollY: Int) {
        val child = scrollView.getChildAt(0) ?: return
        val maxScroll = (child.height - scrollView.height).coerceAtLeast(0)
        if (maxScroll == 0) {
            readingProgress.progress = 100
        } else {
            val percent = ((scrollY * 100f) / maxScroll).toInt().coerceIn(0, 100)
            readingProgress.progress = percent
        }
    }

    private fun copyFullArticle() {
        val bean = resultBean ?: return
        val fullText = buildString {
            if (!eventDate.isNullOrBlank()) {
                append(eventDate).append("\n")
            }
            append(bean.title.orEmpty()).append("\n\n")
            append(ArticleTextFormatter.formatBody(bean.content))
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
        AlertDialog.Builder(this, R.style.AlmanacDialogTheme)
            .setTitle("分享方式")
            .setItems(arrayOf("生成撕历海报（图片）", "分享文字摘要")) { _, which ->
                if (which == 0) showPosterPreview() else shareContent()
            }
            .show()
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
        val photo = (picIv.drawable as? BitmapDrawable)?.bitmap
        PosterPreviewDialog(this, PosterRenderer.render(data, photo)).show()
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
        startActivity(Intent.createChooser(intent, "分享历史上的今天"))
    }

    override fun showResult(bean: HistoryDescBean) {
        loadingLayout.visibility = View.GONE

        if (bean.error_code != 0 && bean.result.isNullOrEmpty()) {
            showErrorState(bean.reason ?: "数据加载失败，请稍后重试")
            return
        }

        if (!bean.result.isNullOrEmpty()) {
            val item = bean.result[0]
            resultBean = item
            Log.d(TAG, item.toString())

            errorLayout.visibility = View.GONE
            scrollView.visibility = View.VISIBLE

            titleTv.text = item.title?.trim().orEmpty()
            contentTv.text = ArticleTextFormatter.formatBody(item.content)
            metaTv.text = ArticleTextFormatter.buildReadingMeta(item.content)
            updateFavoriteButton()

            setupGallery(item.picUrl)
            scrollView.post { updateReadingProgress(scrollView.scrollY) }
        } else {
            showErrorState("未找到相关历史事件详情")
        }
    }

    private fun showErrorState(message: String) {
        loadingLayout.visibility = View.GONE
        scrollView.visibility = View.GONE
        errorLayout.visibility = View.VISIBLE
        errorTv.text = message
    }

    private fun setupGallery(picList: List<HistoryDescBean.ResultBean.PicUrlBean>?) {
        validPics = picList.orEmpty().filter { !it.url.isNullOrBlank() }
        if (validPics.isEmpty()) {
            gallerySection.visibility = View.GONE
            return
        }

        gallerySection.visibility = View.VISIBLE
        selectedPicIndex = 0
        renderSelectedPic()

        if (validPics.size > 1) {
            thumbScroll.visibility = View.VISIBLE
            renderThumbnails()
        } else {
            thumbScroll.visibility = View.GONE
        }
    }

    private fun renderSelectedPic() {
        val pic = validPics.getOrNull(selectedPicIndex) ?: return
        val url = pic.url ?: return
        Picasso.get()
            .load(url)
            .fit()
            .centerCrop()
            .into(picIv)

        val caption = pic.pic_title?.trim().orEmpty()
        val counter = if (validPics.size > 1) "(${selectedPicIndex + 1}/${validPics.size}) " else ""
        if (caption.isNotEmpty() || validPics.size > 1) {
            picCaptionTv.text = "${counter}${caption.ifEmpty { "点击图片查看大图" }}"
            picCaptionTv.visibility = View.VISIBLE
        } else {
            picCaptionTv.text = "点击图片查看大图"
            picCaptionTv.visibility = View.VISIBLE
        }
    }

    private fun renderThumbnails() {
        thumbContainer.removeAllViews()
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
            thumbContainer.addView(wrapper)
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
        favBtn.text = if (isFav) "★ 已收藏" else "☆ 收藏"
        favBtn.setBackgroundResource(
            if (isFav) R.drawable.shichen_chip_selected else R.drawable.shichen_chip_normal
        )
        favBtn.setTextColor(if (isFav) Color.WHITE else fireRed)
    }

    private fun handleGallerySwipe(event: MotionEvent): Boolean {
        if (validPics.size <= 1) return false
        when (event.action) {
            MotionEvent.ACTION_DOWN -> touchStartX = event.x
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
