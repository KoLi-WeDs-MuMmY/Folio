package com.example.feature.editor.engine

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.DashPathEffect
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.toColorInt
import com.example.core.database.PageTemplate
import com.example.core.vlm.VlmLineStyle
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmStrokePoint
import com.example.core.vlm.VlmTemplateConfig
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class RulerState(
    val visible: Boolean = false,
    val centerX: Float = 500f,
    val centerY: Float = 600f,
    val angleDeg: Float = 0f,
    val length: Float = 560f,
    val thickness: Float = 76f
)

data class MagicStrokeAnim(
    val stroke: VlmStroke,
    val endedAtMs: Long? = null // null while still drawing
) {
    companion object {
        const val HOLD_MS = 1800L
        const val FADE_MS = 800L
    }
}

fun parseHexColorSafe(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { Color(hex.toColorInt()) }.getOrElse { fallback }
}

fun parseHexAndroidColorSafe(hex: String?, fallback: Int): Int {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { hex.toColorInt() }.getOrElse { fallback }
}

/**
 * Reusable procedural textures & offscreen scratch buffer so Highlighter / Pencil
 * render at 60-120 FPS with zero per-frame allocations and zero alpha overlap rings.
 */
object BrushTextureCache {
    private const val GRAIN_SIZE = 256
    private const val DAB_SIZE = 48

    private var grainBitmap: Bitmap? = null
    private var grainShader: BitmapShader? = null
    private val pencilDabCache = HashMap<Int, Bitmap>()

    // Reusable scratch layer for alpha-flat highlighter/marker compositing
    private var scratchBitmap: Bitmap? = null
    private var scratchCanvas: AndroidCanvas? = null

    fun getPaperGrainBitmap(): Bitmap {
        grainBitmap?.let { return it }
        val rng = Random(42071)
        val bmp = Bitmap.createBitmap(GRAIN_SIZE, GRAIN_SIZE, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(GRAIN_SIZE * GRAIN_SIZE)
        for (y in 0 until GRAIN_SIZE) {
            for (x in 0 until GRAIN_SIZE) {
                val fine = rng.nextFloat()
                val mid = (sin(x * 0.21) * cos(y * 0.27) + 1.0).toFloat() * 0.5f
                val tooth = (fine * 0.70f + mid * 0.30f)
                // High-contrast tooth valleys for authentic dry graphite grain
                val alpha = when {
                    tooth < 0.22f -> (tooth * 180f).toInt()
                    tooth > 0.78f -> 255
                    else -> (110 + (tooth - 0.22f) * 255f).toInt().coerceIn(70, 255)
                }
                pixels[y * GRAIN_SIZE + x] = AndroidColor.argb(alpha, 255, 255, 255)
            }
        }
        bmp.setPixels(pixels, 0, GRAIN_SIZE, 0, 0, GRAIN_SIZE, GRAIN_SIZE)
        grainBitmap = bmp
        return bmp
    }

    fun getPaperGrainShader(): BitmapShader {
        grainShader?.let { return it }
        val shader = BitmapShader(
            getPaperGrainBitmap(),
            Shader.TileMode.REPEAT,
            Shader.TileMode.REPEAT
        )
        grainShader = shader
        return shader
    }

    /** Hard-edged speckled graphite dab per color (eliminates blurry airbrush feel). */
    fun getPencilDabBitmap(argbColor: Int): Bitmap {
        val key = argbColor or (0xFF shl 24)
        pencilDabCache[key]?.let { return it }
        if (pencilDabCache.size > 28) pencilDabCache.clear()

        val bmp = Bitmap.createBitmap(DAB_SIZE, DAB_SIZE, Bitmap.Config.ARGB_8888)
        val r = DAB_SIZE / 2f
        val red = AndroidColor.red(key)
        val green = AndroidColor.green(key)
        val blue = AndroidColor.blue(key)
        val rng = Random(key xor 0x5F3759DF)

        val pixels = IntArray(DAB_SIZE * DAB_SIZE)
        for (y in 0 until DAB_SIZE) {
            for (x in 0 until DAB_SIZE) {
                val dx = (x - r) / r
                val dy = (y - r) / r
                val dist = hypot(dx, dy)
                if (dist >= 1f) continue
                // Crisp outer shoulder rather than soft Gaussian blur
                val edge = ((1f - dist) / 0.22f).coerceIn(0f, 1f)
                val speckle = if (rng.nextFloat() > 0.20f) (0.58f + 0.42f * rng.nextFloat()) else 0.08f
                val alpha = (edge * speckle * 245f).toInt().coerceIn(0, 255)
                pixels[y * DAB_SIZE + x] = AndroidColor.argb(alpha, red, green, blue)
            }
        }
        bmp.setPixels(pixels, 0, DAB_SIZE, 0, 0, DAB_SIZE, DAB_SIZE)
        pencilDabCache[key] = bmp
        return bmp
    }

    fun acquireScratchCanvas(width: Int, height: Int): Pair<Bitmap, AndroidCanvas> {
        val safeW = width.coerceIn(16, 2048)
        val safeH = height.coerceIn(16, 2048)
        val existing = scratchBitmap
        if (existing != null && !existing.isRecycled && existing.width >= safeW && existing.height >= safeH) {
            val c = scratchCanvas ?: AndroidCanvas(existing).also { scratchCanvas = it }
            c.save()
            c.clipRect(0, 0, safeW, safeH)
            c.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)
            c.restore()
            return existing to c
        }
        val bmp = Bitmap.createBitmap(max(safeW, 256), max(safeH, 256), Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        scratchBitmap = bmp
        scratchCanvas = c
        return bmp to c
    }
}

/**
 * True 1D One-Euro low-pass filter for jitter-free, low-latency stylus tracking.
 */
class OneEuroFilter1D(
    private var minCutoff: Float = 1.4f,
    private var beta: Float = 0.015f,
    private val dCutoff: Float = 1.0f
) {
    private var hasLast = false
    private var lastValue = 0f
    private var lastDeriv = 0f
    private var lastTimeSec = 0f

    fun configure(minCutoff: Float, beta: Float) {
        this.minCutoff = minCutoff.coerceIn(0.25f, 8.0f)
        this.beta = beta.coerceIn(0.001f, 0.3f)
    }

    fun reset() {
        hasLast = false
        lastValue = 0f
        lastDeriv = 0f
        lastTimeSec = 0f
    }

    private fun smoothingAlpha(cutoff: Float, dt: Float): Float {
        val tau = 1f / (2f * PI.toFloat() * cutoff.coerceAtLeast(0.05f))
        return 1f / (1f + tau / dt.coerceAtLeast(0.001f))
    }

    fun filter(value: Float, timeMs: Long): Float {
        val t = timeMs / 1000f
        if (!hasLast) {
            hasLast = true
            lastValue = value
            lastDeriv = 0f
            lastTimeSec = t
            return value
        }
        val dt = (t - lastTimeSec).coerceIn(0.002f, 0.1f)
        lastTimeSec = t

        val rawDeriv = (value - lastValue) / dt
        val aD = smoothingAlpha(dCutoff, dt)
        val filteredDeriv = lastDeriv + aD * (rawDeriv - lastDeriv)
        lastDeriv = filteredDeriv

        val cutoff = minCutoff + beta * abs(filteredDeriv)
        val aX = smoothingAlpha(cutoff, dt)
        val filtered = lastValue + aX * (value - lastValue)
        lastValue = filtered
        return filtered
    }
}

/**
 * Independent One-Euro stabilizers for (x, y), pressure, and velocity so fast curves
 * stay silky smooth and never swell into blobs or pinch unexpectedly.
 */
class AdaptiveStrokeFilter {
    private val xFilter = OneEuroFilter1D(minCutoff = 1.6f, beta = 0.025f)
    private val yFilter = OneEuroFilter1D(minCutoff = 1.6f, beta = 0.025f)
    private val pressureFilter = OneEuroFilter1D(minCutoff = 1.1f, beta = 0.01f)
    private val velocityFilter = OneEuroFilter1D(minCutoff = 1.0f, beta = 0.008f)

