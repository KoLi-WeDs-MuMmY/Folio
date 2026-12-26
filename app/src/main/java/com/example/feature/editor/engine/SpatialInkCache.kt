package com.example.feature.editor.engine

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.runtime.mutableIntStateOf
import com.example.core.settings.LassoMode
import com.example.core.settings.TipShape
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmStrokePoint
import com.example.core.vlm.VlmTapeMask
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * 2 x 3 (6-Zone) spatial grid cache with offscreen bitmap tiles for dry ink layers.
 * - Divides every page into 6 zones:
 *     [0] [1]
 *     [2] [3]
 *     [4] [5]
 * - Caches static dry strokes per zone as ARGB_8888 bitmaps.
 * - On pointerup, incrementally draws ONLY the newly finished stroke onto the zone(s) it touches.
 * - During scrolling/zooming, blits ONLY visible zones (+ small margin).
 */
class PageZoneCache(
    val pageWidth: Float,
    val pageHeight: Float,
    private val renderScale: Float = 1.15f
) {
    companion object {
        const val COLS = 2
        const val ROWS = 3
        const val ZONE_COUNT = COLS * ROWS
    }

    private val zoneWPage = (pageWidth / COLS).coerceAtLeast(1f)
    private val zoneHPage = (pageHeight / ROWS).coerceAtLeast(1f)

    // High-DPI tile bitmap cap for razor-sharp tablet ink with zero upscaling blur
    private val tileW = (zoneWPage * renderScale.coerceAtLeast(2.2f)).toInt().coerceIn(512, 1360)
    private val tileH = (zoneHPage * renderScale.coerceAtLeast(2.2f)).toInt().coerceIn(512, 1280)
    private val sx = tileW / zoneWPage
    private val sy = tileH / zoneHPage

    private val bitmaps = arrayOfNulls<Bitmap>(ZONE_COUNT)
    private val canvases = arrayOfNulls<AndroidCanvas>(ZONE_COUNT)
    private val dirty = BooleanArray(ZONE_COUNT) { true }

    private var lastBakedStrokeCount = -1
    private var lastBakedStrokeHash = 0
    private var lastBakedSelectionHash = 0
    private var lastBakedPlaybackId: String? = null
    private var lastBakedDarkPaper = false

    fun zoneRectPage(zoneIndex: Int): RectF {
        val col = zoneIndex % COLS
        val row = zoneIndex / COLS
        val l = col * zoneWPage
        val t = row * zoneHPage
        return RectF(l, t, l + zoneWPage, t + zoneHPage)
    }

    fun intersectingZones(bounds: RectF): List<Int> {
        val c0 = floor((bounds.left / zoneWPage).toDouble()).toInt().coerceIn(0, COLS - 1)
        val c1 = floor((bounds.right / zoneWPage).toDouble()).toInt().coerceIn(0, COLS - 1)
        val r0 = floor((bounds.top / zoneHPage).toDouble()).toInt().coerceIn(0, ROWS - 1)
        val r1 = floor((bounds.bottom / zoneHPage).toDouble()).toInt().coerceIn(0, ROWS - 1)
        val out = ArrayList<Int>(ZONE_COUNT)
        for (r in r0..r1) {
            for (c in c0..c1) out.add(r * COLS + c)
        }
        return out
    }

    fun invalidateAll() {
        for (i in 0 until ZONE_COUNT) dirty[i] = true
    }

    fun invalidateZones(zones: Iterable<Int>) {
        zones.forEach { z ->
            if (z in 0 until ZONE_COUNT) dirty[z] = true
        }
    }

    /**
     * Incrementally draws ONLY the newly committed stroke onto the clean dry zone bitmap(s)
     * it intersects — avoids re-baking the entire page on pointerup!
     */
    fun appendStrokeIncremental(
        stroke: VlmStroke,
        page: VlmPageJson,
        isDarkPaper: Boolean
    ) {
        val layer = page.layers.firstOrNull { it.id == stroke.layerId }
        if (layer != null && !layer.visible) return
        val op = layer?.opacity ?: 1f
        val bounds = computeStrokeBounds(stroke)
        val zones = intersectingZones(bounds)
        for (z in zones) {
            val bmp = bitmaps[z]
            val c = canvases[z]
            if (bmp == null || bmp.isRecycled || c == null || dirty[z]) {
                // Will bake lazily on next visible draw
                dirty[z] = true
                continue
            }
            val zr = zoneRectPage(z)
            drawStrokeToAndroidCanvas(
                canvas = c,
                stroke = stroke,
                sx = sx,
                sy = sy,
                layerOpacity = op,
                isDarkPaper = isDarkPaper,
                offsetX = -zr.left * sx,
                offsetY = -zr.top * sy
            )
        }
        lastBakedStrokeCount = page.strokes.size
        lastBakedStrokeHash = computeQuickStrokeHash(page)
    }

    private fun computeQuickStrokeHash(page: VlmPageJson): Int {
        var h = page.strokes.size * 31
        h = h * 31 + page.layers.hashCode()
        val last = page.strokes.lastOrNull()
        if (last != null) {
            h = h * 31 + last.id.hashCode()
            h = h * 31 + last.colorHex.hashCode()
            h = h * 31 + last.points.size
        }
        val first = page.strokes.firstOrNull()
        if (first != null) {
            h = h * 31 + first.id.hashCode()
            h = h * 31 + first.colorHex.hashCode()
        }
        return h
    }

    private fun bakeZone(
        zoneIndex: Int,
        page: VlmPageJson,
        selectedIds: Set<String>,
        playingAudioId: String?,
        playbackPosMs: Long,
        isDarkPaper: Boolean
    ): Bitmap {
        var bmp = bitmaps[zoneIndex]
        if (bmp == null || bmp.isRecycled) {
            bmp = Bitmap.createBitmap(tileW, tileH, Bitmap.Config.ARGB_8888)
            bitmaps[zoneIndex] = bmp
            canvases[zoneIndex] = AndroidCanvas(bmp)
        }
        val c = canvases[zoneIndex]!!
        c.drawColor(AndroidColor.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val zr = zoneRectPage(zoneIndex)
        val layerMap = page.layers.associateBy { it.id }

        // Index only strokes intersecting this zone
        for (layer in page.layers) {
            if (!layer.visible) continue
            for (stroke in page.strokes) {
                if (stroke.layerId != layer.id) continue
                val sb = computeStrokeBounds(stroke)
                if (!RectF.intersects(sb, zr)) continue
                drawStrokeToAndroidCanvas(
                    canvas = c,
                    stroke = stroke,
                    sx = sx,
                    sy = sy,
                    layerOpacity = layer.opacity,
                    isSelected = stroke.id in selectedIds,
                    isDarkPaper = isDarkPaper,
                    isActivePlaybackMatch = playingAudioId != null &&
                        stroke.audioRefId == playingAudioId &&
                        (stroke.audioOffsetMs ?: 0L) <= playbackPosMs + 400L,
                    offsetX = -zr.left * sx,
                    offsetY = -zr.top * sy
                )
            }
        }
        for (stroke in page.strokes) {
            if (stroke.layerId in layerMap) continue
            val sb = computeStrokeBounds(stroke)
            if (!RectF.intersects(sb, zr)) continue
            drawStrokeToAndroidCanvas(
                canvas = c,
                stroke = stroke,
                sx = sx,
                sy = sy,
                isSelected = stroke.id in selectedIds,
                isDarkPaper = isDarkPaper,
                offsetX = -zr.left * sx,
                offsetY = -zr.top * sy
            )
        }
        dirty[zoneIndex] = false
        return bmp
    }

    /**
     * Hybrid crisp renderer:
     * - Draws razor-sharp direct vectors when stroke count <= 180 OR when zoomed/high-DPI
     *   so lifting the stylus NEVER causes instant blur or low-quality pixelation!
     * - Falls back to high-DPI (2.2x+ / up to 1360x1280 per zone) cached bitmaps for very dense pages.
     */
    fun drawVisibleZones(
        targetCanvas: AndroidCanvas,
        page: VlmPageJson,
        destWidthPx: Float,
        destHeightPx: Float,
        visiblePageRect: RectF?,
        selectedIds: Set<String>,
        playingAudioId: String?,
        playbackPosMs: Long,
        isDarkPaper: Boolean
    ) {
        val scaleX = destWidthPx / pageWidth.coerceAtLeast(1f)
        val scaleY = destHeightPx / pageHeight.coerceAtLeast(1f)

        // Direct vector path = 100% razor-sharp ink at all densities, zero bitmap blur!
        val useDirectVector = page.strokes.size <= 180 || scaleX >= 1.55f
        if (useDirectVector) {
            val layerMap = page.layers.associateBy { it.id }
            for (layer in page.layers) {
                if (!layer.visible) continue
                for (stroke in page.strokes) {
                    if (stroke.layerId != layer.id) continue
                    if (visiblePageRect != null && !RectF.intersects(computeStrokeBounds(stroke), visiblePageRect)) continue
                    drawStrokeToAndroidCanvas(
                        canvas = targetCanvas,
                        stroke = stroke,
                        sx = scaleX,
                        sy = scaleY,
                        layerOpacity = layer.opacity,
                        isSelected = stroke.id in selectedIds,
                        isDarkPaper = isDarkPaper,
                        isActivePlaybackMatch = playingAudioId != null &&
                            stroke.audioRefId == playingAudioId &&
                            (stroke.audioOffsetMs ?: 0L) <= playbackPosMs + 400L
                    )
                }
            }
            for (stroke in page.strokes) {
                if (stroke.layerId in layerMap) continue
                if (visiblePageRect != null && !RectF.intersects(computeStrokeBounds(stroke), visiblePageRect)) continue
                drawStrokeToAndroidCanvas(
                    canvas = targetCanvas,
                    stroke = stroke,
                    sx = scaleX,
                    sy = scaleY,
                    isSelected = stroke.id in selectedIds,
                    isDarkPaper = isDarkPaper
                )
            }
            return
        }

        val strokeHash = computeQuickStrokeHash(page)
        val selHash = selectedIds.hashCode()
        if (strokeHash != lastBakedStrokeHash ||
            page.strokes.size != lastBakedStrokeCount ||
            selHash != lastBakedSelectionHash ||
            playingAudioId != lastBakedPlaybackId ||
            isDarkPaper != lastBakedDarkPaper
        ) {
            if (page.strokes.size == lastBakedStrokeCount + 1 &&
                selHash == lastBakedSelectionHash &&
                playingAudioId == lastBakedPlaybackId &&
                isDarkPaper == lastBakedDarkPaper &&
                !dirty.any { it }
            ) {
                appendStrokeIncremental(page.strokes.last(), page, isDarkPaper)
                lastBakedStrokeHash = strokeHash
            } else {
                invalidateAll()
                lastBakedStrokeCount = page.strokes.size
                lastBakedStrokeHash = strokeHash
                lastBakedSelectionHash = selHash
                lastBakedPlaybackId = playingAudioId
                lastBakedDarkPaper = isDarkPaper
            }
        }

        val srcRect = Rect(0, 0, tileW, tileH)
        val blitPaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)

        for (z in 0 until ZONE_COUNT) {
            val zr = zoneRectPage(z)
            if (visiblePageRect != null && !RectF.intersects(zr, visiblePageRect)) {
                continue // 6-zone viewport culling!
            }
            val bmp = if (dirty[z] || bitmaps[z] == null || bitmaps[z]!!.isRecycled) {
                bakeZone(z, page, selectedIds, playingAudioId, playbackPosMs, isDarkPaper)
            } else {
                bitmaps[z]!!
            }
            val dst = RectF(zr.left * scaleX, zr.top * scaleY, zr.right * scaleX, zr.bottom * scaleY)
            targetCanvas.drawBitmap(bmp, srcRect, dst, blitPaint)
        }
    }

    fun release() {
        for (i in 0 until ZONE_COUNT) {
            bitmaps[i]?.recycle()
            bitmaps[i] = null
            canvases[i] = null
            dirty[i] = true
        }
    }
}

