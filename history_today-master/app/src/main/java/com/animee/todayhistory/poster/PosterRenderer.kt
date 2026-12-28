package com.animee.todayhistory.poster

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.animee.todayhistory.util.DailyPoetryHelper
import com.animee.todayhistory.util.HistoricalPeersHelper.HistoricalPeer

/**
 * 使用 Canvas 直接绘制「撕历」风格海报（1080 x 1620），不依赖任何 View 截图
 */
object PosterRenderer {

    const val WIDTH = 1080
    const val HEIGHT = 1620

    private val CREAM = Color.parseColor("#FDF5E6")
    private val PAPER = Color.parseColor("#FFFDF9")
    private val FIRE_RED = Color.parseColor("#B22222")
    private val DARK_RED = Color.parseColor("#8E1B1B")
    private val INK = Color.parseColor("#2F241D")
    private val MUTED = Color.parseColor("#6D5A4B")
    private val SAND = Color.parseColor("#E5D3BE")
    private val GREEN = Color.parseColor("#2E7D32")

    fun render(data: PosterData, photo: Bitmap? = null): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = WIDTH.toFloat()

        // 纸张底色 + 外框
        canvas.drawColor(CREAM)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = FIRE_RED
        }
        canvas.drawRect(24f, 24f, w - 24f, HEIGHT - 24f, framePaint)

        drawHeader(canvas, data)
        drawPerforation(canvas)
        drawBigDay(canvas, data)
        val yiJiBottom = drawYiJi(canvas, data)
        val validPhoto = photo?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
        drawEventCard(canvas, data, validPhoto, maxOf(1090f, yiJiBottom + 24f))
        drawFooter(canvas, data)
        return bitmap
    }

    /** 绘制「历史上的同龄人」撕历风格海报（1080 x 1620） */
    fun renderPeersPoster(age: Int, birthYear: Int?, peers: List<HistoricalPeer>): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val w = WIDTH.toFloat()

        canvas.drawColor(CREAM)
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = FIRE_RED
        }
        canvas.drawRect(24f, 24f, w - 24f, HEIGHT - 24f, framePaint)

        // 顶栏
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FIRE_RED }
        canvas.drawRect(24f, 24f, w - 24f, 240f, bg)
        val titlePaint = textPaint(Color.WHITE, 64f, bold = true).apply {
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText("历史上的同龄人", w / 2, 132f, titlePaint)
        val subPaint = textPaint(Color.parseColor("#FFE4B5"), 32f, bold = false).apply {
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.18f
        }
        canvas.drawText("与 你 同 岁 的 历 史 瞬 间", w / 2, 194f, subPaint)

        drawPerforation(canvas)

        // 大号年龄
        val agePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FIRE_RED
            textSize = 230f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("$age 岁", w / 2, 505f, agePaint)

        if (birthYear != null) {
            val yearPaint = textPaint(MUTED, 38f, bold = false).apply {
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.08f
            }
            canvas.drawText("${birthYear}年生 · 岁月同辉", w / 2, 575f, yearPaint)
        }

        // 最多展示 3 张同龄人卡片
        var cardTop = 640f
        val cardLeft = 72f
        val cardRight = w - 72f
        val cardHeight = 250f
        val cardGap = 34f
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = SAND
        }
        val tagFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBEAEA") }

        val displayedPeers = peers.take(3)
        if (displayedPeers.isEmpty()) {
            val emptyPaint = textPaint(MUTED, 36f, bold = false).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText("暂无同龄人物数据", w / 2, cardTop + 140f, emptyPaint)
        } else {
            displayedPeers.forEach { peer ->
                val rect = RectF(cardLeft, cardTop, cardRight, cardTop + cardHeight)
                canvas.drawRoundRect(rect, 28f, 28f, cardFill)
                canvas.drawRoundRect(rect, 28f, 28f, cardBorder)

                // 朝代胶囊标签
                val tagPaint = textPaint(FIRE_RED, 28f, bold = true)
                val tagWidth = tagPaint.measureText(peer.dynasty) + 44f
                val tagRect = RectF(cardLeft + 44f, cardTop + 34f, cardLeft + 44f + tagWidth, cardTop + 82f)
                canvas.drawRoundRect(tagRect, 24f, 24f, tagFill)
                canvas.drawText(peer.dynasty, tagRect.left + 22f, tagRect.top + 34f, tagPaint)

                val metaPaint = textPaint(MUTED, 28f, bold = false).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText("${peer.age}岁 · ${peer.yearLabel}", cardRight - 44f, cardTop + 68f, metaPaint)

                val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = INK
                    textSize = 54f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                }
                canvas.drawText(peer.name, cardLeft + 44f, cardTop + 148f, namePaint)

                val linePaint = textPaint(MUTED, 34f, bold = false)
                val layout = buildLayout(peer.headline, linePaint, (cardRight - cardLeft - 88f).toInt(), maxLines = 2)
                canvas.save()
                canvas.translate(cardLeft + 44f, cardTop + 172f)
                layout.draw(canvas)
                canvas.restore()

                cardTop += cardHeight + cardGap
            }
        }

        val footPaint = textPaint(Color.parseColor("#8A7665"), 28f, bold = false).apply {
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText("—— 历史上的今天 · 岁月不欺少年心 ——", w / 2, 1558f, footPaint)
        return bitmap
    }

    private fun drawHeader(canvas: Canvas, data: PosterData) {
        val w = WIDTH.toFloat()
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = FIRE_RED }
        canvas.drawRect(24f, 24f, w - 24f, 250f, bg)

        val monthPaint = textPaint(Color.WHITE, 68f, bold = true)
        monthPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("${data.year}年${data.month}月", w / 2, 128f, monthPaint)

        val subPaint = textPaint(Color.parseColor("#FFE4B5"), 34f, bold = false)
        subPaint.textAlign = Paint.Align.CENTER
        subPaint.letterSpacing = 0.2f
        canvas.drawText("历 史 上 的 今 天 · 老 黄 历", w / 2, 196f, subPaint)
    }

    /** 撕历的虚线孔洞 + 两侧半圆缺口 */
    private fun drawPerforation(canvas: Canvas) {
        val y = 250f
        val w = WIDTH.toFloat()
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D9C3A5") }
        var x = 70f
        while (x < w - 60f) {
            canvas.drawCircle(x, y + 22f, 7f, dot)
            x += 40f
        }
        val notch = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = CREAM }
        canvas.drawCircle(24f, y + 22f, 22f, notch)
        canvas.drawCircle(w - 24f, y + 22f, 22f, notch)
        val notchStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = FIRE_RED
        }
        canvas.drawArc(RectF(2f, y, 46f, y + 44f), 270f, 180f, false, notchStroke)
        canvas.drawArc(RectF(w - 46f, y, w - 2f, y + 44f), 90f, 180f, false, notchStroke)
    }

    private fun drawBigDay(canvas: Canvas, data: PosterData) {
        val w = WIDTH.toFloat()
        val dayPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FIRE_RED
            textSize = 400f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(data.day.toString(), w / 2, 640f, dayPaint)

        val weekPaint = textPaint(DARK_RED, 60f, bold = true)
        weekPaint.textAlign = Paint.Align.CENTER
        weekPaint.letterSpacing = 0.15f
        canvas.drawText(data.week, w / 2, 724f, weekPaint)

        if (data.yinli.isNotEmpty()) {
            val yinliPaint = textPaint(MUTED, 42f, bold = false)
            yinliPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("农历 ${data.yinli}", w / 2, 792f, yinliPaint)
        }
    }

    private fun drawYiJi(canvas: Canvas, data: PosterData): Float {
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = SAND
            strokeWidth = 3f
        }
        canvas.drawLine(90f, 835f, WIDTH - 90f, 835f, line)

        var y = 865f
        y += drawTagRow(canvas, "宜", data.yi, GREEN, Color.parseColor("#2E5A31"), y)
        y += 14f
        y += drawTagRow(canvas, "忌", data.ji, FIRE_RED, Color.parseColor("#8E2A2A"), y)
        return y
    }

    private fun drawTagRow(
        canvas: Canvas,
        tag: String,
        content: String,
        tagColor: Int,
        textColor: Int,
        top: Float
    ): Float {
        val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tagColor }
        canvas.drawRoundRect(RectF(90f, top, 90f + 64f, top + 64f), 12f, 12f, badge)
        val tagPaint = textPaint(Color.WHITE, 40f, bold = true)
        tagPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(tag, 90f + 32f, top + 46f, tagPaint)

        val layout = buildLayout(content, textPaint(textColor, 38f, bold = false), WIDTH - 180 - 90, 2)
        canvas.save()
        canvas.translate(180f, top + 4f)
        layout.draw(canvas)
        canvas.restore()
        return maxOf(64f, layout.height + 8f)
    }

    private fun drawEventCard(canvas: Canvas, data: PosterData, photo: Bitmap?, cardTop: Float) {
        val left = 70f
        val right = WIDTH - 70f
        val top = cardTop
        val bottom = 1500f
        val rect = RectF(left, top, right, bottom)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER }
        canvas.drawRoundRect(rect, 28f, 28f, fill)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = FIRE_RED
        }
        canvas.drawRoundRect(rect, 28f, 28f, stroke)

        val labelPaint = textPaint(FIRE_RED, 32f, bold = true)
        canvas.drawText("◆ 历史上的今天", left + 36f, top + 28f + 32f, labelPaint)

        val hasPhoto = photo != null
        val photoSize = 210f
        val textWidth = (right - left - 72f - if (hasPhoto) photoSize + 24f else 0f).toInt()

        var y = top + 100f
        if (data.eventDate.isNotEmpty()) {
            canvas.drawText(data.eventDate, left + 36f, y + 28f, textPaint(MUTED, 30f, bold = false))
            y += 52f
        }

        val title = buildLayout(
            data.eventTitle.ifEmpty { "今天也是值得铭记的一天" },
            textPaint(INK, 44f, bold = true),
            textWidth,
            2
        )
        canvas.save()
        canvas.translate(left + 36f, y)
        title.draw(canvas)
        canvas.restore()
        y += title.height + 14f

        if (data.eventSnippet.isNotEmpty()) {
            val bodyPaint = textPaint(MUTED, 32f, bold = false)
            val lineHeight = bodyPaint.fontSpacing + 8f
            val remainHeight = bottom - 28f - y
            val remainLines = (remainHeight / lineHeight).toInt().coerceAtMost(if (hasPhoto) 3 else 4)
            if (remainLines >= 1) {
                val body = buildLayout(data.eventSnippet, bodyPaint, textWidth, remainLines)
                canvas.save()
                canvas.translate(left + 36f, y)
                body.draw(canvas)
                canvas.restore()
            }
        }

        if (photo != null) {
            val dst = RectF(right - 36f - photoSize, top + 100f, right - 36f, top + 100f + photoSize)
            drawCenterCrop(canvas, photo, dst, 20f)
        }
    }

    private fun drawFooter(canvas: Canvas, data: PosterData) {
        val w = WIDTH.toFloat()
        val quote = DailyPoetryHelper.quoteForDate(data.month, data.day)
        val raw = if (quote.text.isNotBlank()) {
            "${quote.text}  ${quote.source}"
        } else {
            "—— 翻开日历，遇见历史 ——"
        }
        val line = if (raw.length > 34) quote.text.take(28) + "…" else raw
        val p = textPaint(Color.parseColor("#8A7665"), 26f, bold = false)
        p.textAlign = Paint.Align.CENTER
        p.letterSpacing = 0.04f
        canvas.drawText(line, w / 2, 1566f, p)
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dst: RectF, radius: Float) {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return
        val scale = maxOf(dst.width() / src.width, dst.height() / src.height)
        val srcW = dst.width() / scale
        val srcH = dst.height() / scale
        val srcLeft = (src.width - srcW) / 2f
        val srcTop = (src.height - srcH) / 2f
        val srcRect = android.graphics.Rect(
            srcLeft.toInt(), srcTop.toInt(),
            (srcLeft + srcW).toInt(), (srcTop + srcH).toInt()
        )
        canvas.save()
        val clip = Path().apply { addRoundRect(dst, radius, radius, Path.Direction.CW) }
        canvas.clipPath(clip)
        canvas.drawBitmap(src, srcRect, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }

    private fun textPaint(color: Int, size: Float, bold: Boolean): TextPaint {
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }
    }

    private fun buildLayout(text: String, paint: TextPaint, width: Int, maxLines: Int): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1f)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }
}