    private var lastRawX = 0f
    private var lastRawY = 0f
    private var lastRawTimeMs = 0L
    private var hasLastRaw = false
    private var lastSmoothX = 0f
    private var lastSmoothY = 0f
    private var smoothedVelocity = 0f

    fun reset() {
        xFilter.reset()
        yFilter.reset()
        pressureFilter.reset()
        velocityFilter.reset()
        hasLastRaw = false
        smoothedVelocity = 0f
    }

    fun filter(
        x: Float,
        y: Float,
        rawPressure: Float,
        isStylus: Boolean,
        tiltX: Float = 0f,
        tiltY: Float = 0f,
        timeMs: Long = System.currentTimeMillis(),
        stabilization: Float = 0f,
        pressureSensitivity: Float = 1.0f
    ): VlmStrokePoint {
        val stab = stabilization.coerceIn(0f, 1f)
        val rawVel = if (hasLastRaw) {
            val dt = (timeMs - lastRawTimeMs).coerceAtLeast(1L).toFloat()
            hypot(x - lastRawX, y - lastRawY) / dt
        } else 0.25f
        lastRawX = x
        lastRawY = y
        lastRawTimeMs = timeMs
        hasLastRaw = true

        val basePressure = if (isStylus && rawPressure > 0f) {
            rawPressure.coerceIn(0.05f, 1.0f)
        } else {
            val speedNorm = (rawVel / 2.2f).coerceIn(0f, 1f)
            (0.88f - speedNorm * 0.58f).coerceIn(0.20f, 0.96f)
        }
        val shapedPressure = (basePressure.pow((1f / pressureSensitivity.coerceIn(0.3f, 1.8f)))).coerceIn(0.08f, 1.25f)

        // ZERO live beautification when stabilization == 0: pass raw stylus (x, y) & pressure directly!
        if (stab <= 0.02f) {
            smoothedVelocity = rawVel.coerceIn(0f, 4.5f)
            lastSmoothX = x
            lastSmoothY = y
            return VlmStrokePoint(
                x = x,
                y = y,
                pressure = shapedPressure,
                tiltX = tiltX,
                tiltY = tiltY,
                timeMs = timeMs
            )
        }

        val xyCutoff = 4.2f - stab * 3.2f
        val xyBeta = 0.06f - stab * 0.042f
        xFilter.configure(xyCutoff, xyBeta)
        yFilter.configure(xyCutoff, xyBeta)
        pressureFilter.configure(1.8f - stab * 0.8f, 0.015f)
        velocityFilter.configure(1.6f - stab * 0.7f, 0.01f)

        smoothedVelocity = velocityFilter.filter(rawVel.coerceIn(0f, 4.5f), timeMs)
        val smoothP = pressureFilter.filter(shapedPressure, timeMs).coerceIn(0.08f, 1.25f)
        val sx = xFilter.filter(x, timeMs)
        val sy = yFilter.filter(y, timeMs)
        lastSmoothX = sx
        lastSmoothY = sy

        return VlmStrokePoint(
            x = sx,
            y = sy,
            pressure = smoothP,
            tiltX = tiltX,
            tiltY = tiltY,
            timeMs = timeMs
        )
    }

