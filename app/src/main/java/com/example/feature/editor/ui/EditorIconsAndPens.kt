package com.example.feature.editor.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VellumTheme

enum class IllustratedToolKind(val label: String) {
    FOUNTAIN("Fountain Pen"),
    BALLPOINT("Ballpoint Pen"),
    BRUSH("Brush Pen"),
    PENCIL("Pencil"),
    CALLIGRAPHY("Calligraphy Pen"),
    MAGIC("Magic Fading Pen"),
    HIGHLIGHTER("Highlighter"),
    MARKER("Marker"),
    ERASER("Eraser")
}

/**
 * Expressive 3D/shadowed vertical pen icon sitting inside the top tool rack.
 * Includes soft cast shadow, layered bevel podium highlight, and spring lift animation.
 */
@Composable
fun IllustratedPenToolButton(
    kind: IllustratedToolKind,
    selected: Boolean,
    inkColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val liftY by animateDpAsState(
        targetValue = if (selected) (-6).dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pen_lift_${kind.name}"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "pen_scale_${kind.name}"
    )

    val barrelDark = if (palette.isDark) Color(0xFF3E4654) else Color(0xFF4B5563)
    val barrelLight = if (palette.isDark) Color(0xFF7B8596) else Color(0xFF94A3B8)
    val metalColor = if (palette.isDark) Color(0xFFD5DCE6) else Color(0xFFCBD5E1)
    val podiumBrush = if (selected) {
        Brush.verticalGradient(
            listOf(
                palette.sageActive.copy(alpha = 0.34f),
                palette.sageActive.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.verticalGradient(
            if (palette.isDark) listOf(Color(0xFF1F2632).copy(alpha = 0.55f), Color(0xFF10141B).copy(alpha = 0.35f))
            else listOf(Color.White.copy(alpha = 0.6f), Color(0xFFE7ECF4).copy(alpha = 0.4f))
        )
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(34.dp)
            .height(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (selected) 8.dp else 2.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = if (selected) palette.sageActive.copy(alpha = 0.5f) else Color.Black.copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(12.dp))
            .background(podiumBrush)
            .border(
                width = if (selected) 1.25.dp else 0.75.dp,
                color = if (selected) palette.sageActive.copy(alpha = 0.75f)
                else if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = kind.label }
            .testTag(testTag),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(38.dp)
                .offset(y = liftY)
        ) {
            val cx = size.width / 2f
            val w = size.width
            val h = size.height

            // Soft 3D cast ground shadow inside podium
            drawOval(
                color = Color.Black.copy(alpha = if (selected) 0.32f else 0.16f),
                topLeft = Offset(cx - w * 0.34f, h * 0.91f),
                size = Size(w * 0.68f, 4f)
            )

            when (kind) {
                IllustratedToolKind.FOUNTAIN -> {
                    val nib = Path().apply {
                        moveTo(cx, 1f)
                        lineTo(cx + w * 0.28f, h * 0.34f)
                        lineTo(cx + w * 0.22f, h * 0.44f)
                        lineTo(cx - w * 0.22f, h * 0.44f)
                        lineTo(cx - w * 0.28f, h * 0.34f)
                        close()
                    }
                    drawPath(nib, Brush.horizontalGradient(listOf(metalColor.copy(alpha = 0.8f), Color.White, metalColor)))
                    drawLine(Color(0xFF1F2329), Offset(cx, 2f), Offset(cx, h * 0.27f), strokeWidth = 1.4f, cap = StrokeCap.Round)
                    drawCircle(inkColor, radius = 2.1f, center = Offset(cx, h * 0.27f))
                    drawRoundRect(inkColor, Offset(cx - w * 0.28f, h * 0.42f), Size(w * 0.56f, h * 0.10f), CornerRadius(2f, 2f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelLight, barrelDark)),
                        Offset(cx - w * 0.30f, h * 0.50f), Size(w * 0.60f, h * 0.48f), CornerRadius(4f, 4f)
                    )
                }

                IllustratedToolKind.BALLPOINT -> {
                    val tip = Path().apply {
                        moveTo(cx, 2f)
                        lineTo(cx + w * 0.28f, h * 0.34f)
                        lineTo(cx - w * 0.28f, h * 0.34f)
                        close()
                    }
                    drawPath(tip, Brush.horizontalGradient(listOf(metalColor.copy(alpha = 0.78f), Color.White, metalColor)))
                    drawCircle(inkColor, radius = 2.3f, center = Offset(cx, 2.5f))
                    drawRoundRect(inkColor, Offset(cx - w * 0.28f, h * 0.34f), Size(w * 0.56f, h * 0.16f), CornerRadius(2f, 2f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelLight, barrelDark)),
                        Offset(cx - w * 0.30f, h * 0.49f), Size(w * 0.60f, h * 0.49f), CornerRadius(3.5f, 3.5f)
                    )
                }

                IllustratedToolKind.BRUSH -> {
                    val bristle = Path().apply {
                        moveTo(cx, 1f)
                        quadraticTo(cx + w * 0.34f, h * 0.24f, cx + w * 0.22f, h * 0.38f)
                        lineTo(cx - w * 0.22f, h * 0.38f)
                        quadraticTo(cx - w * 0.34f, h * 0.24f, cx, 1f)
                        close()
                    }
                    drawPath(bristle, inkColor)
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(metalColor.copy(alpha = 0.7f), Color.White, metalColor)),
                        Offset(cx - w * 0.24f, h * 0.37f), Size(w * 0.48f, h * 0.14f), CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF1F384A), Color(0xFF477391), Color(0xFF1F384A))),
                        Offset(cx - w * 0.31f, h * 0.50f), Size(w * 0.62f, h * 0.48f), CornerRadius(4f, 4f)
                    )
                }

                IllustratedToolKind.PENCIL -> {
                    val wood = Path().apply {
                        moveTo(cx, 1f)
                        lineTo(cx + w * 0.28f, h * 0.30f)
                        lineTo(cx - w * 0.28f, h * 0.30f)
                        close()
                    }
                    drawPath(wood, Color(0xFFE7CCA9))
                    val lead = Path().apply {
                        moveTo(cx, 1f)
                        lineTo(cx + w * 0.12f, h * 0.14f)
                        lineTo(cx - w * 0.12f, h * 0.14f)
                        close()
                    }
                    drawPath(lead, Color(0xFF2B303A))
                    drawRect(Color(0xFF6B7280), Offset(cx - w * 0.28f, h * 0.30f), Size(w * 0.18f, h * 0.68f))
                    drawRect(Color(0xFFCBD5E1), Offset(cx - w * 0.10f, h * 0.30f), Size(w * 0.20f, h * 0.68f))
                    drawRect(Color(0xFF4B5563), Offset(cx + w * 0.10f, h * 0.30f), Size(w * 0.18f, h * 0.68f))
                }

                IllustratedToolKind.CALLIGRAPHY -> {
                    // Broad angled chisel fountain nib + warm gold ferrule
                    val nib = Path().apply {
                        moveTo(cx - w * 0.26f, h * 0.10f)
                        lineTo(cx + w * 0.26f, 2f)
                        lineTo(cx + w * 0.26f, h * 0.36f)
                        lineTo(cx - w * 0.26f, h * 0.36f)
                        close()
                    }
                    drawPath(nib, Brush.horizontalGradient(listOf(Color(0xFFCC9F52), Color(0xFFFFE7B3), Color(0xFFB5863D))))
                    drawLine(Color(0xFF3E2F16), Offset(cx, h * 0.08f), Offset(cx, h * 0.28f), strokeWidth = 1.4f)
                    drawRoundRect(inkColor, Offset(cx - w * 0.28f, h * 0.36f), Size(w * 0.56f, h * 0.12f), CornerRadius(2f, 2f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF2E2218), Color(0xFF5D4632), Color(0xFF2E2218))),
                        Offset(cx - w * 0.31f, h * 0.48f), Size(w * 0.62f, h * 0.50f), CornerRadius(4f, 4f)
                    )
                }

                IllustratedToolKind.MAGIC -> {
                    // Luminous glowing neon wand tip
                    drawCircle(inkColor.copy(alpha = 0.36f), radius = w * 0.34f, center = Offset(cx, h * 0.18f))
                    drawCircle(Color.White.copy(alpha = 0.92f), radius = w * 0.14f, center = Offset(cx, h * 0.18f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF312E81), Color(0xFF818CF8), Color(0xFF312E81))),
                        Offset(cx - w * 0.24f, h * 0.34f), Size(w * 0.48f, h * 0.64f), CornerRadius(4f, 4f)
                    )
                    // Sparkles
                    drawCircle(Color(0xFFFDE68A), radius = 1.6f, center = Offset(cx + w * 0.34f, h * 0.08f))
                    drawCircle(Color(0xFFA5F3FC), radius = 1.4f, center = Offset(cx - w * 0.34f, h * 0.22f))
                }

                IllustratedToolKind.HIGHLIGHTER -> {
                    val chisel = Path().apply {
                        moveTo(cx - w * 0.24f, h * 0.14f)
                        lineTo(cx + w * 0.26f, 2f)
                        lineTo(cx + w * 0.26f, h * 0.34f)
                        lineTo(cx - w * 0.24f, h * 0.34f)
                        close()
                    }
                    drawPath(chisel, inkColor.copy(alpha = 0.92f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelLight, barrelDark)),
                        Offset(cx - w * 0.32f, h * 0.34f), Size(w * 0.64f, h * 0.64f), CornerRadius(4f, 4f)
                    )
                    drawRoundRect(inkColor.copy(alpha = 0.88f), Offset(cx - w * 0.32f, h * 0.56f), Size(w * 0.64f, h * 0.14f))
                }

                IllustratedToolKind.MARKER -> {
                    drawRoundRect(inkColor, Offset(cx - w * 0.20f, 3f), Size(w * 0.40f, h * 0.28f), CornerRadius(3f, 3f))
                    drawRoundRect(Color(0xFF2E3440), Offset(cx - w * 0.34f, h * 0.28f), Size(w * 0.68f, h * 0.14f), CornerRadius(2f, 2f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(inkColor.copy(alpha = 0.72f), inkColor, inkColor.copy(alpha = 0.72f))),
                        Offset(cx - w * 0.34f, h * 0.42f), Size(w * 0.68f, h * 0.56f), CornerRadius(4f, 4f)
                    )
                }

                IllustratedToolKind.ERASER -> {
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFFD68996), Color(0xFFF6C6CE), Color(0xFFD68996))),
                        Offset(cx - w * 0.30f, 3f), Size(w * 0.60f, h * 0.44f), CornerRadius(5f, 5f)
                    )
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF4B5563), Color(0xFF8390A1), Color(0xFF4B5563))),
                        Offset(cx - w * 0.32f, h * 0.42f), Size(w * 0.64f, h * 0.56f), CornerRadius(4f, 4f)
                    )
                }
            }
        }
    }
}

/**
 * Tiny dot showing a stroke width preset with expressive 3D shadow and active selection halo.
 */
@Composable
fun StrokeSizeDotButton(
    dotDiameterDp: Float,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = VellumTheme.palette
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(30.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) palette.sageActive.copy(alpha = 0.24f) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.2.dp, palette.sageActive, RoundedCornerShape(999.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(dotDiameterDp.dp)
                .shadow(if (selected) 3.dp else 1.dp, RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) palette.primaryInk else palette.secondaryInk)
        )
    }
}
