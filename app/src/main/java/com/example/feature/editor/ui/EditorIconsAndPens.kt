package com.example.feature.editor.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.delay

enum class IllustratedToolKind(val label: String, val shortcutHint: String) {
    FOUNTAIN("Fountain Pen", "F"),
    BALLPOINT("Ballpoint Pen", "B"),
    BRUSH("Brush Pen", "R"),
    PENCIL("Pencil", "P"),
    CALLIGRAPHY("Calligraphy", "C"),
    MAGIC("Magic Pen", "M"),
    HIGHLIGHTER("Highlighter", "H"),
    MARKER("Marker", "K"),
    ERASER("Eraser", "E")
}

/**
 * Snappy custom floating tooltip pill triggered on stylus/mouse hover or touch long-press.
 */
@Composable
fun FloatingToolTooltip(
    name: String,
    shortcut: String? = null,
    visible: Boolean
) {
    if (!visible) return
    val palette = VellumTheme.palette
    Popup(
        alignment = Alignment.TopCenter,
        offset = IntOffset(0, 54)
    ) {
        Surface(
            shape = RoundedCornerShape(9.dp),
            color = if (palette.isDark) Color(0xFF1A222E).copy(alpha = 0.96f) else Color(0xFF111827).copy(alpha = 0.94f),
            shadowElevation = 10.dp,
            modifier = Modifier.border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(9.dp)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = Color(0xFFF3F4F6)
                )
                if (!shortcut.isNullOrBlank()) {
                    Text(
                        text = shortcut,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 9.sp),
                        color = palette.sageActive,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

/**
 * Sharp geometric vector pen silhouette sitting inside the top tool rack with depth shadow,
 * active lifted highlight state, crisp metallic contours, and hover/long-press tooltip (Requirement #7).
 */
@OptIn(ExperimentalFoundationApi::class)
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
    var showTooltip by remember { mutableStateOf(false) }

    LaunchedEffect(showTooltip) {
        if (showTooltip) {
            delay(1800L)
            showTooltip = false
        }
    }

    val liftY by animateDpAsState(
        targetValue = if (selected) (-5).dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pen_lift_${kind.name}"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "pen_scale_${kind.name}"
    )

    val barrelDark = if (palette.isDark) Color(0xFF28303D) else Color(0xFF334155)
    val barrelMid = if (palette.isDark) Color(0xFF475569) else Color(0xFF64748B)
    val barrelSpec = if (palette.isDark) Color(0xFF94A3B8) else Color(0xFFCBD5E1)
    val outlineStroke = if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.28f)

    val podiumBrush = if (selected) {
        Brush.verticalGradient(
            listOf(
                palette.sageActive.copy(alpha = 0.36f),
                palette.sageActive.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.verticalGradient(
            if (palette.isDark) listOf(Color(0xFF1D2430).copy(alpha = 0.72f), Color(0xFF0F131A).copy(alpha = 0.45f))
            else listOf(Color.White.copy(alpha = 0.92f), Color(0xFFE7EDF5).copy(alpha = 0.65f))
        )
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(36.dp)
            .height(44.dp)
            .pointerInput(kind) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        when (ev.type) {
                            PointerEventType.Enter -> showTooltip = true
                            PointerEventType.Exit -> showTooltip = false
                            else -> Unit
                        }
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (selected) 8.dp else 2.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = if (selected) palette.sageActive.copy(alpha = 0.48f) else Color.Black.copy(alpha = 0.28f)
            )
            .clip(RoundedCornerShape(12.dp))
            .background(podiumBrush)
            .border(
                width = if (selected) 1.35.dp else 0.75.dp,
                color = if (selected) palette.sageActive.copy(alpha = 0.85f)
                else if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showTooltip = true }
            )
            .semantics { contentDescription = kind.label }
            .testTag(testTag),
        contentAlignment = Alignment.BottomCenter
    ) {
        FloatingToolTooltip(name = kind.label, shortcut = kind.shortcutHint, visible = showTooltip)

        Canvas(
            modifier = Modifier
                .width(22.dp)
                .height(38.dp)
                .offset(y = liftY)
        ) {
            val cx = size.width / 2f
            val w = size.width
            val h = size.height

            // Ground shadow pill
            drawOval(
                color = Color.Black.copy(alpha = if (selected) 0.34f else 0.18f),
                topLeft = Offset(cx - w * 0.34f, h * 0.91f),
                size = Size(w * 0.68f, 3.5f)
            )

            when (kind) {
                IllustratedToolKind.FOUNTAIN -> {
                    val nib = Path().apply {
                        moveTo(cx, 1.5f)
                        lineTo(cx + w * 0.26f, h * 0.32f)
                        lineTo(cx + w * 0.20f, h * 0.43f)
                        lineTo(cx - w * 0.20f, h * 0.43f)
                        lineTo(cx - w * 0.26f, h * 0.32f)
                        close()
                    }
                    drawPath(nib, Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color.White, Color(0xFFCBD5E1))))
                    drawPath(nib, outlineStroke, style = Stroke(width = 0.9f, join = StrokeJoin.Round))
                    drawLine(Color(0xFF0F172A), Offset(cx, 2f), Offset(cx, h * 0.26f), strokeWidth = 1.2f, cap = StrokeCap.Round)
                    drawCircle(inkColor, radius = 2.0f, center = Offset(cx, h * 0.26f))
                    drawRoundRect(inkColor, Offset(cx - w * 0.26f, h * 0.42f), Size(w * 0.52f, h * 0.10f), CornerRadius(1.5f, 1.5f))
                    val barrel = Path().apply {
                        moveTo(cx - w * 0.28f, h * 0.52f)
                        lineTo(cx + w * 0.28f, h * 0.52f)
                        lineTo(cx + w * 0.26f, h * 0.94f)
                        lineTo(cx - w * 0.26f, h * 0.94f)
                        close()
                    }
                    drawPath(barrel, Brush.horizontalGradient(listOf(barrelDark, barrelSpec, barrelMid, barrelDark)))
                    drawPath(barrel, outlineStroke, style = Stroke(width = 0.8f))
                }

                IllustratedToolKind.BALLPOINT -> {
                    val tip = Path().apply {
                        moveTo(cx, 2.5f)
                        lineTo(cx + w * 0.26f, h * 0.34f)
                        lineTo(cx - w * 0.26f, h * 0.34f)
                        close()
                    }
                    drawPath(tip, Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color.White, Color(0xFFCBD5E1))))
                    drawPath(tip, outlineStroke, style = Stroke(width = 0.8f, join = StrokeJoin.Round))
                    drawCircle(inkColor, radius = 2.2f, center = Offset(cx, 2.5f))
                    drawRoundRect(inkColor, Offset(cx - w * 0.26f, h * 0.34f), Size(w * 0.52f, h * 0.16f), CornerRadius(1.5f, 1.5f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelSpec, barrelMid, barrelDark)),
                        Offset(cx - w * 0.27f, h * 0.50f), Size(w * 0.54f, h * 0.45f), CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        outlineStroke, Offset(cx - w * 0.27f, h * 0.50f), Size(w * 0.54f, h * 0.45f), CornerRadius(3f, 3f), style = Stroke(0.8f)
                    )
                }

                IllustratedToolKind.BRUSH -> {
                    val bristle = Path().apply {
                        moveTo(cx, 1.5f)
                        lineTo(cx + w * 0.28f, h * 0.26f)
                        lineTo(cx + w * 0.18f, h * 0.39f)
                        lineTo(cx - w * 0.18f, h * 0.39f)
                        lineTo(cx - w * 0.28f, h * 0.26f)
                        close()
                    }
                    drawPath(bristle, inkColor)
                    drawPath(bristle, outlineStroke, style = Stroke(0.8f, join = StrokeJoin.Round))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color.White, Color(0xFF94A3B8))),
                        Offset(cx - w * 0.22f, h * 0.39f), Size(w * 0.44f, h * 0.12f), CornerRadius(1.5f, 1.5f)
                    )
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF172C3C), Color(0xFF3F7294), Color(0xFF172C3C))),
                        Offset(cx - w * 0.28f, h * 0.51f), Size(w * 0.56f, h * 0.44f), CornerRadius(3.5f, 3.5f)
                    )
                }

                IllustratedToolKind.PENCIL -> {
                    val wood = Path().apply {
                        moveTo(cx, 1.5f)
                        lineTo(cx + w * 0.26f, h * 0.29f)
                        lineTo(cx - w * 0.26f, h * 0.29f)
                        close()
                    }
                    drawPath(wood, Color(0xFFE7CCA9))
                    val lead = Path().apply {
                        moveTo(cx, 1.5f)
                        lineTo(cx + w * 0.11f, h * 0.13f)
                        lineTo(cx - w * 0.11f, h * 0.13f)
                        close()
                    }
                    drawPath(lead, Color(0xFF1E293B))
                    drawPath(wood, outlineStroke, style = Stroke(0.75f, join = StrokeJoin.Round))
                    // Sharp hexagonal facets
                    drawRect(Color(0xFF475569), Offset(cx - w * 0.26f, h * 0.29f), Size(w * 0.17f, h * 0.65f))
                    drawRect(Color(0xFFE2E8F0), Offset(cx - w * 0.09f, h * 0.29f), Size(w * 0.18f, h * 0.65f))
                    drawRect(Color(0xFF334155), Offset(cx + w * 0.09f, h * 0.29f), Size(w * 0.17f, h * 0.65f))
                    drawRect(outlineStroke, Offset(cx - w * 0.26f, h * 0.29f), Size(w * 0.52f, h * 0.65f), style = Stroke(0.7f))
                }

                IllustratedToolKind.CALLIGRAPHY -> {
                    val nib = Path().apply {
                        moveTo(cx - w * 0.26f, h * 0.11f)
                        lineTo(cx + w * 0.26f, 2f)
                        lineTo(cx + w * 0.26f, h * 0.36f)
                        lineTo(cx - w * 0.26f, h * 0.36f)
                        close()
                    }
                    drawPath(nib, Brush.horizontalGradient(listOf(Color(0xFFB48339), Color(0xFFFFEAB5), Color(0xFF9F6F28))))
                    drawPath(nib, outlineStroke, style = Stroke(0.85f, join = StrokeJoin.Round))
                    drawLine(Color(0xFF3B2C11), Offset(cx, h * 0.09f), Offset(cx, h * 0.28f), strokeWidth = 1.25f)
                    drawRoundRect(inkColor, Offset(cx - w * 0.27f, h * 0.36f), Size(w * 0.54f, h * 0.12f), CornerRadius(1.5f, 1.5f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF261C14), Color(0xFF5D4632), Color(0xFF261C14))),
                        Offset(cx - w * 0.28f, h * 0.48f), Size(w * 0.56f, h * 0.46f), CornerRadius(3.5f, 3.5f)
                    )
                }

                IllustratedToolKind.MAGIC -> {
                    drawCircle(inkColor.copy(alpha = 0.42f), radius = w * 0.34f, center = Offset(cx, h * 0.17f))
                    drawCircle(Color.White.copy(alpha = 0.95f), radius = w * 0.13f, center = Offset(cx, h * 0.17f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF312E81), Color(0xFF818CF8), Color(0xFF312E81))),
                        Offset(cx - w * 0.22f, h * 0.32f), Size(w * 0.44f, h * 0.62f), CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.22f, h * 0.32f), Size(w * 0.44f, h * 0.62f), CornerRadius(3.5f, 3.5f), style = Stroke(0.8f))
                    drawCircle(Color(0xFFFDE68A), radius = 1.7f, center = Offset(cx + w * 0.33f, h * 0.08f))
                    drawCircle(Color(0xFFA5F3FC), radius = 1.5f, center = Offset(cx - w * 0.33f, h * 0.22f))
                }

                IllustratedToolKind.HIGHLIGHTER -> {
                    val chisel = Path().apply {
                        moveTo(cx - w * 0.24f, h * 0.14f)
                        lineTo(cx + w * 0.26f, 2f)
                        lineTo(cx + w * 0.26f, h * 0.34f)
                        lineTo(cx - w * 0.24f, h * 0.34f)
                        close()
                    }
                    drawPath(chisel, inkColor.copy(alpha = 0.95f))
                    drawPath(chisel, outlineStroke, style = Stroke(0.8f, join = StrokeJoin.Round))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelSpec, barrelDark)),
                        Offset(cx - w * 0.30f, h * 0.34f), Size(w * 0.60f, h * 0.60f), CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(inkColor.copy(alpha = 0.9f), Offset(cx - w * 0.30f, h * 0.56f), Size(w * 0.60f, h * 0.14f))
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.30f, h * 0.34f), Size(w * 0.60f, h * 0.60f), CornerRadius(3.5f, 3.5f), style = Stroke(0.8f))
                }

                IllustratedToolKind.MARKER -> {
                    drawRoundRect(inkColor, Offset(cx - w * 0.18f, 3f), Size(w * 0.36f, h * 0.26f), CornerRadius(2.5f, 2.5f))
                    drawRoundRect(Color(0xFF1F2937), Offset(cx - w * 0.31f, h * 0.27f), Size(w * 0.62f, h * 0.13f), CornerRadius(1.5f, 1.5f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(inkColor.copy(alpha = 0.72f), inkColor, inkColor.copy(alpha = 0.72f))),
                        Offset(cx - w * 0.31f, h * 0.40f), Size(w * 0.62f, h * 0.54f), CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.31f, h * 0.40f), Size(w * 0.62f, h * 0.54f), CornerRadius(3.5f, 3.5f), style = Stroke(0.8f))
                }

                IllustratedToolKind.ERASER -> {
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFFD68996), Color(0xFFFAD1D8), Color(0xFFD68996))),
                        Offset(cx - w * 0.28f, 3f), Size(w * 0.56f, h * 0.42f), CornerRadius(4.5f, 4.5f)
                    )
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF94A3B8), Color(0xFF334155))),
                        Offset(cx - w * 0.30f, h * 0.41f), Size(w * 0.60f, h * 0.53f), CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.28f, 3f), Size(w * 0.56f, h * 0.90f), CornerRadius(4f, 4f), style = Stroke(0.8f))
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