    /** Lightweight one-frame velocity-predicted tip point (cleared automatically next frame). */
    fun predictTip(horizonMs: Float = 11f): VlmStrokePoint? {
        if (!hasLastRaw) return null
        val dx = lastRawX - lastSmoothX
        val dy = lastRawY - lastSmoothY
        val dist = hypot(dx, dy)
        if (dist < 0.8f) return null
        val lead = (horizonMs / 16f).coerceIn(0.35f, 1.05f)
        return VlmStrokePoint(
            x = lastRawX + dx * 0.45f * lead,
            y = lastRawY + dy * 0.45f * lead,
            pressure = 0.8f,
            timeMs = lastRawTimeMs + horizonMs.toLong()
        )
    }
}

private data class DenseSample(
    val x: Float,
    val y: Float,
    val pressure: Float,
    val velocity: Float,
    val tiltX: Float,
    val tiltY: Float
)

private fun buildSmoothSamples(raw: List<VlmStrokePoint>, spacing: Float): List<DenseSample> {
    if (raw.isEmpty()) return emptyList()
    val safeSpacing = spacing.coerceAtLeast(0.75f)
    fun toDense(p: VlmStrokePoint, prev: VlmStrokePoint?): DenseSample {
        val vel = if (prev != null && p.timeMs > prev.timeMs) {
            hypot(p.x - prev.x, p.y - prev.y) / (p.timeMs - prev.timeMs).coerceAtLeast(1L)
        } else if (prev != null) {
            hypot(p.x - prev.x, p.y - prev.y) / 12f
        } else {
            0.3f
        }
        return DenseSample(p.x, p.y, p.pressure, vel, p.tiltX, p.tiltY)
    }

    if (raw.size == 1) return listOf(toDense(raw[0], null))
    val denseRaw = List(raw.size) { i -> toDense(raw[i], if (i > 0) raw[i - 1] else null) }
    if (denseRaw.size == 2) {
        return sampleQuad(denseRaw[0], denseRaw[0], denseRaw[1], safeSpacing)
    }

    val out = ArrayList<DenseSample>(denseRaw.size * 3)
    var prevMid = DenseSample(
        x = (denseRaw[0].x + denseRaw[1].x) * 0.5f,
        y = (denseRaw[0].y + denseRaw[1].y) * 0.5f,
        pressure = denseRaw[0].pressure,
        velocity = denseRaw[0].velocity,
        tiltX = denseRaw[0].tiltX,
        tiltY = denseRaw[0].tiltY
    )
    out.add(denseRaw[0])
    for (i in 1 until denseRaw.size - 1) {
        val curr = denseRaw[i]
        val next = denseRaw[i + 1]
        val mid = DenseSample(
            x = (curr.x + next.x) * 0.5f,
            y = (curr.y + next.y) * 0.5f,
            pressure = curr.pressure,
            velocity = curr.velocity,
            tiltX = curr.tiltX,
            tiltY = curr.tiltY
        )
        val seg = sampleQuad(prevMid, curr, mid, safeSpacing)
        for (j in 1 until seg.size) out.add(seg[j])
        prevMid = mid
    }
    out.add(denseRaw.last())
    return out
}

private fun sampleQuad(p0: DenseSample, p1: DenseSample, p2: DenseSample, spacing: Float): List<DenseSample> {
    val approxLen = hypot(p1.x - p0.x, p1.y - p0.y) + hypot(p2.x - p1.x, p2.y - p1.y)
    val steps = (approxLen / spacing).roundToInt().coerceIn(1, 20)
    val list = ArrayList<DenseSample>(steps + 1)
    for (i in 0..steps) {
        val t = i.toFloat() / steps
        val inv = 1f - t
        list.add(
            DenseSample(
                x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x,
                y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y,
                pressure = inv * p0.pressure + t * p2.pressure,
                velocity = inv * p0.velocity + t * p2.velocity,
                tiltX = inv * p0.tiltX + t * p2.tiltX,
                tiltY = inv * p0.tiltY + t * p2.tiltY
            )
        )
    }
    return list
}

private fun buildSmoothAndroidPath(pts: List<VlmStrokePoint>, sx: Float, sy: Float): AndroidPath =
    AndroidPath().apply {
        moveTo(pts[0].x * sx, pts[0].y * sy)
        if (pts.size == 2) {
            lineTo(pts[1].x * sx, pts[1].y * sy)
        } else {
            for (i in 1 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = ((p0.x + p1.x) * 0.5f) * sx
                val midY = ((p0.y + p1.y) * 0.5f) * sy
                quadTo(p0.x * sx, p0.y * sy, midX, midY)
            }
            val last = pts.last()
            lineTo(last.x * sx, last.y * sy)
        }
    }

/**
 * Computes a continuous variable-width ribbon polygon mesh (zero oval/zebra striping!)
 * by offsetting left/right edges along perpendicular normals at each smoothed vertex.
 */
private fun buildVariableWidthRibbonPath(
    samples: List<DenseSample>,
    sx: Float,
    sy: Float,
    halfWidthAt: (index: Int, sample: DenseSample) -> Float
): AndroidPath {
    val n = samples.size
    val leftX = FloatArray(n)
    val leftY = FloatArray(n)
    val rightX = FloatArray(n)
    val rightY = FloatArray(n)

    var prevNx = 0f
    var prevNy = -1f
    for (i in 0 until n) {
        val p = samples[i]
        val prev = samples[max(0, i - 1)]
        val next = samples[min(n - 1, i + 1)]
        val dx = (next.x - prev.x) * sx
        val dy = (next.y - prev.y) * sy
        val len = hypot(dx, dy)
        val nx: Float
        val ny: Float
        if (len > 0.001f) {
            nx = -dy / len
            ny = dx / len
            prevNx = nx
            prevNy = ny
        } else {
            nx = prevNx
            ny = prevNy
        }
        val hw = halfWidthAt(i, p).coerceAtLeast(0.45f)
        val cx = p.x * sx
        val cy = p.y * sy
        leftX[i] = cx + nx * hw
        leftY[i] = cy + ny * hw
        rightX[i] = cx - nx * hw
        rightY[i] = cy - ny * hw
    }

    return AndroidPath().apply {
        moveTo(leftX[0], leftY[0])
        for (i in 1 until n) lineTo(leftX[i], leftY[i])
        // Clean round end cap
        for (i in n - 1 downTo 0) lineTo(rightX[i], rightY[i])
        close()
    }
}

/**
 * Computes a continuous angled chisel-nib ribbon mesh for Calligraphy so fast strokes
 * form solid unbroken strokes with zero diagonal striping.
 */
private fun buildCalligraphyRibbonPath(
    samples: List<DenseSample>,
    sx: Float,
    sy: Float,
    baseW: Float,
    nibAngleDeg: Float
): AndroidPath {
    val rad = Math.toRadians(-nibAngleDeg.coerceIn(0f, 90f).toDouble())
    val ux = cos(rad).toFloat()
    val uy = sin(rad).toFloat()
    val n = samples.size
    val leftX = FloatArray(n)
    val leftY = FloatArray(n)
    val rightX = FloatArray(n)
    val rightY = FloatArray(n)

    for (i in 0 until n) {
        val p = samples[i]
        val halfNib = (baseW * (0.68f + 0.44f * p.pressure.coerceIn(0.22f, 1.2f))).coerceAtLeast(1.2f)
        val cx = p.x * sx
        val cy = p.y * sy
        leftX[i] = cx + ux * halfNib
        leftY[i] = cy + uy * halfNib
        rightX[i] = cx - ux * halfNib
        rightY[i] = cy - uy * halfNib
    }

    return AndroidPath().apply {
        moveTo(leftX[0], leftY[0])
        for (i in 1 until n) lineTo(leftX[i], leftY[i])
        for (i in n - 1 downTo 0) lineTo(rightX[i], rightY[i])
        close()
    }
}

private val sharedFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
}

private val sharedStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeJoin = Paint.Join.ROUND
    strokeCap = Paint.Cap.ROUND
}

/**
 * Production Android Canvas stroke renderer shared across:
 * 1. Dry 6-zone offscreen bitmap tiles
 * 2. Wet live ink overlay
 * 3. Home Cover & Page Thumbnail previews
 */
