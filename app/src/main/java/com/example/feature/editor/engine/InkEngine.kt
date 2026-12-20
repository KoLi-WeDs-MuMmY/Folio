package com.example.feature.editor.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.core.graphics.toColorInt
import com.example.core.database.PageTemplate
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmStrokePoint
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class RulerState(
    val visible: Boolean = false,
    val centerX: Float = 500f,
    val centerY: Float = 600f,
    val angleDeg: Float = 0f,
    val length: Float = 560f,
    val thickness: Float = 76f
)

fun parseHexColorSafe(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return runCatching { Color(hex.toColorInt()) }.getOrElse { fallback }
}

/**
 * Renders the full paper background, subtle cotton grain texture, and ruling template
 * scaled precisely from page coordinates (pageW x pageH) to current DrawScope size.
 */
fun DrawScope.drawPageTemplateStyled(
    page: VlmPageJson,
    sx: Float,
    sy: Float
) {
    val paperColor = parseHexColorSafe(page.paperColorHex, Color(0xFFFAF8F3))
    drawRect(color = paperColor, size = size)

    // Subtle organic paper luminosity gradient so the sheet feels tactile, not flat plastic.
    val isDarkSheet = (paperColor.red * 0.299f + paperColor.green * 0.587f + paperColor.blue * 0.114f) < 0.45f
    drawRect(
        color = if (isDarkSheet) Color.White.copy(alpha = 0.02f) else Color(0xFF6B5A3E).copy(alpha = 0.018f),
        size = size
    )

    val defaultLine = if (isDarkSheet) Color(0xFF47505E) else Color(0xFFD6D0C4)
    val baseLine = parseHexColorSafe(page.lineColorHex, defaultLine)
    val lineColor = baseLine.copy(alpha = page.lineOpacity.coerceIn(0.1f, 1f))
    val dotColor = baseLine.copy(alpha = (page.lineOpacity * 1.1f).coerceIn(0.18f, 1f))
    val marginColor = parseHexColorSafe(page.marginColorHex, AccentTerracottaPrimary).copy(alpha = 0.34f)

    val pageW = page.width
    val pageH = page.height
    val marginX = pageW * 0.045f
    val rightX = pageW * 0.955f
    val topY = pageH * 0.055f
    val bottomY = pageH * 0.962f
    val step = page.templateSpacing.coerceIn(20f, 96f)

    fun ruledLines(fromX: Float, toX: Float, fromY: Float, toY: Float, stepY: Float, color: Color, widthPx: Float) {
        var y = fromY
        while (y < toY) {
            drawLine(
                color = color,
                start = Offset(fromX * sx, y * sy),
                end = Offset(toX * sx, y * sy),
                strokeWidth = widthPx
            )
            y += stepY
        }
    }

    val strokePx = (1.1f * sx).coerceIn(0.75f, 2.2f)
    when (page.template) {
        PageTemplate.BLANK -> Unit
        PageTemplate.RULED -> {
            val startX = if (page.showMargin) marginX + pageW * 0.052f else marginX
            ruledLines(startX, rightX, topY + step, bottomY, step, lineColor, strokePx)
            if (page.showMargin) {
                drawLine(
                    color = marginColor,
                    start = Offset(pageW * 0.097f * sx, pageH * 0.032f * sy),
                    end = Offset(pageW * 0.097f * sx, bottomY * sy),
                    strokeWidth = strokePx * 1.25f
                )
            }
        }
        PageTemplate.NARROW_RULED -> {
            val narrow = step * 0.64f
            val startX = if (page.showMargin) marginX + pageW * 0.052f else marginX
            ruledLines(startX, rightX, topY + narrow, bottomY, narrow, lineColor, strokePx * 0.9f)
            if (page.showMargin) {
                drawLine(
                    color = marginColor,
                    start = Offset(pageW * 0.097f * sx, pageH * 0.032f * sy),
                    end = Offset(pageW * 0.097f * sx, bottomY * sy),
                    strokeWidth = strokePx * 1.2f
                )
            }
        }
        PageTemplate.GRID -> {
            var x = marginX
            while (x <= rightX + 0.5f) {
                drawLine(
                    color = lineColor.copy(alpha = lineColor.alpha * 0.8f),
                    start = Offset(x * sx, topY * sy),
                    end = Offset(x * sx, bottomY * sy),
                    strokeWidth = strokePx * 0.8f
                )
                x += step
            }
            ruledLines(marginX, rightX, topY, bottomY, step, lineColor.copy(alpha = lineColor.alpha * 0.8f), strokePx * 0.8f)
        }
        PageTemplate.DOTTED -> {
            val r = (1.6f * sx).coerceIn(1.1f, 3.2f)
            var y = topY
            while (y < bottomY) {
                var x = marginX
                while (x < rightX) {
                    drawCircle(
                        color = dotColor,
                        radius = r,
                        center = Offset(x * sx, y * sy)
                    )
                    x += step
                }
                y += step
            }
        }
        PageTemplate.CORNELL -> {
            val headerY = pageH * 0.105f
            val cueX = pageW * 0.31f
            val summaryY = pageH * 0.81f
            val strong = lineColor.copy(alpha = (lineColor.alpha * 1.25f).coerceAtMost(1f))
            drawLine(strong, Offset(marginX * sx, headerY * sy), Offset(rightX * sx, headerY * sy), strokePx * 1.45f)
            drawLine(strong, Offset(cueX * sx, headerY * sy), Offset(cueX * sx, summaryY * sy), strokePx * 1.35f)
            drawLine(strong, Offset(marginX * sx, summaryY * sy), Offset(rightX * sx, summaryY * sy), strokePx * 1.45f)
            ruledLines(cueX + pageW * 0.02f, rightX, headerY + step, summaryY - step * 0.35f, step, lineColor, strokePx)
            ruledLines(marginX, rightX, summaryY + step, bottomY, step, lineColor, strokePx)
            val r = (1.5f * sx).coerceIn(1f, 2.8f)
            var cy = headerY + step
            while (cy < summaryY - step * 0.35f) {
                drawCircle(dotColor, r, Offset((marginX + pageW * 0.018f) * sx, cy * sy))
                cy += step
            }
        }
        PageTemplate.CHECKLIST -> {
            val boxSize = (step * 0.44f)
            var y = topY + step
            while (y < bottomY) {
                drawRoundRect(
                    color = dotColor,
                    topLeft = Offset(marginX * sx, (y - boxSize * 0.85f) * sy),
                    size = Size(boxSize * sx, boxSize * sy),
                    cornerRadius = CornerRadius(4f * sx, 4f * sy),
                    style = Stroke(width = strokePx * 1.15f)
                )
                drawLine(
                    color = lineColor,
                    start = Offset((marginX + boxSize + pageW * 0.02f) * sx, y * sy),
                    end = Offset(rightX * sx, y * sy),
                    strokeWidth = strokePx
                )
                y += step * 1.18f
            }
        }
        PageTemplate.ISOMETRIC -> {
            val isoStep = step * 1.1f
            val slope = 0.57735f // tan(30 deg)
            val isoColor = lineColor.copy(alpha = lineColor.alpha * 0.65f)
            var y = -pageW
            while (y < pageH + pageW) {
                drawLine(
                    color = isoColor,
                    start = Offset(0f, y * sy),
                    end = Offset(pageW * sx, (y + pageW * slope) * sy),
                    strokeWidth = strokePx * 0.75f
                )
                drawLine(
                    color = isoColor,
                    start = Offset(0f, y * sy),
                    end = Offset(pageW * sx, (y - pageW * slope) * sy),
                    strokeWidth = strokePx * 0.75f
                )
                y += isoStep
            }
            var x = marginX
            while (x < rightX) {
                drawLine(
                    color = isoColor.copy(alpha = isoColor.alpha * 0.55f),
                    start = Offset(x * sx, topY * sy),
                    end = Offset(x * sx, bottomY * sy),
                    strokeWidth = strokePx * 0.65f
                )
                x += isoStep * 0.866f
            }
        }
    }
}

