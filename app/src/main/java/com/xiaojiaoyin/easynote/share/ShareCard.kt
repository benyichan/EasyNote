package com.xiaojiaoyin.easynote.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import android.content.Intent
import com.xiaojiaoyin.easynote.data.db.entity.MemoEntity
import com.xiaojiaoyin.easynote.domain.MemoParser
import com.xiaojiaoyin.easynote.domain.TimeFormat
import java.io.File

/**
 * M6 分享图（对齐墨待 ShareCard 模式）：
 * 离屏 Canvas → Bitmap → cache 落盘 → FileProvider → ACTION_SEND。
 * Android 14+ 分享预览需 ClipData 授权（addRawUri），墨待已踩坑注明。
 */
object ShareCard {

    /** 生成笔记卡片分享图并唤起分享面板 */
    fun shareMemo(context: Context, memo: MemoEntity) {
        val bitmap = renderMemoCard(context, memo)
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "share_memo_${memo.id}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            // Android 14+：分享面板预览需要 ClipData 显式授权（墨待踩坑记录）
            clipData = android.content.ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享笔记").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    /** 笔记卡片：米白纸底 + 墨黑正文 + 青碧页脚（flomo 亮主题基因） */
    private fun renderMemoCard(context: Context, memo: MemoEntity): Bitmap {
        val width = 720
        val scale = 2
        val padding = 48 * scale
        val miSans = try {
            androidx.core.content.res.ResourcesCompat.getFont(context, com.xiaojiaoyin.easynote.R.font.misans_regular)
        } catch (_: Exception) {
            null
        }

        val bodyText = MemoParser.stripTags(memo.content)
        val time = TimeFormat.format(memo.createdAt)
        val tags = MemoParser.parseTags(memo.content)

        // 两遍绘制：第一遍测高
        val probePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 30f * scale
            typeface = miSans
        }
        val lineH = 46f * scale
        val maxTextW = (width - 2 * padding).toFloat()
        val bodyLines = wrapText(bodyText, probePaint, maxTextW)

        val headerH = 120 * scale
        val tagRowH = if (tags.isEmpty()) 0 else 70 * scale
        val footerH = 140 * scale
        val contentH = (bodyLines.size * lineH).toInt()
        val height = headerH + contentH + tagRowH + footerH + 2 * padding

        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.parseColor("#FAFAFA"))

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 34f * scale
            typeface = miSans
            color = android.graphics.Color.parseColor("#26A69A")
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 30f * scale
            typeface = miSans
            color = android.graphics.Color.parseColor("#1F2329")
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f * scale
            typeface = miSans
            color = android.graphics.Color.parseColor("#8A919F")
        }
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f * scale
            typeface = miSans
            color = android.graphics.Color.parseColor("#00796B")
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f * scale
            typeface = miSans
            color = android.graphics.Color.parseColor("#26A69A")
        }

        var y = padding.toFloat() + 40 * scale
        canvas.drawText("EasyNote", padding.toFloat(), y, titlePaint)
        y += 60 * scale

        bodyLines.forEach { line ->
            canvas.drawText(line, padding.toFloat(), y, bodyPaint)
            y += lineH
        }
        y += 30 * scale

        if (tags.isNotEmpty()) {
            canvas.drawText(tags.joinToString("  ") { "#$it" }, padding.toFloat(), y, tagPaint)
            y += 50 * scale
        }

        // 页脚：时间 + 品牌右对齐
        canvas.drawText(time, padding.toFloat(), height - padding.toFloat(), timePaint)
        val brandW = footerPaint.measureText("EasyNote")
        canvas.drawText("EasyNote", width - padding - brandW, height - padding.toFloat(), footerPaint)
        return bmp
    }

    /** 逐字符测宽折行（中文友好，墨待同款） */
    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        text.lines().forEach { raw ->
            if (raw.isBlank()) {
                out.add("")
                return@forEach
            }
            var line = StringBuilder()
            raw.forEach { ch ->
                if (paint.measureText(line.toString() + ch) > maxWidth) {
                    out.add(line.toString())
                    line = StringBuilder(ch.toString())
                } else {
                    line.append(ch)
                }
            }
            out.add(line.toString())
        }
        return out
    }
}