/**
 * Zero-recomposition mutable wet-ink overlay controller.
 * - Active draft stroke, velocity-predicted tip, lasso loop, tape draft, and Magic Pen fades
 *   live here instead of inside ViewModel StateFlow.
 * - Incrementing [drawVersion] invalidates ONLY the tiny live Canvas draw block — toolbars,
 *   cards, and dry zone layers NEVER recompose during pointerdown/pointermove!
 */
class LiveInkController {
    val drawVersion = mutableIntStateOf(0)

    var activePageIndex: Int = 0
    val draftPoints = ArrayList<VlmStrokePoint>(256)
    var predictedTip: VlmStrokePoint? = null
    var draftStyle: VlmPenStyle = VlmPenStyle.FOUNTAIN
    var draftColorHex: String = "#1E2325"
    var draftWidth: Float = 5.2f
    var draftOpacity: Float = 1f
    var draftNibAngleDeg: Float = 42f
    var draftTipShape: TipShape = TipShape.TAPERED
    var draftIsHighlighter: Boolean = false
    var isLineHoldMode: Boolean = false

    val lassoPoints = ArrayList<VlmStrokePoint>(128)
    var lassoMode: LassoMode = LassoMode.FREEDOM
    var tapeDraftRect: VlmTapeMask? = null

    val magicStrokes = ArrayList<MagicStrokeAnim>(16)

    // For on-demand frame clock (zero idle loops!)
    val hasActiveMagic: Boolean get() = magicStrokes.isNotEmpty()
    val hasDraft: Boolean get() = draftPoints.isNotEmpty() || lassoPoints.isNotEmpty() || tapeDraftRect != null

    fun notifyDraw() {
        drawVersion.intValue = drawVersion.intValue + 1
    }

    fun clearDraft() {
        draftPoints.clear()
        predictedTip = null
        isLineHoldMode = false
        lassoPoints.clear()
        tapeDraftRect = null
        notifyDraw()
    }

    fun pruneExpiredMagic(nowMs: Long): Boolean {
        if (magicStrokes.isEmpty()) return false
        val maxLife = MagicStrokeAnim.HOLD_MS + MagicStrokeAnim.FADE_MS
        val before = magicStrokes.size
        magicStrokes.removeAll { anim ->
            val end = anim.endedAtMs ?: return@removeAll false
            (nowMs - end) >= maxLife
        }
        return magicStrokes.size != before
    }
}
