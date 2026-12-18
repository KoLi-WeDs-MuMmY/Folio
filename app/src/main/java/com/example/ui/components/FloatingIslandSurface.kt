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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VellumTheme

/**
 * Detached 3D-lit floating rounded container sitting above the pure #000000 AMOLED backdrop.
 * Features a subtle vertical gradient (#14161B -> #0B0C0F), 16.dp layered outer shadow,
 * top-weighted 1.dp specular bevel border, and subtle top inner rim highlight.
 */
@Composable
fun FloatingIslandSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    shadowElevation: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = VellumTheme.palette
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = palette.shadowColor,
                spotColor = palette.shadowColor
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.islandTop, palette.islandBottom)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(palette.specularTop, palette.specularBottom)
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                val r = cornerRadius.toPx().coerceAtMost(size.width * 0.35f)
                val y = 1.2.dp.toPx()
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.55f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(r, y),
                    end = Offset((size.width - r).coerceAtLeast(r), y),
                    strokeWidth = 1.dp.toPx()
                )
            },
        content = content
    )
}