fun drawStrokeToAndroidCanvas(
    canvas: AndroidCanvas,
    stroke: VlmStroke,
    sx: Float,
    sy: Float,
    layerOpacity: Float = 1f,
    isSelected: Boolean = false,
    isDarkPaper: Boolean = false,
    isActivePlaybackMatch: Boolean = false,
    offsetX: Float = 0f,
    offsetY: Float = 0f
) {
    val pts = stroke.points
    if (pts.isEmpty()) return

    val baseArgb = if (isActivePlaybackMatch) {
        AccentSagePrimary.toArgb()
    } else {
        parseHexAndroidColorSafe(stroke.colorHex, AndroidColor.parseColor("#1E2325"))
    }
    val effectiveStyle = if (stroke.isHighlighter) VlmPenStyle.HIGHLIGHTER else stroke.penStyle
    val alphaMul = (layerOpacity * stroke.opacity).coerceIn(0.04f, 1f)
    val baseW = (stroke.strokeWidth * sx).coerceAtLeast(1.1f)

    val savedCount = if (offsetX != 0f || offsetY != 0f) {
        canvas.save().also { canvas.translate(offsetX, offsetY) }
    } else -1

    try {
        // ---- Single-Tap / Dot Rendering (Requirement #5) ----
        if (pts.size == 1) {
            val pt = pts[0]
            val cx = pt.x * sx
            val cy = pt.y * sy
            when (effectiveStyle) {
                VlmPenStyle.CALLIGRAPHY -> {
                    val nibW = baseW * (1.28f + 0.65f * pt.pressure.coerceIn(0.25f, 1.2f))
                    val nibH = max(1.4f, baseW * 0.24f)
                    canvas.save()
                    canvas.rotate(-stroke.nibAngleDeg.coerceIn(0f, 90f), cx, cy)
                    sharedFillPaint.color = baseArgb
                    sharedFillPaint.alpha = (248 * alphaMul).toInt().coerceIn(1, 255)
                    canvas.drawOval(RectF(cx - nibW * 0.5f, cy - nibH * 0.5f, cx + nibW * 0.5f, cy + nibH * 0.5f), sharedFillPaint)
                    canvas.restore()
                }
                VlmPenStyle.PENCIL -> {
                    val dab = BrushTextureCache.getPencilDabBitmap(baseArgb)
                    val d = max(4f, baseW * (1.05f + 0.45f * pt.pressure.coerceIn(0.2f, 1.2f)))
                    sharedFillPaint.alpha = (180 * alphaMul).toInt().coerceIn(1, 255)
                    canvas.drawBitmap(
                        dab,
                        null,
                        RectF(cx - d * 0.5f, cy - d * 0.5f, cx + d * 0.5f, cy + d * 0.5f),
                        sharedFillPaint
                    )
                }
                VlmPenStyle.MAGIC -> {
                    sharedFillPaint.color = baseArgb
                    sharedFillPaint.alpha = (64 * alphaMul).toInt()
                    canvas.drawCircle(cx, cy, baseW * 1.45f, sharedFillPaint)
                    sharedFillPaint.color = AndroidColor.WHITE
                    sharedFillPaint.alpha = (238 * alphaMul).toInt()
                    canvas.drawCircle(cx, cy, max(1.5f, baseW * 0.4f), sharedFillPaint)
                }
                VlmPenStyle.HIGHLIGHTER -> {
                    sharedFillPaint.color = baseArgb
                    sharedFillPaint.alpha = (92 * alphaMul).toInt().coerceIn(1, 255)
                    canvas.drawCircle(cx, cy, baseW * 0.54f, sharedFillPaint)
                }
                else -> {
                    val r = max(1.1f, baseW * 0.5f * (0.55f + 0.55f * pt.pressure.coerceIn(0.2f, 1.2f)))
                    sharedFillPaint.color = baseArgb
                    sharedFillPaint.alpha = (255 * alphaMul).toInt().coerceIn(1, 255)
                    canvas.drawCircle(cx, cy, r, sharedFillPaint)
                }
            }
            return
        }

        when (effectiveStyle) {
            VlmPenStyle.FOUNTAIN -> {
                // Freenotes-matched expressive fountain pen: ultra-thin hairline flicks + lush swells + fine tapered tail!
                val samples = buildSmoothSamples(pts, max(1.8f, stroke.strokeWidth * 0.36f))
                val total = samples.size
                val ribbon = buildVariableWidthRibbonPath(samples, sx, sy) { i, s ->
                    val entryTaper = if (total > 6) (i / 3.5f).coerceIn(0.24f, 1f) else 1f
                    val exitTaper = if (total > 8) ((total - 1 - i) / 7.5f).coerceIn(0.14f, 1f) else 1f
                    val velFactor = (1.18f - (s.velocity / 1.85f).coerceIn(0f, 0.82f)).coerceIn(0.22f, 1.18f)
                    val pNorm = s.pressure.coerceIn(0.15f, 1.3f)
                    baseW * 0.58f * (0.20f + 1.18f * pNorm) * velFactor * min(entryTaper, exitTaper)
                }
                sharedFillPaint.color = baseArgb
                sharedFillPaint.alpha = (255 * alphaMul).toInt().coerceIn(1, 255)
                sharedFillPaint.shader = null
                canvas.drawPath(ribbon, sharedFillPaint)
                val first = samples.first()
                val last = samples.last()
                canvas.drawCircle(first.x * sx, first.y * sy, max(0.6f, baseW * 0.14f), sharedFillPaint)
                canvas.drawCircle(last.x * sx, last.y * sy, max(0.5f, baseW * 0.10f), sharedFillPaint)
            }

            VlmPenStyle.CALLIGRAPHY -> {
                // Sharp chisel-nib contrast: thin hairline diagonals, bold vertical strokes
                val samples = buildSmoothSamples(pts, max(1.6f, stroke.strokeWidth * 0.30f))
                val ribbon = buildCalligraphyRibbonPath(samples, sx, sy, baseW * 1.14f, stroke.nibAngleDeg)
                sharedFillPaint.color = baseArgb
                sharedFillPaint.alpha = (255 * alphaMul).toInt().coerceIn(1, 255)
                sharedFillPaint.shader = null
                canvas.drawPath(ribbon, sharedFillPaint)
                val first = samples.first()
                val last = samples.last()
                val r = max(0.6f, baseW * 0.11f)
                canvas.drawCircle(first.x * sx, first.y * sy, r, sharedFillPaint)
                canvas.drawCircle(last.x * sx, last.y * sy, r, sharedFillPaint)
            }

            VlmPenStyle.BRUSH -> {
                // Broad wet organic brush with expressive pressure & soft feathered edges (Freenotes "no shut!" feel)
                val samples = buildSmoothSamples(pts, max(1.8f, stroke.strokeWidth * 0.36f))
                val total = samples.size
                val ribbon = buildVariableWidthRibbonPath(samples, sx, sy) { i, s ->
                    val velScale = (1.22f - (s.velocity * 0.38f).coerceIn(0f, 0.58f))
                    val tStart = if (total > 6) (i / 4f).coerceIn(0.32f, 1f) else 1f
                    val tEnd = if (total > 6) ((total - 1 - i) / 5.5f).coerceIn(0.20f, 1f) else 1f
                    baseW * 0.92f * s.pressure.coerceIn(0.32f, 1.45f) * velScale * min(tStart, tEnd)
                }
                // Soft outer bleed pass for realistic wet watercolor/marker rim
                sharedFillPaint.color = baseArgb
                sharedFillPaint.alpha = (46 * alphaMul).toInt().coerceIn(1, 255)
                sharedFillPaint.shader = null
                canvas.drawPath(ribbon, sharedFillPaint)
                sharedStrokePaint.color = baseArgb
                sharedStrokePaint.alpha = (54 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = max(1.2f, baseW * 0.24f)
                sharedStrokePaint.pathEffect = null
                sharedStrokePaint.xfermode = null
                canvas.drawPath(ribbon, sharedStrokePaint)
                sharedFillPaint.alpha = (232 * alphaMul).toInt().coerceIn(1, 255)
                canvas.drawPath(ribbon, sharedFillPaint)
            }

            VlmPenStyle.BALLPOINT -> {
                // Razor-sharp dense uniform gel/ballpoint ink (faithful raw polyline, zero curve bloat!)
                sharedStrokePaint.color = baseArgb
                sharedStrokePaint.alpha = (255 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = baseW
                sharedStrokePaint.strokeCap = Paint.Cap.ROUND
                sharedStrokePaint.strokeJoin = Paint.Join.ROUND
                sharedStrokePaint.pathEffect = null
                sharedStrokePaint.xfermode = null
                val path = AndroidPath().apply {
                    moveTo(pts[0].x * sx, pts[0].y * sy)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x * sx, pts[i].y * sy)
                    }
                }
                canvas.drawPath(path, sharedStrokePaint)
            }

            VlmPenStyle.PENCIL -> {
                // Vibrant grainy crayon/charcoal texture with fuzzy organic edge bleed (matches Freenotes orange "Hi"!)
                val dab = BrushTextureCache.getPencilDabBitmap(baseArgb)
                val spacing = max(1.4f, stroke.strokeWidth * 0.22f)
                val samples = buildSmoothSamples(pts, spacing)
                val bounds = computeStrokeBounds(stroke, pad = stroke.strokeWidth * 3.0f + 22f)
                val layerL = (bounds.left * sx).coerceAtLeast(-24f)
                val layerT = (bounds.top * sy).coerceAtLeast(-24f)
                val layerR = bounds.right * sx
                val layerB = bounds.bottom * sy
                val saveLayerId = canvas.saveLayer(layerL, layerT, layerR, layerB, null)

                val dabPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                for (i in samples.indices) {
                    val p = samples[i]
                    val tiltMag = hypot(p.tiltX, p.tiltY)
                    val isShading = tiltMag > 20f
                    val tiltBoost = if (isShading) 1f + (tiltMag - 20f) / 38f else 1f
                    val jitterX = (((i * 73) % 19) - 9) * 0.08f * baseW
                    val jitterY = (((i * 41) % 17) - 8) * 0.08f * baseW
                    val diameter = max(4.2f, baseW * (1.28f + 0.55f * p.pressure.coerceIn(0.3f, 1.25f)) * tiltBoost)
                    val alpha = ((0.52f + 0.42f * p.pressure.coerceIn(0.25f, 1f)).coerceIn(0.42f, 0.96f) * alphaMul * 255f).toInt()
                    dabPaint.alpha = alpha.coerceIn(1, 255)
                    val cx = p.x * sx + jitterX
                    val cy = p.y * sy + jitterY
                    val rotDeg = if (isShading) {
                        Math.toDegrees(atan2(p.tiltY.toDouble(), p.tiltX.toDouble())).toFloat()
                    } else {
                        ((i * 57.3f) % 360f)
                    }
                    val dw = if (isShading) diameter * 1.55f else diameter
                    val dh = if (isShading) diameter * 0.84f else diameter
                    canvas.save()
                    canvas.rotate(rotDeg, cx, cy)
                    canvas.drawBitmap(dab, null, RectF(cx - dw * 0.5f, cy - dh * 0.5f, cx + dw * 0.5f, cy + dh * 0.5f), dabPaint)
                    canvas.restore()
                }
                // Soft saturated core pass so strokes feel vivid & bold rather than faint grey
                sharedStrokePaint.color = baseArgb
                sharedStrokePaint.alpha = (178 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = max(2f, baseW * 0.72f)
                sharedStrokePaint.strokeCap = Paint.Cap.ROUND
                sharedStrokePaint.strokeJoin = Paint.Join.ROUND
                sharedStrokePaint.pathEffect = null
                sharedStrokePaint.xfermode = null
                canvas.drawPath(buildSmoothAndroidPath(pts, sx, sy), sharedStrokePaint)

                // Mask gently through paper-grain tile via DST_IN for real toothy chalk edges
                val grainPaint = Paint().apply {
                    shader = BrushTextureCache.getPaperGrainShader()
                    alpha = 185
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                }
                canvas.drawRect(layerL, layerT, layerR, layerB, grainPaint)
                canvas.restoreToCount(saveLayerId)
            }

            VlmPenStyle.HIGHLIGHTER, VlmPenStyle.MARKER -> {
                // Draw entire stroke at alpha = 1.0 onto temporary scratch layer, composite ONCE
                // at translucent alpha so overlapping curves NEVER form dark rings!
                val isHL = effectiveStyle == VlmPenStyle.HIGHLIGHTER
                val targetAlpha = if (isHL) {
                    (if (isDarkPaper) 0.34f else 0.35f) * alphaMul
                } else {
                    0.82f * alphaMul
                }
                val pad = stroke.strokeWidth * 2.2f + 16f
                val b = computeStrokeBounds(stroke, pad = pad)
                val localL = (b.left * sx)
                val localT = (b.top * sy)
                val localW = ((b.width() * sx).toInt() + 8).coerceIn(16, 1800)
                val localH = ((b.height() * sy).toInt() + 8).coerceIn(16, 1800)

                val (scratchBmp, scratchC) = BrushTextureCache.acquireScratchCanvas(localW, localH)
                scratchC.save()
                scratchC.translate(-localL + 4f, -localT + 4f)
                sharedStrokePaint.color = baseArgb or (0xFF shl 24)
                sharedStrokePaint.alpha = 255 // FULL opacity on scratch layer!
                sharedStrokePaint.strokeWidth = baseW * (if (isHL) 1.08f else 1.18f)
                sharedStrokePaint.strokeCap = Paint.Cap.SQUARE
                sharedStrokePaint.strokeJoin = Paint.Join.ROUND
                sharedStrokePaint.pathEffect = null
                sharedStrokePaint.xfermode = null
                scratchC.drawPath(buildSmoothAndroidPath(pts, sx, sy), sharedStrokePaint)
                scratchC.restore()

                val compositePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (targetAlpha * 255f).toInt().coerceIn(8, 255)
                }
                canvas.drawBitmap(
                    scratchBmp,
                    android.graphics.Rect(0, 0, localW, localH),
                    RectF(localL - 4f, localT - 4f, localL - 4f + localW, localT - 4f + localH),
                    compositePaint
                )
            }

            VlmPenStyle.MAGIC -> {
                val path = buildSmoothAndroidPath(pts, sx, sy)
                sharedStrokePaint.pathEffect = null
                sharedStrokePaint.xfermode = null
                sharedStrokePaint.strokeCap = Paint.Cap.ROUND
                sharedStrokePaint.strokeJoin = Paint.Join.ROUND

                sharedStrokePaint.color = baseArgb
                sharedStrokePaint.alpha = (62 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = baseW * 2.35f
                canvas.drawPath(path, sharedStrokePaint)

                sharedStrokePaint.alpha = (142 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = baseW * 1.45f
                canvas.drawPath(path, sharedStrokePaint)

                sharedStrokePaint.color = AndroidColor.WHITE
                sharedStrokePaint.alpha = (238 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = max(1.4f, baseW * 0.42f)
                canvas.drawPath(path, sharedStrokePaint)
            }

            VlmPenStyle.DASHED -> {
                sharedStrokePaint.color = baseArgb
                sharedStrokePaint.alpha = (255 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = baseW
                sharedStrokePaint.strokeCap = Paint.Cap.ROUND
                sharedStrokePaint.strokeJoin = Paint.Join.ROUND
                sharedStrokePaint.pathEffect = DashPathEffect(floatArrayOf(baseW * 2.5f, baseW * 1.7f), 0f)
                sharedStrokePaint.xfermode = null
                canvas.drawPath(buildSmoothAndroidPath(pts, sx, sy), sharedStrokePaint)
                sharedStrokePaint.pathEffect = null
            }

            VlmPenStyle.DOTTED -> {
                sharedStrokePaint.color = baseArgb
                sharedStrokePaint.alpha = (255 * alphaMul).toInt().coerceIn(1, 255)
                sharedStrokePaint.strokeWidth = baseW
                sharedStrokePaint.strokeCap = Paint.Cap.ROUND
                sharedStrokePaint.strokeJoin = Paint.Join.ROUND
                sharedStrokePaint.pathEffect = DashPathEffect(floatArrayOf(0.2f, baseW * 2.0f), 0f)
                sharedStrokePaint.xfermode = null
                canvas.drawPath(buildSmoothAndroidPath(pts, sx, sy), sharedStrokePaint)
                sharedStrokePaint.pathEffect = null
            }
        }

        if (isSelected) {
            sharedStrokePaint.color = AccentSagePrimary.toArgb()
            sharedStrokePaint.alpha = 128
            sharedStrokePaint.strokeWidth = baseW + 7f * sx
            sharedStrokePaint.strokeCap = Paint.Cap.ROUND
            sharedStrokePaint.pathEffect = null
            canvas.drawPath(buildSmoothAndroidPath(pts, sx, sy), sharedStrokePaint)
        }

        if (stroke.audioRefId != null) {
            val start = pts.first()
            sharedFillPaint.color = AccentTerracottaPrimary.toArgb()
            sharedFillPaint.alpha = (230 * alphaMul).toInt().coerceIn(1, 255)
            sharedFillPaint.shader = null
            canvas.drawCircle(start.x * sx, start.y * sy, (3.8f * sx).coerceAtLeast(3f), sharedFillPaint)
        }
    } finally {
        if (savedCount >= 0) canvas.restoreToCount(savedCount)
    }
}

/** Compose DrawScope convenience wrapper delegating to the unified native Canvas renderer. */
fun DrawScope.drawRealisticStroke(
    stroke: VlmStroke,
    sx: Float,
    sy: Float,
    layerOpacity: Float = 1f,
    isSelected: Boolean = false,
    isDarkPaper: Boolean = false,
    isActivePlaybackMatch: Boolean = false
) {
    drawIntoCanvas { canvas ->
        drawStrokeToAndroidCanvas(
            canvas = canvas.nativeCanvas,
            stroke = stroke,
            sx = sx,
            sy = sy,
            layerOpacity = layerOpacity,
            isSelected = isSelected,
            isDarkPaper = isDarkPaper,
            isActivePlaybackMatch = isActivePlaybackMatch
        )
    }
}

/** Computes padded bounding rect of a stroke in page coordinates (used by 6-zone culling & Lasso). */
fun computeStrokeBounds(stroke: VlmStroke, pad: Float? = null): RectF {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var maxY = Float.MIN_VALUE
    val pts = stroke.points
    if (pts.isEmpty()) return RectF(0f, 0f, 0f, 0f)
    for (i in pts.indices) {
        val p = pts[i]
        if (p.x < minX) minX = p.x
        if (p.y < minY) minY = p.y
        if (p.x > maxX) maxX = p.x
        if (p.y > maxY) maxY = p.y
    }
    val margin = pad ?: (stroke.strokeWidth * when {
        stroke.isHighlighter || stroke.penStyle == VlmPenStyle.HIGHLIGHTER -> 1.8f
        stroke.penStyle == VlmPenStyle.MAGIC -> 2.8f
        stroke.penStyle == VlmPenStyle.CALLIGRAPHY -> 2.2f
        else -> 1.5f
    } + 8f)
    return RectF(minX - margin, minY - margin, maxX + margin, maxY + margin)
}

/**
 * Noteshelf-style pixel-accurate template renderer supporting custom column/row counts,
 * independent X/Y spacing, line thickness, dot radius, individual margins, header zone,
 * line style (solid/dashed/dotted), and major accent intervals.
 */
fun DrawScope.drawPageTemplateStyled(
    page: VlmPageJson,
    sx: Float,
    sy: Float
) {
    val paperColor = parseHexColorSafe(page.paperColorHex, Color(0xFFFAF8F3))
    drawRect(color = paperColor, size = size)

    val isDarkSheet = (paperColor.red * 0.299f + paperColor.green * 0.587f + paperColor.blue * 0.114f) < 0.45f
    drawRect(
        color = if (isDarkSheet) Color.White.copy(alpha = 0.02f) else Color(0xFF6B5A3E).copy(alpha = 0.016f),
        size = size
    )

    val cfg = page.templateConfig ?: VlmTemplateConfig(
        spacingX = page.templateSpacing,
        spacingY = page.templateSpacing
    )
    val defaultLine = if (isDarkSheet) Color(0xFF47505E) else Color(0xFFD6D0C4)
    val baseLine = parseHexColorSafe(page.lineColorHex, defaultLine)
    val lineColor = baseLine.copy(alpha = page.lineOpacity.coerceIn(0.1f, 1f))
    val dotColor = baseLine.copy(alpha = (page.lineOpacity * 1.12f).coerceIn(0.18f, 1f))
    val accentLine = parseHexColorSafe(cfg.accentColorHex, AccentSagePrimary).copy(alpha = (page.lineOpacity * 1.1f).coerceIn(0.25f, 1f))
    val marginColor = parseHexColorSafe(page.marginColorHex, AccentTerracottaPrimary).copy(alpha = 0.40f)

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
    val strokePx = (cfg.strokeThicknessPx * sx).coerceIn(0.6f, 6f)
    val pathEff = when (cfg.lineStyle) {
        VlmLineStyle.SOLID -> null
        VlmLineStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(strokePx * 6f, strokePx * 4f))
        VlmLineStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(0.2f, strokePx * 4.5f))
    }

    if (cfg.headerHeight > 12f && page.template != PageTemplate.BLANK) {
        drawLine(
            color = accentLine.copy(alpha = 0.55f),
            start = Offset(marginL * sx, (topY - 8f) * sy),
            end = Offset(marginR * sx, (topY - 8f) * sy),
            strokeWidth = (strokePx * 1.4f).coerceAtLeast(1.2f)
        )
    }

    fun drawHorizontal(y: Float, idx: Int, startX: Float = marginL, endX: Float = marginR) {
        val isAccent = cfg.accentEveryN > 0 && idx > 0 && idx % cfg.accentEveryN == 0
        drawLine(
            color = if (isAccent) accentLine else lineColor,
            start = Offset(startX * sx, y * sy),
            end = Offset(endX * sx, y * sy),
            strokeWidth = if (isAccent) strokePx * 1.55f else strokePx,
            pathEffect = pathEff
        )
    }

    fun drawVertical(x: Float, idx: Int, startY: Float = topY, endY: Float = bottomY) {
        val isAccent = cfg.accentEveryN > 0 && idx > 0 && idx % cfg.accentEveryN == 0
        drawLine(
            color = if (isAccent) accentLine else lineColor.copy(alpha = lineColor.alpha * 0.85f),
            start = Offset(x * sx, startY * sy),
            end = Offset(x * sx, endY * sy),
            strokeWidth = if (isAccent) strokePx * 1.55f else strokePx * 0.9f,
            pathEffect = pathEff
        )
    }

    when (page.template) {
        PageTemplate.BLANK -> Unit
        PageTemplate.RULED -> {
            val startX = if (page.showMargin) marginL + pageW * 0.052f else marginL
            var y = topY; var idx = 0
            while (y <= bottomY + 0.5f && idx < 220) {
                drawHorizontal(y, idx, startX, marginR)
                y += stepY; idx++
            }
            if (page.showMargin) {
                val mx = marginL + pageW * 0.052f
                drawLine(marginColor, Offset(mx * sx, cfg.marginTop * 0.6f * sy), Offset(mx * sx, bottomY * sy), strokePx * 1.35f)
            }
        }
        PageTemplate.NARROW_RULED -> {
            val narrow = (stepY * 0.64f).coerceAtLeast(10f)
            val startX = if (page.showMargin) marginL + pageW * 0.052f else marginL
            var y = topY; var idx = 0
            while (y <= bottomY + 0.5f && idx < 280) {
                drawHorizontal(y, idx, startX, marginR)
                y += narrow; idx++
            }
            if (page.showMargin) {
                val mx = marginL + pageW * 0.052f
                drawLine(marginColor, Offset(mx * sx, cfg.marginTop * 0.6f * sy), Offset(mx * sx, bottomY * sy), strokePx * 1.25f)
            }
        }
        PageTemplate.GRID -> {
            var x = marginL; var ix = 0
            while (x <= marginR + 0.5f && ix < 160) {
                drawVertical(x, ix); x += stepX; ix++
            }
            var y = topY; var iy = 0
            while (y <= bottomY + 0.5f && iy < 220) {
                drawHorizontal(y, iy); y += stepY; iy++
            }
        }
        PageTemplate.DOTTED -> {
            val r = (cfg.dotRadiusPx * sx).coerceIn(0.8f, 7f)
            var y = topY; var iy = 0
            while (y <= bottomY + 0.5f && iy < 200) {
                var x = marginL; var ix = 0
                while (x <= marginR + 0.5f && ix < 140) {
                    val isAccent = cfg.accentEveryN > 0 && ix % cfg.accentEveryN == 0 && iy % cfg.accentEveryN == 0
                    drawCircle(
                        color = if (isAccent) accentLine else dotColor,
                        radius = if (isAccent) r * 1.35f else r,
                        center = Offset(x * sx, y * sy)
                    )
                    x += stepX; ix++
                }
                y += stepY; iy++
            }
        }
        PageTemplate.CORNELL -> {
            val headerY = (topY + pageH * 0.05f).coerceAtMost(pageH * 0.25f)
            val cueX = marginL + usableW * 0.28f
            val summaryY = (bottomY - usableH * 0.16f).coerceAtLeast(headerY + 60f)
            val strong = lineColor.copy(alpha = (lineColor.alpha * 1.25f).coerceAtMost(1f))
            drawLine(strong, Offset(marginL * sx, headerY * sy), Offset(marginR * sx, headerY * sy), strokePx * 1.5f)
            drawLine(strong, Offset(cueX * sx, headerY * sy), Offset(cueX * sx, summaryY * sy), strokePx * 1.4f)
            drawLine(strong, Offset(marginL * sx, summaryY * sy), Offset(marginR * sx, summaryY * sy), strokePx * 1.5f)
            var y = headerY + stepY; var idx = 1
            while (y < summaryY - stepY * 0.25f && idx < 180) {
                drawHorizontal(y, idx, cueX + pageW * 0.02f, marginR)
                y += stepY; idx++
            }
            var syLine = summaryY + stepY; var sIdx = 1
            while (syLine <= bottomY && sIdx < 40) {
                drawHorizontal(syLine, sIdx, marginL, marginR)
                syLine += stepY; sIdx++
            }
        }
        PageTemplate.CHECKLIST -> {
            val boxSize = (stepY * 0.44f).coerceIn(10f, 32f)
            var y = topY + stepY; var idx = 1
            while (y <= bottomY && idx < 160) {
                drawRoundRect(
                    color = dotColor,
                    topLeft = Offset(marginL * sx, (y - boxSize * 0.85f) * sy),
                    size = Size(boxSize * sx, boxSize * sy),
                    cornerRadius = CornerRadius(4f * sx, 4f * sy),
                    style = Stroke(width = strokePx * 1.15f)
                )
                drawHorizontal(y, idx, marginL + boxSize + pageW * 0.02f, marginR)
                y += stepY * 1.14f; idx++
            }
        }
        PageTemplate.ISOMETRIC -> {
            val isoStep = stepX.coerceIn(18f, 120f)
            val slope = 0.57735f
            val isoColor = lineColor.copy(alpha = lineColor.alpha * 0.65f)
            var y = -pageW
            while (y < pageH + pageW) {
                drawLine(isoColor, Offset(marginL * sx, y * sy), Offset(marginR * sx, (y + usableW * slope) * sy), strokePx * 0.75f, pathEffect = pathEff)
                drawLine(isoColor, Offset(marginL * sx, y * sy), Offset(marginR * sx, (y - usableW * slope) * sy), strokePx * 0.75f, pathEffect = pathEff)
                y += isoStep
            }
            var x = marginL
            while (x <= marginR) {
                drawLine(isoColor.copy(alpha = isoColor.alpha * 0.55f), Offset(x * sx, topY * sy), Offset(x * sx, bottomY * sy), strokePx * 0.65f)
                x += isoStep * 0.866f
            }
        }
    }
}

/** Snaps a straight line endpoint magnetically to 0°, 45°, 90°, 135°, 180° when within ~5°. */
fun snapLineEndpointWithAngleHint(start: VlmStrokePoint, end: VlmStrokePoint): VlmStrokePoint {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx, dy)
    if (dist < 12f) return end
    val deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
    val snapTargets = floatArrayOf(-180f, -135f, -90f, -45f, 0f, 45f, 90f, 135f, 180f)
    val best = snapTargets.minByOrNull { abs(it - deg) } ?: return end
    return if (abs(best - deg) <= 5.0f) {
        val rad = Math.toRadians(best.toDouble())
        VlmStrokePoint(
            x = start.x + (cos(rad) * dist).toFloat(),
            y = start.y + (sin(rad) * dist).toFloat(),
            pressure = end.pressure
        )
    } else end
}

fun snapPointToRuler(point: Offset, ruler: RulerState, snapThreshold: Float = 38f): Offset {
    if (!ruler.visible) return point
    val rad = Math.toRadians(ruler.angleDeg.toDouble())
    val ux = cos(rad).toFloat()
    val uy = sin(rad).toFloat()
    val nx = -uy
    val ny = ux

    val halfLen = ruler.length / 2f
    val halfThick = ruler.thickness / 2f
    val rx = point.x - ruler.centerX
    val ry = point.y - ruler.centerY
    val along = rx * ux + ry * uy
    val perp = rx * nx + ry * ny

    if (along < -halfLen - 24f || along > halfLen + 24f) return point
    val targetEdge = if (abs(perp - halfThick) < abs(perp + halfThick)) halfThick else -halfThick
    return if (abs(perp - targetEdge) <= snapThreshold) {
        val clampedAlong = along.coerceIn(-halfLen, halfLen)
        Offset(
            x = ruler.centerX + ux * clampedAlong + nx * targetEdge,
            y = ruler.centerY + uy * clampedAlong + ny * targetEdge
        )
    } else point
}

private fun rdpSimplify(pts: List<VlmStrokePoint>, epsilon: Float): List<VlmStrokePoint> {
    if (pts.size < 3) return pts
    var maxDist = 0f
    var index = 0
    val start = pts.first()
    val end = pts.last()
    for (i in 1 until pts.lastIndex) {
        val d = distancePointToSegment(pts[i].x, pts[i].y, start.x, start.y, end.x, end.y)
        if (d > maxDist) {
            maxDist = d
            index = i
        }
    }
    return if (maxDist > epsilon) {
        val left = rdpSimplify(pts.subList(0, index + 1), epsilon)
        val right = rdpSimplify(pts.subList(index, pts.size), epsilon)
        left.dropLast(1) + right
    } else listOf(start, end)
}

private fun distancePointToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x2 - x1
    val dy = y2 - y1
    val lenSq = dx * dx + dy * dy
    if (lenSq < 1e-4f) return hypot(px - x1, py - y1)
    val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
}

