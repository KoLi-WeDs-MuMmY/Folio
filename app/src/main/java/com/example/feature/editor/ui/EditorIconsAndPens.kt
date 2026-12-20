package com.example.feature.editor.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VellumTheme

enum class IllustratedToolKind(val label: String) {
    FOUNTAIN("Fountain Pen"),
    BALLPOINT("Ballpoint Pen"),
    BRUSH("Brush Pen"),
    HIGHLIGHTER("Highlighter"),
    ERASER("Eraser"),
    PENCIL("Pencil"),
    MARKER("Marker")
}

/**
 * Freenotes-inspired vertical illustrated pen/eraser icon sitting inside the top tool rack.
 * Smoothly lifts upward with spring physics when selected and shows the active ink color band.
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
        targetValue = if (selected) (-5).dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pen_lift_${kind.name}"
    )

    val barrelDark = if (palette.isDark) Color(0xFF4B525E) else Color(0xFF5A6270)
    val barrelLight = if (palette.isDark) Color(0xFF6B7380) else Color(0xFF8C96A6)
    val metalColor = if (palette.isDark) Color(0xFFC8CFD8) else Color(0xFFB4BDC9)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(34.dp)
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.sageActive.copy(alpha = 0.22f) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, palette.sageActive.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = kind.label }
            .testTag(testTag),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(
            modifier = Modifier
                .width(20.dp)
                .height(38.dp)
                .offset(y = liftY)
        ) {
            val cx = size.width / 2f
            val w = size.width
            val h = size.height
            when (kind) {
                IllustratedToolKind.FOUNTAIN -> {
                    // Silver fountain nib with center slit & breather hole
                    val nib = Path().apply {
                        moveTo(cx, 1f)
                        lineTo(cx + w * 0.28f, h * 0.34f)
                        lineTo(cx + w * 0.22f, h * 0.44f)
                        lineTo(cx - w * 0.22f, h * 0.44f)
                        lineTo(cx - w * 0.28f, h * 0.34f)
                        close()
                    }
                    drawPath(nib, Brush.horizontalGradient(listOf(metalColor.copy(alpha = 0.85f), Color.White, metalColor)))
                    drawLine(Color(0xFF262A30), Offset(cx, 2f), Offset(cx, h * 0.27f), strokeWidth = 1.4f, cap = StrokeCap.Round)
                    drawCircle(inkColor, radius = 2.0f, center = Offset(cx, h * 0.27f))
                    // Ink collar + barrel
                    drawRoundRect(
                        color = inkColor,
                        topLeft = Offset(cx - w * 0.28f, h * 0.42f),
                        size = Size(w * 0.56f, h * 0.10f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(barrelDark, barrelLight, barrelDark)),
                        topLeft = Offset(cx - w * 0.30f, h * 0.50f),
                        size = Size(w * 0.60f, h * 0.52f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                IllustratedToolKind.BALLPOINT -> {
                    val tip = Path().apply {
                        moveTo(cx, 2f)
                        lineTo(cx + w * 0.28f, h * 0.34f)
                        lineTo(cx - w * 0.28f, h * 0.34f)
                        close()
                    }
                    drawPath(tip, metalColor)
                    drawCircle(inkColor, radius = 2.2f, center = Offset(cx, 2.5f))
                    drawRoundRect(
                        color = inkColor,
                        topLeft = Offset(cx - w * 0.28f, h * 0.34f),
                        size = Size(w * 0.56f, h * 0.16f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(barrelDark, barrelLight, barrelDark)),
                        topLeft = Offset(cx - w * 0.30f, h * 0.49f),
                        size = Size(w * 0.60f, h * 0.52f),
                        cornerRadius = CornerRadius(3f, 3f)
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
                        brush = Brush.horizontalGradient(listOf(metalColor.copy(alpha = 0.7f), Color.White, metalColor)),
                        topLeft = Offset(cx - w * 0.24f, h * 0.37f),
                        size = Size(w * 0.48f, h * 0.14f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF1F384A), Color(0xFF3E657E), Color(0xFF1F384A))),
                        topLeft = Offset(cx - w * 0.32f, h * 0.50f),
                        size = Size(w * 0.64f, h * 0.52f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                IllustratedToolKind.HIGHLIGHTER -> {
                    val chisel = Path().apply {
                        moveTo(cx - w * 0.24f, h * 0.14f)
                        lineTo(cx + w * 0.26f, 2f)
                        lineTo(cx + w * 0.26f, h * 0.34f)
                        lineTo(cx - w * 0.24f, h * 0.34f)
                        close()
                    }
                    drawPath(chisel, inkColor.copy(alpha = 0.90f))
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(barrelDark, barrelLight, barrelDark)),
                        topLeft = Offset(cx - w * 0.32f, h * 0.34f),
                        size = Size(w * 0.64f, h * 0.66f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = inkColor.copy(alpha = 0.85f),
                        topLeft = Offset(cx - w * 0.32f, h * 0.56f),
                        size = Size(w * 0.64f, h * 0.14f)
                    )
                }

                IllustratedToolKind.ERASER -> {
                    // Classic pink/coral soft tip + slate sleeve
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFFD68996), Color(0xFFF3BBC4), Color(0xFFD68996))),
                        topLeft = Offset(cx - w * 0.30f, 3f),
                        size = Size(w * 0.60f, h * 0.44f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF4B5563), Color(0xFF778291), Color(0xFF4B5563))),
                        topLeft = Offset(cx - w * 0.32f, h * 0.42f),
                        size = Size(w * 0.64f, h * 0.58f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }

                IllustratedToolKind.PENCIL -> {
                    val wood = Path().apply {
                        moveTo(cx, 1f)
                        lineTo(cx + w * 0.28f, h * 0.30f)
                        lineTo(cx - w * 0.28f, h * 0.30f)
                        close()
                    }
                    drawPath(wood, Color(0xFFE3C8A8))
                    val lead = Path().apply {
                        moveTo(cx, 1f)
                        lineTo(cx + w * 0.12f, h * 0.14f)
                        lineTo(cx - w * 0.12f, h * 0.14f)
                        close()
                    }
                    drawPath(lead, Color(0xFF2B303A))
                    // Hexagonal graphite body
                    drawRect(
                        color = Color(0xFF6B7280),
                        topLeft = Offset(cx - w * 0.28f, h * 0.30f),
                        size = Size(w * 0.18f, h * 0.70f)
                    )
                    drawRect(
                        color = Color(0xFF9CA3AF),
                        topLeft = Offset(cx - w * 0.10f, h * 0.30f),
                        size = Size(w * 0.20f, h * 0.70f)
                    )
                    drawRect(
                        color = Color(0xFF4B5563),
                        topLeft = Offset(cx + w * 0.10f, h * 0.30f),
                        size = Size(w * 0.18f, h * 0.70f)
                    )
                }

                IllustratedToolKind.MARKER -> {
                    drawRoundRect(
                        color = inkColor,
                        topLeft = Offset(cx - w * 0.20f, 3f),
                        size = Size(w * 0.40f, h * 0.28f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        color = Color(0xFF2E3440),
                        topLeft = Offset(cx - w * 0.34f, h * 0.28f),
                        size = Size(w * 0.68f, h * 0.14f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(inkColor.copy(alpha = 0.75f), inkColor, inkColor.copy(alpha = 0.75f))),
                        topLeft = Offset(cx - w * 0.36f, h * 0.42f),
                        size = Size(w * 0.72f, h * 0.58f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }
        }
    }
}

/**
 * Tiny dot showing a stroke width preset with active selection halo.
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
            .background(if (selected) palette.sageActive.copy(alpha = 0.22f) else Color.Transparent)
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
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) palette.primaryInk else palette.secondaryInk)
        )
    }
}
