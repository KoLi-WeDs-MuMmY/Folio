package com.example.core.vlm

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.example.core.database.PageTemplate
import com.example.feature.editor.engine.drawStrokeToAndroidCanvas
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real Page-1 PNG cover thumbnails (480x552, 1:1.15 portrait cover aspect)
 * whenever a .vlm archive is saved or template/background changes.
 * Honors FULL VlmTemplateConfig AND custom bgImageAsset so Home Cover thumbnails stay
 * 100% synced with the active editor canvas (Requirement #15).
 */
object VlmThumbnailRenderer {

    private const val THUMB_WIDTH = 480
    private const val THUMB_HEIGHT = 552

    fun renderPageOneThumbnail(
        title: String,
        accentColorHex: String,
        page: VlmPageJson,
        outputFile: File,
        assetsDir: File? = null
    ): File {
        val bitmap = Bitmap.createBitmap(THUMB_WIDTH, THUMB_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = page.paperColorHex.takeIf { it.isNotBlank() }?.let { hex ->
            runCatching { Color.parseColor(hex) }.getOrNull()
        } ?: when (page.template) {
            PageTemplate.RULED -> Color.parseColor("#F7F1E5")
            PageTemplate.GRID -> Color.parseColor("#F2F5F8")
            PageTemplate.DOTTED -> Color.parseColor("#F4F5F2")
            PageTemplate.BLANK -> Color.parseColor("#F8F7F3")
            PageTemplate.NARROW_RULED -> Color.parseColor("#F7F1E5")
            PageTemplate.CORNELL -> Color.parseColor("#F5F2EA")
            PageTemplate.CHECKLIST -> Color.parseColor("#F6F5F0")
            PageTemplate.ISOMETRIC -> Color.parseColor("#F3F6F8")
        }
        canvas.drawColor(bgColor)

        val isDarkSheet = (Color.red(bgColor) * 0.299f + Color.green(bgColor) * 0.587f + Color.blue(bgColor) * 0.114f) < 115f
        val accentColor = runCatching { Color.parseColor(accentColorHex) }
            .getOrElse { Color.parseColor("#5B7E6C") }
        val scaleX = THUMB_WIDTH / page.width.coerceAtLeast(1f)
        val scaleY = THUMB_HEIGHT / page.height.coerceAtLeast(1f)

        // Draw custom background image if present in assetsDir
        var drewBgImage = false
        if (assetsDir != null && !page.bgImageAsset.isNullOrBlank()) {
            val bgFile = File(assetsDir, page.bgImageAsset)
            if (bgFile.exists() && bgFile.isFile) {
                runCatching { BitmapFactory.decodeFile(bgFile.absolutePath) }.getOrNull()?.let { bgBmp ->
                    val cfg = page.templateConfig
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = ((cfg?.bgOpacity ?: 1f).coerceIn(0.15f, 1f) * 255f).toInt()
                    }
                    when (cfg?.bgFitMode ?: VlmBgFitMode.COVER) {
                        VlmBgFitMode.STRETCH -> {
                            canvas.drawBitmap(bgBmp, null, RectF(0f, 0f, THUMB_WIDTH.toFloat(), THUMB_HEIGHT.toFloat()), paint)
                        }
                        VlmBgFitMode.CONTAIN -> {
                            val bmpAspect = bgBmp.width.toFloat() / bgBmp.height.coerceAtLeast(1)
                            val dstAspect = THUMB_WIDTH.toFloat() / THUMB_HEIGHT.toFloat()
                            val dst = if (bmpAspect > dstAspect) {
                                val h = THUMB_WIDTH / bmpAspect
                                RectF(0f, (THUMB_HEIGHT - h) / 2f, THUMB_WIDTH.toFloat(), (THUMB_HEIGHT + h) / 2f)
                            } else {
                                val w = THUMB_HEIGHT * bmpAspect
                                RectF((THUMB_WIDTH - w) / 2f, 0f, (THUMB_WIDTH + w) / 2f, THUMB_HEIGHT.toFloat())
                            }
                            canvas.drawBitmap(bgBmp, null, dst, paint)
                        }
                        VlmBgFitMode.COVER -> {
                            val bmpAspect = bgBmp.width.toFloat() / bgBmp.height.coerceAtLeast(1)
                            val dstAspect = THUMB_WIDTH.toFloat() / THUMB_HEIGHT.toFloat()
                            val src = if (bmpAspect > dstAspect) {
                                val w = (bgBmp.height * dstAspect).toInt().coerceIn(1, bgBmp.width)
                                val x = (bgBmp.width - w) / 2
                                Rect(x, 0, x + w, bgBmp.height)
                            } else {
                                val h = (bgBmp.width / dstAspect).toInt().coerceIn(1, bgBmp.height)
                                val y = (bgBmp.height - h) / 2
                                Rect(0, y, bgBmp.width, y + h)
                            }
                            canvas.drawBitmap(bgBmp, src, RectF(0f, 0f, THUMB_WIDTH.toFloat(), THUMB_HEIGHT.toFloat()), paint)
                        }
                    }
                    bgBmp.recycle()
                    drewBgImage = true
                }
            }
        }

        // Draw full pixel-accurate template ruling when no background image overrides it
        if (!drewBgImage) {
            drawFullTemplatePattern(canvas, page, scaleX, scaleY, isDarkSheet)
        }

        // Subtle editorial top header pill
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(26f, 22f, 108f, 30f), 4f, 4f, accentPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkSheet) Color.parseColor("#F2F4F8") else Color.parseColor("#1E2325")
            textSize = 27f
            isFakeBoldText = true
        }
        canvas.drawText(title.take(24), 26f, 64f, titlePaint)

        // Render real strokes using the unified production ink renderer
        val layerMap = page.layers.associateBy { it.id }
        page.layers.filter { it.visible }.forEach { layer ->
            page.strokes.filter { it.layerId == layer.id }.forEach { stroke ->
                drawStrokeToAndroidCanvas(
                    canvas = canvas,
                    stroke = stroke,
                    sx = scaleX,
                    sy = scaleY,
                    layerOpacity = layer.opacity,
                    isDarkPaper = isDarkSheet
                )
            }
        }
        page.strokes.filter { it.layerId !in layerMap }.forEach { stroke ->
            drawStrokeToAndroidCanvas(canvas, stroke, scaleX, scaleY, isDarkPaper = isDarkSheet)
        }

        // Draw Smart Tape strips
        page.tapeMasks.forEach { mask ->
            val rect = RectF(
                mask.x * scaleX,
                mask.y * scaleY,
                (mask.x + mask.width) * scaleX,
                (mask.y + mask.height) * scaleY
            )
            if (!mask.isRevealed) {
                val tapePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = 225
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(rect, 8f, 8f, tapePaint)
            } else {
                val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = 140
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
                }
                canvas.drawRoundRect(rect, 8f, 8f, outlinePaint)
            }
        }

        // Draw compact visual summaries for Audio, Images, Web Clips & 3D GLB embeds
        page.embeds.forEach { embed ->
            when (embed) {
                is VlmEmbed.AudioWaveform -> {
                    val box = RectF(
                        (embed.x * scaleX).coerceIn(14f, THUMB_WIDTH - 120f),
                        (embed.y * scaleY).coerceIn(72f, THUMB_HEIGHT - 44f),
                        ((embed.x + embed.width) * scaleX).coerceIn(134f, THUMB_WIDTH - 14f),
                        ((embed.y + 82f) * scaleY).coerceIn(106f, THUMB_HEIGHT - 12f)
                    )
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D232A") }
                    canvas.drawRoundRect(box, 10f, 10f, bgPaint)
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        strokeWidth = 2.6f
                        strokeCap = Paint.Cap.ROUND
                    }
                    val peaks = embed.waveformPeaks.ifEmpty { listOf(0.3f, 0.7f, 0.5f, 0.8f, 0.4f, 0.6f) }
                    val step = (box.width() - 24f) / peaks.size.coerceAtLeast(1)
                    peaks.forEachIndexed { pIdx, peak ->
                        val bx = box.left + 12f + pIdx * step
                        val halfH = (peak.coerceIn(0.15f, 1f) * (box.height() * 0.30f))
                        canvas.drawLine(bx, box.centerY() - halfH, bx, box.centerY() + halfH, barPaint)
                    }
                }
                is VlmEmbed.Model3dGlb -> {
                    val rect = RectF(embed.x * scaleX, embed.y * scaleY, (embed.x + embed.width) * scaleX, (embed.y + embed.height) * scaleY)
                    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#212936") }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6E94B8"); style = Paint.Style.STROKE; strokeWidth = 2f }
                    canvas.drawRoundRect(rect, 10f, 10f, cardPaint)
                    canvas.drawRoundRect(rect, 10f, 10f, borderPaint)
                    val r = (minOf(rect.width(), rect.height()) * 0.28f).coerceAtLeast(10f)
                    canvas.drawCircle(rect.centerX(), rect.centerY(), r, borderPaint)
                }
                is VlmEmbed.ImageEmbed -> {
                    val rect = RectF(embed.x * scaleX, embed.y * scaleY, (embed.x + embed.width) * scaleX, (embed.y + embed.height) * scaleY)
                    val imgFile = assetsDir?.let { File(it, embed.assetFile) }
                    val decoded = if (imgFile != null && imgFile.exists()) runCatching { BitmapFactory.decodeFile(imgFile.absolutePath) }.getOrNull() else null
                    if (decoded != null) {
                        val sx0 = (embed.cropLeft * decoded.width).toInt().coerceIn(0, decoded.width - 1)
                        val sy0 = (embed.cropTop * decoded.height).toInt().coerceIn(0, decoded.height - 1)
                        val sx1 = (embed.cropRight * decoded.width).toInt().coerceIn(sx0 + 1, decoded.width)
                        val sy1 = (embed.cropBottom * decoded.height).toInt().coerceIn(sy0 + 1, decoded.height)
                        canvas.drawBitmap(decoded, Rect(sx0, sy0, sx1, sy1), rect, Paint(Paint.FILTER_BITMAP_FLAG))
                        decoded.recycle()
                    } else {
                        val imgPlaceholder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D5DEE6") }
                        canvas.drawRoundRect(rect, 8f, 8f, imgPlaceholder)
                    }
                }
                is VlmEmbed.WebClip -> {
                    val rect = RectF(embed.x * scaleX, embed.y * scaleY, (embed.x + embed.width) * scaleX, (embed.y + 72f) * scaleY)
                    val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E3EDF7") }
                    canvas.drawRoundRect(rect, 8f, 8f, clipPaint)
                }
                is VlmEmbed.VideoEmbed -> {
                    val rect = RectF(embed.x * scaleX, embed.y * scaleY, (embed.x + embed.width) * scaleX, (embed.y + embed.height) * scaleY)
                    val vidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
                    canvas.drawRoundRect(rect, 10f, 10f, vidPaint)
                    val playPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                    val cx = rect.centerX()
                    val cy = rect.centerY()
                    val triR = (rect.height().coerceAtMost(rect.width()) * 0.16f).coerceAtLeast(6f)
                    val tri = android.graphics.Path().apply {
                        moveTo(cx - triR * 0.5f, cy - triR)
                        lineTo(cx + triR, cy)
                        lineTo(cx - triR * 0.5f, cy + triR)
                        close()
                    }
                    canvas.drawPath(tri, playPaint)
                }
                is VlmEmbed.Unknown -> Unit
            }
        }

        outputFile.parentFile?.mkdirs()
        val tmpFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        FileOutputStream(tmpFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, fos)
            fos.flush()
        }
        bitmap.recycle()
        if (outputFile.exists()) outputFile.delete()
        tmpFile.renameTo(outputFile)
        return outputFile
    }

    private fun drawFullTemplatePattern(
        canvas: Canvas,
        page: VlmPageJson,
        sx: Float,
        sy: Float,
        isDarkSheet: Boolean
    ) {
        val cfg = page.templateConfig ?: VlmTemplateConfig(
            spacingX = page.templateSpacing,
            spacingY = page.templateSpacing
        )
        val defaultLine = if (isDarkSheet) Color.parseColor("#47505E") else Color.parseColor("#D5CEC0")
        val baseLine = page.lineColorHex?.takeIf { it.isNotBlank() }?.let {
            runCatching { Color.parseColor(it) }.getOrNull()
        } ?: defaultLine
        val accentLine = runCatching { Color.parseColor(cfg.accentColorHex) }.getOrElse { Color.parseColor("#5B7E6C") }
        val marginColor = runCatching { Color.parseColor(page.marginColorHex) }.getOrElse { Color.parseColor("#B06756") }

        val alphaInt = (page.lineOpacity.coerceIn(0.1f, 1f) * 255f).toInt()
        val strokePx = (cfg.strokeThicknessPx * sx).coerceIn(0.8f, 4f)
        val dash = when (cfg.lineStyle) {
            VlmLineStyle.SOLID -> null
            VlmLineStyle.DASHED -> DashPathEffect(floatArrayOf(strokePx * 6f, strokePx * 4f), 0f)
            VlmLineStyle.DOTTED -> DashPathEffect(floatArrayOf(0.5f, strokePx * 4.5f), 0f)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseLine; alpha = alphaInt; strokeWidth = strokePx; style = Paint.Style.STROKE; pathEffect = dash
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentLine; alpha = (alphaInt * 1.1f).toInt().coerceIn(50, 255); strokeWidth = strokePx * 1.5f; style = Paint.Style.STROKE; pathEffect = dash
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = baseLine; alpha = (alphaInt * 1.12f).toInt().coerceIn(50, 255); style = Paint.Style.FILL
        }
        val accentDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentLine; alpha = 235; style = Paint.Style.FILL
        }
        val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = marginColor; alpha = 120; strokeWidth = strokePx * 1.35f; style = Paint.Style.STROKE
        }

        val pageW = page.width
        val pageH = page.height
        val marginL = cfg.marginLeft.coerceIn(0f, pageW * 0.35f)
        val marginR = (pageW - cfg.marginRight.coerceIn(0f, pageW * 0.35f)).coerceAtLeast(marginL + 40f)
        val topY = (cfg.marginTop + cfg.headerHeight).coerceIn(0f, pageH * 0.45f)
        val bottomY = (pageH - cfg.marginBottom).coerceIn(topY + 40f, pageH)
        val usableW = (marginR - marginL).coerceAtLeast(10f)
        val usableH = (bottomY - topY).coerceAtLeast(10f)
        val stepX = if (cfg.columns > 1) usableW / (cfg.columns - 1) else cfg.spacingX.coerceIn(10f, 160f)
        val stepY = if (cfg.rows > 1) usableH / (cfg.rows - 1) else cfg.spacingY.coerceIn(10f, 160f)

        if (cfg.headerHeight > 12f && page.template != PageTemplate.BLANK) {
            canvas.drawLine(marginL * sx, (topY - 8f) * sy, marginR * sx, (topY - 8f) * sy, accentPaint)
        }

        when (page.template) {
            PageTemplate.BLANK -> Unit
            PageTemplate.RULED -> {
                val startX = if (page.showMargin) marginL + pageW * 0.052f else marginL
                var y = topY; var idx = 0
                while (y <= bottomY + 0.5f && idx < 220) {
                    val isAcc = cfg.accentEveryN > 0 && idx > 0 && idx % cfg.accentEveryN == 0
                    canvas.drawLine(startX * sx, y * sy, marginR * sx, y * sy, if (isAcc) accentPaint else linePaint)
                    y += stepY; idx++
                }
                if (page.showMargin) {
                    val mx = marginL + pageW * 0.052f
                    canvas.drawLine(mx * sx, cfg.marginTop * 0.6f * sy, mx * sx, bottomY * sy, marginPaint)
                }
            }
            PageTemplate.NARROW_RULED -> {
                val narrow = (stepY * 0.64f).coerceAtLeast(10f)
                val startX = if (page.showMargin) marginL + pageW * 0.052f else marginL
                var y = topY; var idx = 0
                while (y <= bottomY + 0.5f && idx < 280) {
                    val isAcc = cfg.accentEveryN > 0 && idx > 0 && idx % cfg.accentEveryN == 0
                    canvas.drawLine(startX * sx, y * sy, marginR * sx, y * sy, if (isAcc) accentPaint else linePaint)
                    y += narrow; idx++
                }
                if (page.showMargin) {
                    val mx = marginL + pageW * 0.052f
                    canvas.drawLine(mx * sx, cfg.marginTop * 0.6f * sy, mx * sx, bottomY * sy, marginPaint)
                }
            }
            PageTemplate.GRID -> {
                var x = marginL; var ix = 0
                while (x <= marginR + 0.5f && ix < 160) {
                    val isAcc = cfg.accentEveryN > 0 && ix > 0 && ix % cfg.accentEveryN == 0
                    canvas.drawLine(x * sx, topY * sy, x * sx, bottomY * sy, if (isAcc) accentPaint else linePaint)
                    x += stepX; ix++
                }
                var y = topY; var iy = 0
                while (y <= bottomY + 0.5f && iy < 220) {
                    val isAcc = cfg.accentEveryN > 0 && iy > 0 && iy % cfg.accentEveryN == 0
                    canvas.drawLine(marginL * sx, y * sy, marginR * sx, y * sy, if (isAcc) accentPaint else linePaint)
                    y += stepY; iy++
                }
            }
            PageTemplate.DOTTED -> {
                val r = (cfg.dotRadiusPx * sx).coerceIn(1f, 5f)
                var y = topY; var iy = 0
                while (y <= bottomY + 0.5f && iy < 200) {
                    var x = marginL; var ix = 0
                    while (x <= marginR + 0.5f && ix < 140) {
                        val isAcc = cfg.accentEveryN > 0 && ix % cfg.accentEveryN == 0 && iy % cfg.accentEveryN == 0
                        canvas.drawCircle(x * sx, y * sy, if (isAcc) r * 1.35f else r, if (isAcc) accentDotPaint else dotPaint)
                        x += stepX; ix++
                    }
                    y += stepY; iy++
                }
            }
            PageTemplate.CORNELL -> {
                val headerY = (topY + pageH * 0.05f).coerceAtMost(pageH * 0.25f)
                val cueX = marginL + usableW * 0.28f
                val summaryY = (bottomY - usableH * 0.16f).coerceAtLeast(headerY + 60f)
                canvas.drawLine(marginL * sx, headerY * sy, marginR * sx, headerY * sy, accentPaint)
                canvas.drawLine(cueX * sx, headerY * sy, cueX * sx, summaryY * sy, accentPaint)
                canvas.drawLine(marginL * sx, summaryY * sy, marginR * sx, summaryY * sy, accentPaint)
                var y = headerY + stepY; var idx = 1
                while (y < summaryY - stepY * 0.25f && idx < 180) {
                    canvas.drawLine((cueX + pageW * 0.02f) * sx, y * sy, marginR * sx, y * sy, linePaint)
                    y += stepY; idx++
                }
                var syLine = summaryY + stepY; var sIdx = 1
                while (syLine <= bottomY && sIdx < 40) {
                    canvas.drawLine(marginL * sx, syLine * sy, marginR * sx, syLine * sy, linePaint)
                    syLine += stepY; sIdx++
                }
            }
            PageTemplate.CHECKLIST -> {
                val boxSize = (stepY * 0.44f).coerceIn(10f, 32f)
                var y = topY + stepY; var idx = 1
                while (y <= bottomY && idx < 160) {
                    canvas.drawRoundRect(
                        RectF(marginL * sx, (y - boxSize * 0.85f) * sy, (marginL + boxSize) * sx, (y + boxSize * 0.15f) * sy),
                        3f, 3f, linePaint
                    )
                    canvas.drawLine((marginL + boxSize + pageW * 0.02f) * sx, y * sy, marginR * sx, y * sy, linePaint)
                    y += stepY * 1.14f; idx++
                }
            }
            PageTemplate.ISOMETRIC -> {
                val isoStep = stepX.coerceIn(18f, 120f)
                val slope = 0.57735f
                var y = -pageW
                while (y < pageH + pageW) {
                    canvas.drawLine(marginL * sx, y * sy, marginR * sx, (y + usableW * slope) * sy, linePaint)
                    canvas.drawLine(marginL * sx, y * sy, marginR * sx, (y - usableW * slope) * sy, linePaint)
                    y += isoStep
                }
            }
        }
    }
}
