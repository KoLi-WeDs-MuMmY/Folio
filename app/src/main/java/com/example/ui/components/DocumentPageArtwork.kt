package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily

enum class PreviewCoverStyle {
    HANDWRITTEN_SKETCH,
    FLOWCHART_DIAGRAM,
    LINED_NOTES,
    EDITORIAL_PDF,
    ROADMAP_DOC
}

/**
 * Renders crisp, recognizable first-page document previews (notes, flowcharts, lined paper,
 * editorial PDFs, and roadmaps) used in both large peeking folder sheets and 3:4 file cover cards.
 */
@Composable
fun DocumentPageArtwork(
    style: PreviewCoverStyle,
    headingText: String = "",
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val paperBg = when (style) {
        PreviewCoverStyle.LINED_NOTES -> Color(0xFFF6EFE2)
        PreviewCoverStyle.HANDWRITTEN_SKETCH -> Color(0xFFF5F4F0)
        PreviewCoverStyle.FLOWCHART_DIAGRAM -> Color(0xFFF1F4F7)
        PreviewCoverStyle.EDITORIAL_PDF -> Color(0xFFF8F6F1)
        PreviewCoverStyle.ROADMAP_DOC -> Color(0xFFF3F5F4)
    }

    val headerTextStyle = remember {
        TextStyle(
            fontFamily = EditorialSerifFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            color = Color(0xFF1F2428)
        )
    }
    val monoNoteStyle = remember {
        TextStyle(
            fontFamily = VellumMonoFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 7.5.sp,
            color = Color(0xFF3E474C)
        )
    }
    val sansNoteStyle = remember {
        TextStyle(
            fontFamily = VellumSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 8.sp,
            color = Color(0xFF2E3438)
        )
    }

    Box(modifier = modifier.background(paperBg)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val inkDark = Color(0xFF2B3137)
            val inkMuted = Color(0xFF7D8590)
            val sageInk = Color(0xFF4C6B5C)
            val slateInk = Color(0xFF4C6478)

            when (style) {
                PreviewCoverStyle.HANDWRITTEN_SKETCH -> {
                    // Top handwritten heading + underlined bar
                    val label = if (headingText.isNotBlank()) headingText.take(18) else "Sketch notes"
                    val measured = textMeasurer.measure(label, style = sansNoteStyle)
                    drawText(measured, topLeft = Offset(w * 0.10f, h * 0.08f))

                    // Ruled paragraph lines + wireframe box
                    for (i in 0..3) {
                        val y = h * (0.20f + i * 0.055f)
                        val lineW = if (i == 3) w * 0.34f else w * 0.48f
                        drawLine(
                            color = inkMuted.copy(alpha = 0.45f),
                            start = Offset(w * 0.10f, y),
                            end = Offset(w * 0.10f + lineW, y),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    // Hand-drawn ink squiggle / callout arrow
                    val arrow = Path().apply {
                        moveTo(w * 0.62f, h * 0.24f)
                        quadraticTo(w * 0.56f, h * 0.31f, w * 0.48f, h * 0.30f)
                    }
                    drawPath(arrow, color = sageInk, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))

                    // Bullet notes on right
                    val noteLines = listOf("• layout", "• ink layer", "• frosted")
                    noteLines.forEachIndexed { idx, txt ->
                        val m = textMeasurer.measure(txt, style = monoNoteStyle)
                        drawText(m, topLeft = Offset(w * 0.56f, h * (0.26f + idx * 0.08f)))
                    }

                    // Bottom wireframe sketch rectangles
                    drawRoundRect(
                        color = inkDark.copy(alpha = 0.28f),
                        topLeft = Offset(w * 0.10f, h * 0.48f),
                        size = Size(w * 0.36f, h * 0.22f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawLine(
                        color = inkMuted.copy(alpha = 0.35f),
                        start = Offset(w * 0.10f, h * 0.48f),
                        end = Offset(w * 0.46f, h * 0.70f),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawRoundRect(
                        color = sageInk.copy(alpha = 0.14f),
                        topLeft = Offset(w * 0.52f, h * 0.52f),
                        size = Size(w * 0.36f, h * 0.24f),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                    drawRoundRect(
                        color = sageInk.copy(alpha = 0.55f),
                        topLeft = Offset(w * 0.52f, h * 0.52f),
                        size = Size(w * 0.36f, h * 0.24f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    // Lower handwritten wave lines
                    val wave = Path().apply {
                        moveTo(w * 0.10f, h * 0.82f)
                        quadraticTo(w * 0.28f, h * 0.77f, w * 0.44f, h * 0.82f)
                        quadraticTo(w * 0.62f, h * 0.87f, w * 0.82f, h * 0.80f)
                    }
                    drawPath(wave, color = inkDark.copy(alpha = 0.45f), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
                }

                PreviewCoverStyle.FLOWCHART_DIAGRAM -> {
                    val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    // Top pill node
                    drawRoundRect(
                        color = slateInk.copy(alpha = 0.14f),
                        topLeft = Offset(w * 0.34f, h * 0.10f),
                        size = Size(w * 0.32f, h * 0.11f),
                        cornerRadius = CornerRadius(10.dp.toPx())
                    )
                    drawRoundRect(
                        color = inkDark,
                        topLeft = Offset(w * 0.34f, h * 0.10f),
                        size = Size(w * 0.32f, h * 0.11f),
                        cornerRadius = CornerRadius(10.dp.toPx()),
                        style = stroke
                    )
                    // Stem down to decision diamond
                    drawLine(inkDark, Offset(w * 0.50f, h * 0.21f), Offset(w * 0.50f, h * 0.30f), strokeWidth = 1.3.dp.toPx())
                    val diamond = Path().apply {
                        moveTo(w * 0.50f, h * 0.30f)
                        lineTo(w * 0.63f, h * 0.41f)
                        lineTo(w * 0.50f, h * 0.52f)
                        lineTo(w * 0.37f, h * 0.41f)
                        close()
                    }
                    drawPath(diamond, color = Color(0xFFE1E8EE))
                    drawPath(diamond, color = inkDark, style = stroke)

                    // Left & right branches
                    drawLine(inkDark, Offset(w * 0.37f, h * 0.41f), Offset(w * 0.22f, h * 0.41f), strokeWidth = 1.3.dp.toPx())
                    drawLine(inkDark, Offset(w * 0.22f, h * 0.41f), Offset(w * 0.22f, h * 0.55f), strokeWidth = 1.3.dp.toPx())
                    drawLine(inkDark, Offset(w * 0.63f, h * 0.41f), Offset(w * 0.78f, h * 0.41f), strokeWidth = 1.3.dp.toPx())
                    drawLine(inkDark, Offset(w * 0.78f, h * 0.41f), Offset(w * 0.78f, h * 0.55f), strokeWidth = 1.3.dp.toPx())

                    // Child rounded rectangles
                    drawRoundRect(
                        color = inkDark,
                        topLeft = Offset(w * 0.10f, h * 0.55f),
                        size = Size(w * 0.25f, h * 0.13f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                        style = stroke
                    )
                    drawRoundRect(
                        color = inkDark,
                        topLeft = Offset(w * 0.65f, h * 0.55f),
                        size = Size(w * 0.25f, h * 0.13f),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                        style = stroke
                    )
                    // Lower convergence nodes
                    drawLine(inkDark.copy(alpha = 0.7f), Offset(w * 0.50f, h * 0.52f), Offset(w * 0.50f, h * 0.74f), strokeWidth = 1.2.dp.toPx())
                    drawRoundRect(
                        color = sageInk.copy(alpha = 0.18f),
                        topLeft = Offset(w * 0.32f, h * 0.74f),
                        size = Size(w * 0.36f, h * 0.13f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRoundRect(
                        color = sageInk,
                        topLeft = Offset(w * 0.32f, h * 0.74f),
                        size = Size(w * 0.36f, h * 0.13f),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                        style = stroke
                    )
                }

                PreviewCoverStyle.LINED_NOTES -> {
                    // Classic warm ruled notebook paper with terracotta vertical margin
                    val marginX = w * 0.16f
                    drawLine(
                        color = Color(0xFFD17A6B).copy(alpha = 0.75f),
                        start = Offset(marginX, 0f),
                        end = Offset(marginX, h),
                        strokeWidth = 1.2.dp.toPx()
                    )
                    val rows = 11
                    for (i in 1..rows) {
                        val y = h * (i / (rows + 1f))
                        drawLine(
                            color = Color(0xFFD3C9B8),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 0.9.dp.toPx()
                        )
                    }
                    if (headingText.isNotBlank()) {
                        val title = textMeasurer.measure(headingText.take(18), style = headerTextStyle)
                        drawText(title, topLeft = Offset(marginX + 6.dp.toPx(), h * 0.08f))
                    }
                    // Subtle handwritten strokes aligned on rules
                    for (r in 3..7) {
                        val y = h * (r / (rows + 1f)) - 4.dp.toPx()
                        val endX = w * (if (r % 2 == 0) 0.78f else 0.64f)
                        drawLine(
                            color = inkDark.copy(alpha = 0.45f),
                            start = Offset(marginX + 8.dp.toPx(), y),
                            end = Offset(endX, y),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                PreviewCoverStyle.EDITORIAL_PDF -> {
                    // Editorial publication cover / annotated first page
                    drawRect(
                        color = sageInk,
                        topLeft = Offset(w * 0.10f, h * 0.10f),
                        size = Size(w * 0.22f, 3.dp.toPx())
                    )
                    val title = if (headingText.isNotBlank()) headingText.take(20) else "Editorial Guide"
                    val measuredTitle = textMeasurer.measure(title, style = headerTextStyle)
                    drawText(measuredTitle, topLeft = Offset(w * 0.10f, h * 0.15f))

                    // Two-column typographic layout lines
                    for (i in 0..5) {
                        val y = h * (0.31f + i * 0.055f)
                        drawLine(
                            color = inkDark.copy(alpha = 0.45f),
                            start = Offset(w * 0.10f, y),
                            end = Offset(w * 0.88f, y),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Highlighted sage callout block
                    drawRoundRect(
                        color = sageInk.copy(alpha = 0.13f),
                        topLeft = Offset(w * 0.10f, h * 0.67f),
                        size = Size(w * 0.80f, h * 0.19f),
                        cornerRadius = CornerRadius(6.dp.toPx())
                    )
                    drawRect(
                        color = sageInk,
                        topLeft = Offset(w * 0.10f, h * 0.67f),
                        size = Size(3.dp.toPx(), h * 0.19f)
                    )
                    for (i in 0..1) {
                        val y = h * (0.73f + i * 0.06f)
                        drawLine(
                            color = inkDark.copy(alpha = 0.50f),
                            start = Offset(w * 0.16f, y),
                            end = Offset(w * 0.78f, y),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                PreviewCoverStyle.ROADMAP_DOC -> {
                    // Accent header band + structured milestone timeline
                    drawRect(
                        color = Color(0xFF28343E),
                        topLeft = Offset.Zero,
                        size = Size(w, h * 0.24f)
                    )
                    val docTitle = if (headingText.isNotBlank()) headingText.take(18) else "Roadmap Brief"
                    val measured = textMeasurer.measure(
                        docTitle,
                        style = headerTextStyle.copy(color = Color(0xFFF2F0EB))
                    )
                    drawText(measured, topLeft = Offset(w * 0.10f, h * 0.08f))

                    // Milestone rows
                    for (m in 0..3) {
                        val y = h * (0.34f + m * 0.14f)
                        drawCircle(
                            color = if (m == 0) sageInk else slateInk,
                            radius = 3.5.dp.toPx(),
                            center = Offset(w * 0.13f, y)
                        )
                        drawLine(
                            color = inkDark.copy(alpha = 0.55f),
                            start = Offset(w * 0.21f, y - 2.dp.toPx()),
                            end = Offset(w * (0.68f + (m % 2) * 0.14f), y - 2.dp.toPx()),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = inkMuted.copy(alpha = 0.40f),
                            start = Offset(w * 0.21f, y + 4.dp.toPx()),
                            end = Offset(w * 0.56f, y + 4.dp.toPx()),
                            strokeWidth = 1.3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
