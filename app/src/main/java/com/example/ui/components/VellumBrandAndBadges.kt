package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VellumTheme

/**
 * Custom Vellum V-Folio vector emblem: folded architectural V-folio with a muted accent bookmark tab.
 */
@Composable
fun VellumFolioLogo(
    size: Dp = 26.dp,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { this.contentDescription = contentDescription }
    ) {
        val w = this.size.width
        val h = this.size.height
        val radius = w * 0.22f

        drawRoundRect(
            color = palette.cardSurface,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(radius, radius)
        )
        drawRoundRect(
            color = palette.cardBorder,
            topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
            size = Size(w - 1.dp.toPx(), h - 1.dp.toPx()),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.1.dp.toPx())
        )

        val ribbonPath = Path().apply {
            moveTo(w * 0.62f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.46f)
            lineTo(w * 0.70f, h * 0.39f)
            lineTo(w * 0.62f, h * 0.46f)
            close()
        }
        drawPath(ribbonPath, color = palette.sageAccent)

        val vPath = Path().apply {
            moveTo(w * 0.24f, h * 0.27f)
            lineTo(w * 0.50f, h * 0.76f)
            lineTo(w * 0.76f, h * 0.27f)
        }
        drawPath(
            path = vPath,
            color = palette.primaryInk,
            style = Stroke(
                width = w * 0.115f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