fun recognizeShapePoints(raw: List<VlmStrokePoint>): List<VlmStrokePoint>? {
    if (raw.size < 4) return null
    val first = raw.first()
    val last = raw.last()
    val directDist = hypot(last.x - first.x, last.y - first.y)
    var pathLen = 0f
    var minX = Float.MAX_VALUE; var maxX = Float.MIN_VALUE
    var minY = Float.MAX_VALUE; var maxY = Float.MIN_VALUE
    for (i in raw.indices) {
        val p = raw[i]
        if (p.x < minX) minX = p.x; if (p.x > maxX) maxX = p.x
        if (p.y < minY) minY = p.y; if (p.y > maxY) maxY = p.y
        if (i > 0) pathLen += hypot(p.x - raw[i - 1].x, p.y - raw[i - 1].y)
    }
    if (pathLen < 30f) return null

    if (directDist / pathLen > 0.87f) {
        return listOf(first, snapLineEndpointWithAngleHint(first, last))
    }

    val boxW = (maxX - minX).coerceAtLeast(1f)
    val boxH = (maxY - minY).coerceAtLeast(1f)
    val maxDim = max(boxW, boxH)
    val cx = (minX + maxX) * 0.5f
    val cy = (minY + maxY) * 0.5f
    val rx = boxW * 0.5f
    val ry = boxH * 0.5f
    val isClosed = directDist < maxDim * 0.36f

    if (isClosed && maxDim > 38f) {
        val radii = raw.map { hypot((it.x - cx) / rx, (it.y - cy) / ry) }
        val avgR = radii.average().toFloat()
        val stdDev = sqrt(radii.map { (it - avgR) * (it - avgR) }.average()).toFloat()

        if (stdDev < 0.14f) {
            val count = 52
            val isCircle = abs(rx - ry) / max(rx, ry) < 0.22f
            val frx = if (isCircle) (rx + ry) * 0.5f else rx
            val fry = if (isCircle) (rx + ry) * 0.5f else ry
            return List(count + 1) { i ->
                val a = (2.0 * PI * i / count)
                VlmStrokePoint(cx + (cos(a) * frx).toFloat(), cy + (sin(a) * fry).toFloat(), 1f)
            }
        }

        val simplified = rdpSimplify(raw, epsilon = maxDim * 0.085f).let {
            if (it.size > 2 && hypot(it.first().x - it.last().x, it.first().y - it.last().y) < maxDim * 0.22f) it.dropLast(1) else it
        }

        if (simplified.size == 3) {
            return listOf(simplified[0], simplified[1], simplified[2], simplified[0])
        }

        if (simplified.size == 4) {
            val nearEdgeMid = simplified.count { p ->
                (abs(p.x - cx) < boxW * 0.24f && (abs(p.y - minY) < boxH * 0.22f || abs(p.y - maxY) < boxH * 0.22f)) ||
                    (abs(p.y - cy) < boxH * 0.24f && (abs(p.x - minX) < boxW * 0.22f || abs(p.x - maxX) < boxW * 0.22f))
            }
            return if (nearEdgeMid >= 3) {
                listOf(VlmStrokePoint(cx, minY), VlmStrokePoint(maxX, cy), VlmStrokePoint(cx, maxY), VlmStrokePoint(minX, cy), VlmStrokePoint(cx, minY))
            } else {
                listOf(VlmStrokePoint(minX, minY), VlmStrokePoint(maxX, minY), VlmStrokePoint(maxX, maxY), VlmStrokePoint(minX, maxY), VlmStrokePoint(minX, minY))
            }
        }

        if (simplified.size in 5..6) {
            val sides = simplified.size
            val r = (rx + ry) * 0.5f
            return List(sides + 1) { i ->
                val a = -PI / 2.0 + 2.0 * PI * i / sides
                VlmStrokePoint(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat(), 1f)
            }
        }

        val edgeThreshold = maxDim * 0.14f
        val onBoxRatio = raw.count { p ->
            abs(p.x - minX) < edgeThreshold || abs(p.x - maxX) < edgeThreshold ||
                abs(p.y - minY) < edgeThreshold || abs(p.y - maxY) < edgeThreshold
        }.toFloat() / raw.size
        if (onBoxRatio > 0.68f) {
            return listOf(VlmStrokePoint(minX, minY), VlmStrokePoint(maxX, minY), VlmStrokePoint(maxX, maxY), VlmStrokePoint(minX, maxY), VlmStrokePoint(minX, minY))
        }
    }
    return null
}

