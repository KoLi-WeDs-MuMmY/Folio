package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VellumTheme
import com.example.ui.theme.liquidGlassSurface

/**
 * Detached 3D-lit floating rounded container with theme-differentiated depth:
 * - AMOLED: deep obsidian shadow, smoked vertical gradient, crisp top specular lip & subtle rim.
 * - Light: multi-layer ambient slate shadow, pure white top highlight bevel & bottom depth lip.
 * - Liquid Glass: chromatic iridescent frosted glass shell with larger morphic corners and aurora rim.
 */
@Composable
fun FloatingIslandSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shadowElevation: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = VellumTheme.palette
    if (palette.isLiquidGlass) {
        val liquidCorner = (cornerRadius + 10.dp).coerceAtMost(38.dp)
        Box(
            modifier = modifier.liquidGlassSurface(
                shape = RoundedCornerShape(liquidCorner),
                tintAlpha = 0.24f,
                borderAlpha = 0.46f,
                elevation = shadowElevation + 8.dp
            ),
            content = content
        )
        return
    }
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveElevation = if (palette.isDark) shadowElevation else (shadowElevation + 2.dp)

    Box(
        modifier = modifier
            .shadow(
                elevation = effectiveElevation,
                shape = shape,
                ambientColor = if (palette.isDark) {
                    Color.Black.copy(alpha = 0.94f)
                } else {
                    Color(0xFF0F172A).copy(alpha = 0.16f)
                },
                spotColor = if (palette.isDark) {
                    Color.Black.copy(alpha = 0.96f)
                } else {
                    Color(0xFF1E293B).copy(alpha = 0.22f)
                }
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (palette.isDark) {
                        listOf(
                            Color(0xFF161920),
                            palette.islandTop,
                            Color(0xFF0B0C10)
                        )
                    } else {
                        listOf(
                            Color(0xFFFFFFFF),
                            palette.islandTop,
                            Color(0xFFFAFBFD)
                        )
                    }
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = if (palette.isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.06f),
                            Color.White.copy(alpha = 0.02f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 1.0f),
                            Color(0xFFD5DCE6).copy(alpha = 0.65f),
                            Color(0xFFCBD5E1).copy(alpha = 0.92f)
                        )
                    }
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                val r = cornerRadius.toPx().coerceAtMost(size.width * 0.35f)
                val inset = 1.dp.toPx()

                // Inner subtle recessed 3D edge ring for tactile panel thickness
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = if (palette.isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.35f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.95f),
                                Color.Transparent,
                                Color(0xFF0F172A).copy(alpha = 0.05f)
                            )
                        }
                    ),
                    topLeft = Offset(inset, inset),
                    size = size.copy(
                        width = (size.width - inset * 2).coerceAtLeast(0f),
                        height = (size.height - inset * 2).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Top specular catch-light bar
                val topY = 1.25.dp.toPx()
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (palette.isDark) 0.24f else 0.96f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(r, topY),
                    end = Offset((size.width - r).coerceAtLeast(r), topY),
                    strokeWidth = 1.25.dp.toPx()
                )
            },
        content = content
    )
}
