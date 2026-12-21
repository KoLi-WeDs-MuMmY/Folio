package com.example.core.vlm

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.core.database.PageTemplate
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real Page-1 PNG cover thumbnails (480x552, 1:1.15 portrait cover aspect)
 * whenever a .vlm archive is saved or seeded.
 */
object VlmThumbnailRenderer {

    private const val THUMB_WIDTH = 480
    private const val THUMB_HEIGHT = 552

    fun renderPageOneThumbnail(
        title: String,
        accentColorHex: String,
        page: VlmPageJson,
        outputFile: File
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

        val accentColor = runCatching { Color.parseColor(accentColorHex) }
            .getOrElse { Color.parseColor("#5B7E6C") }

        val scaleX = THUMB_WIDTH / page.width.coerceAtLeast(1f)
        val scaleY = THUMB_HEIGHT / page.height.coerceAtLeast(1f)

        // Draw paper template lines/grid/dots
        drawTemplatePattern(canvas, page.template)

        // Top editorial accent bar & title
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(28f, 26f, 112f, 34f),
            4f,
            4f,
            accentPaint
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E2325")
            textSize = 28f
            isFakeBoldText = true
        }
        canvas.drawText(title.take(24), 28f, 70f, titlePaint)

        // Draw real vector strokes
        page.strokes.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            val baseColor = runCatching { Color.parseColor(stroke.colorHex) }
                .getOrElse { Color.parseColor("#1E2325") }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = baseColor
                val effectiveStyle = if (stroke.isHighlighter) VlmPenStyle.HIGHLIGHTER else stroke.penStyle
                alpha = when (effectiveStyle) {
                    VlmPenStyle.HIGHLIGHTER -> 92
                    VlmPenStyle.PENCIL -> 150
                    VlmPenStyle.MARKER -> 195
                    else -> 235
                }
                if (effectiveStyle == VlmPenStyle.DASHED) {
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(16f, 10f), 0f)
                } else if (effectiveStyle == VlmPenStyle.DOTTED) {
                    pathEffect = android.graphics.DashPathEffect(floatArrayOf(0.1f, 14f), 0f)
                }
                style = Paint.Style.STROKE
                strokeWidth = (stroke.strokeWidth * scaleX).coerceIn(1.5f, 18f)
                strokeCap = if (effectiveStyle == VlmPenStyle.HIGHLIGHTER) Paint.Cap.SQUARE else Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = Path()
            stroke.points.forEachIndexed { idx, pt ->
                val sx = pt.x * scaleX
                val sy = pt.y * scaleY
                if (idx == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
            }
            canvas.drawPath(path, strokePaint)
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

        // Draw compact visual summaries for Audio & 3D GLB embeds
        page.embeds.forEachIndexed { idx, embed ->
            when (embed) {
                is VlmEmbed.AudioWaveform -> {
                    val top = (THUMB_HEIGHT - 84f - idx * 46f).coerceAtLeast(120f)
                    val box = RectF(28f, top, THUMB_WIDTH - 28f, top + 36f)
                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#1D232A")
                    }
                    canvas.drawRoundRect(box, 10f, 10f, bgPaint)
                    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        strokeWidth = 3f
                        strokeCap = Paint.Cap.ROUND
                    }
                    val peaks = embed.waveformPeaks.ifEmpty { listOf(0.3f, 0.7f, 0.5f, 0.8f, 0.4f, 0.6f) }
                    val step = (box.width() - 32f) / peaks.size.coerceAtLeast(1)
                    peaks.forEachIndexed { pIdx, peak ->
                        val bx = box.left + 16f + pIdx * step
                        val halfH = (peak.coerceIn(0.15f, 1f) * 11f)
                        canvas.drawLine(bx, box.centerY() - halfH, bx, box.centerY() + halfH, barPaint)
                    }
                }
                is VlmEmbed.Model3dGlb -> {
                    val rect = RectF(
                        embed.x * scaleX,
                        embed.y * scaleY,
                        (embed.x + embed.width) * scaleX,
                        (embed.y + embed.height) * scaleY
                    )
                    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#E3EAEF")
                        style = Paint.Style.FILL
                    }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#4C6478")
                        style = Paint.Style.STROKE
                        strokeWidth = 2.5f
                    }
                    canvas.drawRoundRect(rect, 12f, 12f, cardPaint)
                    canvas.drawRoundRect(rect, 12f, 12f, borderPaint)
                    val cx = rect.centerX()
                    val cy = rect.centerY()
                    val r = (minOf(rect.width(), rect.height()) * 0.28f).coerceAtLeast(12f)
                    canvas.drawCircle(cx, cy, r, borderPaint)
                }
                is VlmEmbed.ImageEmbed -> {
                    val rect = RectF(
                        embed.x * scaleX,
                        embed.y * scaleY,
                        (embed.x + embed.width) * scaleX,
                        (embed.y + embed.height) * scaleY
                    )
                    val imgPlaceholder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#E0E6EC")
                        style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(rect, 8f, 8f, imgPlaceholder)
                }
                is VlmEmbed.WebClip -> {
                    val rect = RectF(
                        embed.x * scaleX,
                        embed.y * scaleY,
                        (embed.x + embed.width) * scaleX,
                        (embed.y + 72f) * scaleY
                    )
                    val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#E3EDF7")
                        style = Paint.Style.FILL
                    }
                    canvas.drawRoundRect(rect, 8f, 8f, clipPaint)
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

    private fun drawTemplatePattern(canvas: Canvas, template: PageTemplate) {
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D5CEC0")
            strokeWidth = 1.2f
        }
        when (template) {
            PageTemplate.BLANK -> Unit
            PageTemplate.RULED -> {
                val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D38477")
                    strokeWidth = 1.6f
                }
                canvas.drawLine(64f, 0f, 64f, THUMB_HEIGHT.toFloat(), marginPaint)
                var y = 104f
                while (y < THUMB_HEIGHT - 24f) {
                    canvas.drawLine(0f, y, THUMB_WIDTH.toFloat(), y, rulePaint)
                    y += 32f
                }
            }
            PageTemplate.GRID -> {
                var x = 32f
                while (x < THUMB_WIDTH) {
                    canvas.drawLine(x, 0f, x, THUMB_HEIGHT.toFloat(), rulePaint)
                    x += 32f
                }
                var y = 32f
                while (y < THUMB_HEIGHT) {
                    canvas.drawLine(0f, y, THUMB_WIDTH.toFloat(), y, rulePaint)
                    y += 32f
                }
            }
            PageTemplate.NARROW_RULED -> {
                val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D38477")
                    strokeWidth = 1.6f
                }
                canvas.drawLine(64f, 0f, THUMB_WIDTH.toFloat(), 0f, rulePaint)
                canvas.drawLine(64f, 0f, 64f, THUMB_HEIGHT.toFloat(), marginPaint)
                var y = 72f
                while (y < THUMB_HEIGHT - 24f) {
                    canvas.drawLine(0f, y, THUMB_WIDTH.toFloat(), y, rulePaint)
                    y += 20f
                }
            }
            PageTemplate.CORNELL -> {
                val marginPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#8A8474")
                    strokeWidth = 1.8f
                }
                canvas.drawLine(28f, 84f, THUMB_WIDTH.toFloat() - 28f, 84f, marginPaint)
                canvas.drawLine(THUMB_WIDTH * 0.36f, 84f, THUMB_WIDTH * 0.36f, THUMB_HEIGHT - 120f, marginPaint)
                canvas.drawLine(28f, THUMB_HEIGHT - 120f, THUMB_WIDTH.toFloat() - 28f, THUMB_HEIGHT - 120f, marginPaint)
                var y = 120f
                while (y < THUMB_HEIGHT - 132f) {
                    canvas.drawLine(THUMB_WIDTH * 0.36f + 16f, y, THUMB_WIDTH.toFloat() - 28f, y, rulePaint)
                    y += 28f
                }
            }
            PageTemplate.DOTTED -> {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#A5ABA6")
                    style = Paint.Style.FILL
                }
                var y = 96f
                while (y < THUMB_HEIGHT - 20f) {
                    var x = 28f
                    while (x < THUMB_WIDTH - 20f) {
                        canvas.drawCircle(x, y, 2f, dotPaint)
                        x += 28f
                    }
                    y += 28f
                }
            }
            PageTemplate.CHECKLIST -> {
                var y = 104f
                val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#A5ABA6")
                    style = Paint.Style.STROKE
                    strokeWidth = 1.6f
                }
                while (y < THUMB_HEIGHT - 24f) {
                    canvas.drawRoundRect(RectF(32f, y - 14f, 48f, y + 2f), 4f, 4f, boxPaint)
                    canvas.drawLine(62f, y, THUMB_WIDTH - 28f, y, rulePaint)
                    y += 34f
                }
            }
            PageTemplate.ISOMETRIC -> {
                val step = 36f
                var y = -THUMB_WIDTH.toFloat()
                while (y < THUMB_HEIGHT + THUMB_WIDTH) {
                    canvas.drawLine(0f, y, THUMB_WIDTH.toFloat(), y + THUMB_WIDTH * 0.577f, rulePaint)
                    canvas.drawLine(0f, y, THUMB_WIDTH.toFloat(), y - THUMB_WIDTH * 0.577f, rulePaint)
                    y += step
                }
            }
        }
    }
}