fun buildPresetShapePoints(shape: String, x0: Float, y0: Float, x1: Float, y1: Float): List<VlmStrokePoint> {
    val minX = min(x0, x1); val maxX = max(x0, x1)
    val minY = min(y0, y1); val maxY = max(y0, y1)
    val cx = (minX + maxX) * 0.5f; val cy = (minY + maxY) * 0.5f
    val rx = ((maxX - minX) * 0.5f).coerceAtLeast(10f)
    val ry = ((maxY - minY) * 0.5f).coerceAtLeast(10f)
    return when (shape) {
        "LINE" -> listOf(VlmStrokePoint(x0, y0), VlmStrokePoint(x1, y1))
        "ARROW" -> {
            val angle = atan2((y1 - y0).toDouble(), (x1 - x0).toDouble())
            val headLen = (hypot(x1 - x0, y1 - y0) * 0.22f).coerceIn(18f, 44f)
            val leftX = x1 - (headLen * cos(angle - 0.5)).toFloat()
            val leftY = y1 - (headLen * sin(angle - 0.5)).toFloat()
            val rightX = x1 - (headLen * cos(angle + 0.5)).toFloat()
            val rightY = y1 - (headLen * sin(angle + 0.5)).toFloat()
            listOf(VlmStrokePoint(x0, y0), VlmStrokePoint(x1, y1), VlmStrokePoint(leftX, leftY), VlmStrokePoint(x1, y1), VlmStrokePoint(rightX, rightY))
        }
        "RECT" -> listOf(VlmStrokePoint(minX, minY), VlmStrokePoint(maxX, minY), VlmStrokePoint(maxX, maxY), VlmStrokePoint(minX, maxY), VlmStrokePoint(minX, minY))
        "CIRCLE" -> List(53) { i ->
            val a = (2.0 * PI * i / 52)
            VlmStrokePoint(cx + (cos(a) * rx).toFloat(), cy + (sin(a) * ry).toFloat(), 1f)
        }
        "TRIANGLE" -> listOf(VlmStrokePoint(cx, minY), VlmStrokePoint(maxX, maxY), VlmStrokePoint(minX, maxY), VlmStrokePoint(cx, minY))
        "DIAMOND" -> listOf(VlmStrokePoint(cx, minY), VlmStrokePoint(maxX, cy), VlmStrokePoint(cx, maxY), VlmStrokePoint(minX, cy), VlmStrokePoint(cx, minY))
        else -> listOf(VlmStrokePoint(minX, minY), VlmStrokePoint(maxX, minY), VlmStrokePoint(maxX, maxY), VlmStrokePoint(minX, maxY), VlmStrokePoint(minX, minY))
    }
}