/**
 * High-craft procedural ink renderer:
 * - Fountain: smooth velocity+pressure calligraphic nib ribbon with wet ink core
 * - Ballpoint: midpoint quadratic Bezier silky uniform ink flow
 * - Brush: dramatic tapered ribbon with painterly soft entry/exit
 * - Pencil: multi-pass graphite tooth texture & pressure shading
 * - Highlighter: chisel-tipped multiply blend sitting cleanly behind dark ink
 * - Marker: bold felt-tip dry-edge fiber stroke
 */
fun DrawScope.drawRealisticStroke(
    stroke: VlmStroke,
    sx: Float,
    sy: Float,
    layerOpacity: Float = 1f,
    isSelected: Boolean = false,
    isDarkPaper: Boolean = false,
    isActivePlaybackMatch: Boolean = false
) {
    val pts = stroke.points
    if (pts.isEmpty()) return

    val baseColor = parseHexColorSafe(stroke.colorHex, Color(0xFF1E2325))
    val effectiveStyle = if (stroke.isHighlighter) VlmPenStyle.HIGHLIGHTER else stroke.penStyle
    val finalColor = if (isActivePlaybackMatch) AccentSagePrimary else baseColor
    val alphaMul = layerOpacity.coerceIn(0.05f, 1f)
    val baseW = (stroke.strokeWidth * sx).coerceAtLeast(1.1f)

    if (pts.size == 1) {
        drawCircle(
            color = finalColor.copy(alpha = alphaMul * if (effectiveStyle == VlmPenStyle.HIGHLIGHTER) 0.35f else 1f),
            radius = (baseW * 0.55f).coerceAtLeast(1f),
            center = Offset(pts[0].x * sx, pts[0].y * sy)
        )
        return
    }

    fun buildSmoothPath(): Path = Path().apply {
        moveTo(pts[0].x * sx, pts[0].y * sy)
        if (pts.size == 2) {
            lineTo(pts[1].x * sx, pts[1].y * sy)
        } else {
            for (i in 1 until pts.size - 1) {
                val p0 = pts[i]
                val p1 = pts[i + 1]
                val midX = ((p0.x + p1.x) * 0.5f) * sx
                val midY = ((p0.y + p1.y) * 0.5f) * sy
                quadraticTo(p0.x * sx, p0.y * sy, midX, midY)
            }
            val last = pts.last()
            lineTo(last.x * sx, last.y * sy)
        }
    }

    when (effectiveStyle) {
        VlmPenStyle.FOUNTAIN -> {
            // Authentic calligraphic nib: 42° nib angle modulation + velocity thinning + tapered entry/exit
            val nibAngle = (42.0 * PI / 180.0)
            val nibCos = cos(nibAngle).toFloat()
            val nibSin = sin(nibAngle).toFloat()
            val count = pts.size
            for (i in 1 until count) {
                val p0 = pts[i - 1]
                val p1 = pts[i]
                val dx = (p1.x - p0.x)
                val dy = (p1.y - p0.y)
                val segLen = hypot(dx, dy).coerceAtLeast(0.01f)
                val dirX = dx / segLen
                val dirY = dy / segLen
                // Nib stroke is widest perpendicular to nib slit, sharpest parallel to nib slit.
                val nibProjection = abs(dirX * (-nibSin) + dirY * nibCos)
                val nibFactor = 0.62f + 0.68f * nibProjection
                val speedFactor = (1.18f - (segLen / 72f).coerceIn(0f, 0.58f))
                val tStart = (i.toFloat() / 3f).coerceIn(0.45f, 1f)
                val tEnd = ((count - i).toFloat() / 3f).coerceIn(0.42f, 1f)
                val taper = min(tStart, tEnd)
                val pressure = ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.45f, 1.38f)
                val segW = (baseW * nibFactor * speedFactor * pressure * taper).coerceAtLeast(0.9f)

                val x0 = p0.x * sx
                val y0 = p0.y * sy
                val x1 = p1.x * sx
                val y1 = p1.y * sy

                // Subtle wet-ink edge feather + saturated core
                drawLine(
                    color = finalColor.copy(alpha = 0.18f * alphaMul),
                    start = Offset(x0, y0),
                    end = Offset(x1, y1),
                    strokeWidth = segW * 1.18f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = finalColor.copy(alpha = 0.96f * alphaMul),
                    start = Offset(x0, y0),
                    end = Offset(x1, y1),
                    strokeWidth = segW,
                    cap = StrokeCap.Round
                )
            }
        }

        VlmPenStyle.BRUSH -> {
            val count = pts.size
            for (i in 1 until count) {
                val p0 = pts[i - 1]
                val p1 = pts[i]
                val segLen = hypot(p1.x - p0.x, p1.y - p0.y)
                val pressure = ((p0.pressure + p1.pressure) * 0.5f).coerceIn(0.3f, 1.65f)
                val velScale = (1.35f - (segLen / 55f).coerceIn(0f, 0.72f))
                val tStart = (i.toFloat() / 4f).coerceIn(0.25f, 1f)
                val tEnd = ((count - i).toFloat() / 5f).coerceIn(0.18f, 1f)
                val segW = (baseW * 1.85f * pressure * velScale * min(tStart, tEnd)).coerceAtLeast(0.9f)
                drawLine(
                    color = finalColor.copy(alpha = 0.94f * alphaMul),
                    start = Offset(p0.x * sx, p0.y * sy),
                    end = Offset(p1.x * sx, p1.y * sy),
                    strokeWidth = segW,
                    cap = StrokeCap.Round
                )
            }
        }

        VlmPenStyle.PENCIL -> {
            // Layered graphite paper-grain texture: soft smudge base + fibrous grain core + micro stipple
            val path = buildSmoothPath()
            drawPath(
                path = path,
                color = finalColor.copy(alpha = 0.14f * alphaMul),
                style = Stroke(width = baseW * 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = path,
                color = finalColor.copy(alpha = 0.42f * alphaMul),
                style = Stroke(
                    width = baseW * 0.95f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(baseW * 0.7f, baseW * 0.25f, baseW * 1.3f, baseW * 0.2f))
                )
            )
            // Deterministic paper-tooth stipple dots along stroke
            val seedHash = stroke.id.hashCode()
            for (i in pts.indices step 1) {
                val p = pts[i]
                val pr = p.pressure.coerceIn(0.35f, 1.4f)
                val jx = (((i * 37 + seedHash) and 0x1F) / 31f - 0.5f) * baseW * 0.85f
                val jy = (((i * 73 + seedHash) and 0x1F) / 31f - 0.5f) * baseW * 0.85f
                drawCircle(
                    color = finalColor.copy(alpha = (0.35f + 0.3f * pr) * alphaMul),
                    radius = (baseW * 0.26f * pr).coerceAtLeast(0.7f),
                    center = Offset(p.x * sx + jx, p.y * sy + jy)
                )
            }
        }

        VlmPenStyle.HIGHLIGHTER -> {
            drawPath(
                path = buildSmoothPath(),
                color = finalColor,
                style = Stroke(width = baseW * 1.05f, cap = StrokeCap.Square, join = StrokeJoin.Round),
                alpha = (if (isDarkPaper) 0.34f else 0.38f) * alphaMul,
                blendMode = if (isDarkPaper) BlendMode.SrcOver else BlendMode.Multiply
            )
        }

        VlmPenStyle.MARKER -> {
            val path = buildSmoothPath()
            // Broad felt-tip outer bleed + saturated inner core
            drawPath(
                path = path,
                color = finalColor.copy(alpha = 0.28f * alphaMul),
                style = Stroke(width = baseW * 1.55f, cap = StrokeCap.Square, join = StrokeJoin.Round)
            )
            drawPath(
                path = path,
                color = finalColor.copy(alpha = 0.86f * alphaMul),
                style = Stroke(width = baseW * 1.12f, cap = StrokeCap.Square, join = StrokeJoin.Round)
            )
        }

        VlmPenStyle.DASHED -> {
            drawPath(
                path = buildSmoothPath(),
                color = finalColor.copy(alpha = alphaMul),
                style = Stroke(
                    width = baseW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(baseW * 2.5f, baseW * 1.7f))
                )
            )
        }

        VlmPenStyle.DOTTED -> {
            drawPath(
                path = buildSmoothPath(),
                color = finalColor.copy(alpha = alphaMul),
                style = Stroke(
                    width = baseW,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, baseW * 2.0f))
                )
            )
        }

        VlmPenStyle.BALLPOINT -> {
            val path = buildSmoothPath()
            drawPath(
                path = path,
                color = finalColor.copy(alpha = 0.96f * alphaMul),
                style = Stroke(width = baseW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }

    if (isSelected) {
        drawPath(
            path = buildSmoothPath(),
            color = AccentSagePrimary.copy(alpha = 0.55f),
            style = Stroke(width = baseW + 6f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    if (stroke.audioRefId != null) {
        val start = pts.first()
        drawCircle(
            color = AccentTerracottaPrimary.copy(alpha = 0.85f * alphaMul),
            radius = (3.4f * sx).coerceAtLeast(3f),
            center = Offset(start.x * sx, start.y * sy)
        )
    }
}

/**
 * Snaps a stroke point onto the active ruler's straight writing edge when within snap radius.
 */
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
    } else {
        point
    }
}

/**
 * Recognizes common geometric shapes when the user holds briefly at the end of a stroke
 * or draws with the Shape tool. Returns null if the stroke looks like freehand writing.
 */
fun recognizeShapePoints(raw: List<VlmStrokePoint>): List<VlmStrokePoint>? {
    if (raw.size < 4) return null
    val first = raw.first()
    val last = raw.last()
    val directDist = hypot(last.x - first.x, last.y - first.y)
    var pathLen = 0f
    var minX = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var minY = Float.MAX_VALUE
    var maxY = Float.MIN_VALUE
    for (i in raw.indices) {
        val p = raw[i]
        if (p.x < minX) minX = p.x
        if (p.x > maxX) maxX = p.x
        if (p.y < minY) minY = p.y
        if (p.y > maxY) maxY = p.y
        if (i > 0) pathLen += hypot(p.x - raw[i - 1].x, p.y - raw[i - 1].y)
    }
    if (pathLen < 36f) return null

    // 1. Straight line check
    if (directDist / pathLen > 0.88f) {
        return listOf(first, last)
    }

    val boxW = (maxX - minX).coerceAtLeast(1f)
    val boxH = (maxY - minY).coerceAtLeast(1f)
    val cx = (minX + maxX) / 2f
    val cy = (minY + maxY) / 2f
    val rx = boxW / 2f
    val ry = boxH / 2f
    val closedDist = hypot(last.x - first.x, last.y - first.y)
    val isClosed = closedDist < max(boxW, boxH) * 0.34f

    if (isClosed && max(boxW, boxH) > 40f) {
        // Measure radial consistency to classify ellipse/circle vs rectangle/triangle
        val radii = raw.map { hypot((it.x - cx) / rx, (it.y - cy) / ry) }
        val avgR = radii.average().toFloat()
        val stdDev = sqrt(radii.map { (it - avgR) * (it - avgR) }.average()).toFloat()

        if (stdDev < 0.16f) {
            // Smooth circle / ellipse
            val count = 48
            val circular = abs(rx - ry) / max(rx, ry) < 0.2f
            val finalRx = if (circular) (rx + ry) / 2f else rx
            val finalRy = if (circular) (rx + ry) / 2f else ry
            return List(count + 1) { i ->
                val a = (2.0 * PI * i / count)
                VlmStrokePoint(
                    x = cx + (cos(a) * finalRx).toFloat(),
                    y = cy + (sin(a) * finalRy).toFloat(),
                    pressure = 1f
                )
            }
        }

        // Check if points hug bounding box edges -> Rectangle
        val edgeThreshold = max(boxW, boxH) * 0.14f
        val onBoxRatio = raw.count { p ->
            abs(p.x - minX) < edgeThreshold || abs(p.x - maxX) < edgeThreshold ||
                abs(p.y - minY) < edgeThreshold || abs(p.y - maxY) < edgeThreshold
        }.toFloat() / raw.size

        if (onBoxRatio > 0.72f) {
            return listOf(
                VlmStrokePoint(minX, minY),
                VlmStrokePoint(maxX, minY),
                VlmStrokePoint(maxX, maxY),
                VlmStrokePoint(minX, maxY),
                VlmStrokePoint(minX, minY)
            )
        }

        // Fallback closed shape -> Triangle pointing up
        return listOf(
            VlmStrokePoint(cx, minY),
            VlmStrokePoint(maxX, maxY),
            VlmStrokePoint(minX, maxY),
            VlmStrokePoint(cx, minY)
        )
    }

    return null
}

fun buildPresetShapePoints(shape: String, x0: Float, y0: Float, x1: Float, y1: Float): List<VlmStrokePoint> {
    val minX = min(x0, x1)
    val maxX = max(x0, x1)
    val minY = min(y0, y1)
    val maxY = max(y0, y1)
    val cx = (minX + maxX) / 2f
    val cy = (minY + maxY) / 2f
    val rx = ((maxX - minX) / 2f).coerceAtLeast(10f)
    val ry = ((maxY - minY) / 2f).coerceAtLeast(10f)
    return when (shape) {
        "LINE" -> listOf(VlmStrokePoint(x0, y0), VlmStrokePoint(x1, y1))
        "ARROW" -> {
            val angle = atan2((y1 - y0).toDouble(), (x1 - x0).toDouble())
            val headLen = (hypot(x1 - x0, y1 - y0) * 0.22f).coerceIn(18f, 44f)
            val leftX = x1 - (headLen * cos(angle - 0.5)).toFloat()
            val leftY = y1 - (headLen * sin(angle - 0.5)).toFloat()
            val rightX = x1 - (headLen * cos(angle + 0.5)).toFloat()
            val rightY = y1 - (headLen * sin(angle + 0.5)).toFloat()
            listOf(
                VlmStrokePoint(x0, y0),
                VlmStrokePoint(x1, y1),
                VlmStrokePoint(leftX, leftY),
                VlmStrokePoint(x1, y1),
                VlmStrokePoint(rightX, rightY)
            )
        }
        "RECT" -> listOf(
            VlmStrokePoint(minX, minY),
            VlmStrokePoint(maxX, minY),
            VlmStrokePoint(maxX, maxY),
            VlmStrokePoint(minX, maxY),
            VlmStrokePoint(minX, minY)
        )
        "TRIANGLE" -> listOf(
            VlmStrokePoint(cx, minY),
            VlmStrokePoint(maxX, maxY),
            VlmStrokePoint(minX, maxY),
            VlmStrokePoint(cx, minY)
        )
        else -> List(49) { i ->
            val a = 2.0 * PI * i / 48
            VlmStrokePoint(cx + (cos(a) * rx).toFloat(), cy + (sin(a) * ry).toFloat())
        }
    }
}

fun isPointInPolygon(x: Float, y: Float, polygon: List<VlmStrokePoint>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        val intersect = ((yi > y) != (yj > y)) &&
            (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { abs(it) > 0.0001f } ?: 0.0001f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

fun computeStrokesBounds(strokes: List<VlmStroke>): Rect? {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var maxY = Float.MIN_VALUE
    var found = false
    strokes.forEach { s ->
        s.points.forEach { p ->
            found = true
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
    }
    return if (found) Rect(minX, minY, maxX, maxY) else null
}