fun isPointInPolygon(x: Float, y: Float, poly: List<Offset>): Boolean {
    if (poly.size < 3) return false
    var inside = false
    var j = poly.lastIndex
    for (i in poly.indices) {
        val xi = poly[i].x; val yi = poly[i].y
        val xj = poly[j].x; val yj = poly[j].y
        val intersect = ((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / ((yj - yi) + 1e-6f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

fun strokeMatchesLasso(stroke: VlmStroke, poly: List<Offset>): Boolean {
    if (stroke.points.isEmpty() || poly.size < 3) return false
    // Bounding-box pre-filter for speed
    var pMinX = Float.MAX_VALUE; var pMaxX = Float.MIN_VALUE
    var pMinY = Float.MAX_VALUE; var pMaxY = Float.MIN_VALUE
    for (pt in poly) {
        if (pt.x < pMinX) pMinX = pt.x; if (pt.x > pMaxX) pMaxX = pt.x
        if (pt.y < pMinY) pMinY = pt.y; if (pt.y > pMaxY) pMaxY = pt.y
    }
    val sb = computeStrokeBounds(stroke, pad = 2f)
    if (sb.right < pMinX || sb.left > pMaxX || sb.bottom < pMinY || sb.top > pMaxY) return false

    val step = max(1, stroke.points.size / 36)
    var inside = 0; var tested = 0
    for (i in stroke.points.indices step step) {
        tested++
        if (isPointInPolygon(stroke.points[i].x, stroke.points[i].y, poly)) inside++
    }
    return tested > 0 && inside.toFloat() / tested >= 0.35f
}

fun strokeMatchesBox(stroke: VlmStroke, box: RectF): Boolean {
    if (stroke.points.isEmpty()) return false
    val sb = computeStrokeBounds(stroke, pad = 2f)
    return RectF.intersects(sb, box)
}

fun computeStrokesBounds(strokes: List<VlmStroke>): Rect? {
    if (strokes.isEmpty()) return null
    var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE; var maxY = Float.MIN_VALUE
    strokes.forEach { s ->
        s.points.forEach { p ->
            if (p.x < minX) minX = p.x; if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x; if (p.y > maxY) maxY = p.y
        }
    }
    return if (minX <= maxX && minY <= maxY) Rect(minX, minY, maxX, maxY) else null
}
