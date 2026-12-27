package com.example.feature.editor.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.core.settings.ToolbarConfig
import com.example.core.settings.ToolbarToolId
import com.example.ui.components.FrostedFloatingDialog
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.delay

enum class IllustratedToolKind(val label: String, val shortcutHint: String) {
    FOUNTAIN("Fountain Pen", "F"),
    BALLPOINT("Ballpoint Pen", "B"),
    BRUSH("Chinese Brush", "B"),
    PENCIL("Textured Pencil", "P"),
    CALLIGRAPHY("Calligraphy", "C"),
    MAGIC("Magic Pen", "M"),
    HIGHLIGHTER("Highlighter", "H"),
    MARKER("Marker", "K"),
    DASHED("Dashed Pen", "D"),
    DOTTED("Dotted Pen", "."),
    ERASER("Eraser", "E")
}

/**
 * Anti-flicker floating tooltip pill triggered on stylus/mouse hover or long-press.
 * Generous vertical clearance prevents cursor exit oscillation while hovering.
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
        offset = IntOffset(0, 72)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (palette.isDark) Color(0xFF1A222E).copy(alpha = 0.96f) else Color(0xFF0F172A).copy(alpha = 0.94f),
            shadowElevation = 12.dp,
            modifier = Modifier.border(
                width = 0.8.dp,
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(10.dp)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                            .background(Color.White.copy(alpha = 0.12f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact Freenotes-style non-pen tool button with spring lift, circular active glow halo,
 * and anti-flicker delayed hover/long-press tooltip.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FreenotesCompactToolButton(
    label: String,
    shortcut: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    accentColor: Color = VellumTheme.palette.sageActive,
    content: @Composable () -> Unit
) {
    val palette = VellumTheme.palette
    var hovered by remember { mutableStateOf(false) }
    var showTooltip by remember { mutableStateOf(false) }

    LaunchedEffect(hovered) {
        if (hovered) {
            delay(160L)
            showTooltip = true
        } else {
            delay(110L)
            showTooltip = false
        }
    }

    val scale by animateFloatAsState(
        targetValue = when {
            hovered && palette.isLiquidGlass -> 1.24f
            selected && palette.isLiquidGlass -> 1.18f
            selected -> 1.08f
            hovered -> 1.12f
            else -> 1f
        },
        animationSpec = if (palette.isLiquidGlass) com.example.ui.theme.LiquidMotion.expandSpring else spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "compact_tool_scale_$label"
    )
    val liftY by animateDpAsState(
        targetValue = when {
            hovered && palette.isLiquidGlass -> (-6).dp
            selected && palette.isLiquidGlass -> (-4).dp
            hovered || selected -> (-3).dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
        label = "compact_tool_lift_$label"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .pointerInput(label) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        when (ev.type) {
                            PointerEventType.Enter -> hovered = true
                            PointerEventType.Exit -> hovered = false
                            else -> Unit
                        }
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = liftY.toPx()
            }
            .clip(CircleShape)
            .background(
                when {
                    selected -> accentColor.copy(alpha = if (palette.isDark) 0.28f else 0.20f)
                    hovered -> if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (selected) Modifier.border(1.2.dp, accentColor.copy(alpha = 0.85f), CircleShape)
                else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showTooltip = true }
            )
            .semantics { contentDescription = label }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        FloatingToolTooltip(name = label, shortcut = shortcut, visible = showTooltip)
        content()
    }
}

/**
 * Slimmer, crisp Freenotes-inspired geometric vector pen silhouette sitting inside the compact rack,
 * featuring soft circular active halo glow, tactile spring lift, and anti-flicker hover tooltip.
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
    var hovered by remember { mutableStateOf(false) }
    var showTooltip by remember { mutableStateOf(false) }

    LaunchedEffect(hovered) {
        if (hovered) {
            delay(170L)
            showTooltip = true
        } else {
            delay(120L)
            showTooltip = false
        }
    }

    val liftY by animateDpAsState(
        targetValue = when {
            hovered && palette.isLiquidGlass -> (-10).dp
            selected && palette.isLiquidGlass -> (-8).dp
            selected -> (-5).dp
            hovered -> (-4).dp
            else -> 2.dp
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pen_lift_${kind.name}"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            hovered && palette.isLiquidGlass -> 1.24f
            selected && palette.isLiquidGlass -> 1.18f
            selected -> 1.10f
            hovered -> 1.11f
            else -> 1f
        },
        animationSpec = if (palette.isLiquidGlass) com.example.ui.theme.LiquidMotion.expandSpring else spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "pen_scale_${kind.name}"
    )

    val barrelDark = if (palette.isDark) Color(0xFF28303D) else Color(0xFF334155)
    val barrelMid = if (palette.isDark) Color(0xFF475569) else Color(0xFF64748B)
    val barrelSpec = if (palette.isDark) Color(0xFF94A3B8) else Color(0xFFCBD5E1)
    val outlineStroke = if (palette.isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(32.dp)
            .height(40.dp)
            .pointerInput(kind) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        when (ev.type) {
                            PointerEventType.Enter -> hovered = true
                            PointerEventType.Exit -> hovered = false
                            else -> Unit
                        }
                    }
                }
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showTooltip = true }
            )
            .semantics { contentDescription = kind.label }
            .testTag(testTag),
        contentAlignment = Alignment.BottomCenter
    ) {
        FloatingToolTooltip(name = kind.label, shortcut = kind.shortcutHint, visible = showTooltip)

        // Soft circular Freenotes active halo glow behind the selected pen
        if (selected || hovered) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (selected) 31.dp else 27.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (selected) listOf(
                                Color(0xFF3B82F6).copy(alpha = if (palette.isDark) 0.48f else 0.28f),
                                Color(0xFF3B82F6).copy(alpha = if (palette.isDark) 0.16f else 0.08f)
                            ) else listOf(
                                if (palette.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f),
                                Color.Transparent
                            )
                        )
                    )
                    .then(
                        if (selected) Modifier.border(
                            1.1.dp,
                            Color(0xFF60A5FA).copy(alpha = if (palette.isDark) 0.72f else 0.55f),
                            CircleShape
                        ) else Modifier
                    )
            )
        }

        Canvas(
            modifier = Modifier
                .width(19.dp)
                .height(34.dp)
                .offset(y = liftY)
        ) {
            val cx = size.width / 2f
            val w = size.width
            val h = size.height

            drawOval(
                color = Color.Black.copy(alpha = if (selected) 0.34f else 0.16f),
                topLeft = Offset(cx - w * 0.34f, h * 0.91f),
                size = Size(w * 0.68f, 3f)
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
                    drawPath(nib, outlineStroke, style = Stroke(width = 0.85f, join = StrokeJoin.Round))
                    drawLine(Color(0xFF0F172A), Offset(cx, 2f), Offset(cx, h * 0.26f), strokeWidth = 1.15f, cap = StrokeCap.Round)
                    drawCircle(inkColor, radius = 1.8f, center = Offset(cx, h * 0.26f))
                    drawRoundRect(inkColor, Offset(cx - w * 0.26f, h * 0.42f), Size(w * 0.52f, h * 0.10f), CornerRadius(1.5f, 1.5f))
                    val barrel = Path().apply {
                        moveTo(cx - w * 0.28f, h * 0.52f)
                        lineTo(cx + w * 0.28f, h * 0.52f)
                        lineTo(cx + w * 0.26f, h * 0.94f)
                        lineTo(cx - w * 0.26f, h * 0.94f)
                        close()
                    }
                    drawPath(barrel, Brush.horizontalGradient(listOf(barrelDark, barrelSpec, barrelMid, barrelDark)))
                    drawPath(barrel, outlineStroke, style = Stroke(width = 0.75f))
                }

                IllustratedToolKind.BALLPOINT -> {
                    val tip = Path().apply {
                        moveTo(cx, 2.2f)
                        lineTo(cx + w * 0.26f, h * 0.34f)
                        lineTo(cx - w * 0.26f, h * 0.34f)
                        close()
                    }
                    drawPath(tip, Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color.White, Color(0xFFCBD5E1))))
                    drawPath(tip, outlineStroke, style = Stroke(width = 0.75f, join = StrokeJoin.Round))
                    drawCircle(inkColor, radius = 2.0f, center = Offset(cx, 2.2f))
                    drawRoundRect(inkColor, Offset(cx - w * 0.26f, h * 0.34f), Size(w * 0.52f, h * 0.16f), CornerRadius(1.5f, 1.5f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelSpec, barrelMid, barrelDark)),
                        Offset(cx - w * 0.27f, h * 0.50f), Size(w * 0.54f, h * 0.45f), CornerRadius(3f, 3f)
                    )
                    drawRoundRect(
                        outlineStroke, Offset(cx - w * 0.27f, h * 0.50f), Size(w * 0.54f, h * 0.45f), CornerRadius(3f, 3f), style = Stroke(0.75f)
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
                    drawPath(bristle, outlineStroke, style = Stroke(0.75f, join = StrokeJoin.Round))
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
                    drawPath(lead, inkColor)
                    drawPath(wood, outlineStroke, style = Stroke(0.7f, join = StrokeJoin.Round))
                    drawRect(Color(0xFF475569), Offset(cx - w * 0.26f, h * 0.29f), Size(w * 0.17f, h * 0.65f))
                    drawRect(Color(0xFFE2E8F0), Offset(cx - w * 0.09f, h * 0.29f), Size(w * 0.18f, h * 0.65f))
                    drawRect(Color(0xFF334155), Offset(cx + w * 0.09f, h * 0.29f), Size(w * 0.17f, h * 0.65f))
                    drawRect(outlineStroke, Offset(cx - w * 0.26f, h * 0.29f), Size(w * 0.52f, h * 0.65f), style = Stroke(0.65f))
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
                    drawPath(nib, outlineStroke, style = Stroke(0.8f, join = StrokeJoin.Round))
                    drawLine(Color(0xFF3B2C11), Offset(cx, h * 0.09f), Offset(cx, h * 0.28f), strokeWidth = 1.15f)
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
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.22f, h * 0.32f), Size(w * 0.44f, h * 0.62f), CornerRadius(3.5f, 3.5f), style = Stroke(0.75f))
                    drawCircle(Color(0xFFFDE68A), radius = 1.5f, center = Offset(cx + w * 0.33f, h * 0.08f))
                    drawCircle(Color(0xFFA5F3FC), radius = 1.3f, center = Offset(cx - w * 0.33f, h * 0.22f))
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
                    drawPath(chisel, outlineStroke, style = Stroke(0.75f, join = StrokeJoin.Round))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelSpec, barrelDark)),
                        Offset(cx - w * 0.30f, h * 0.34f), Size(w * 0.60f, h * 0.60f), CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(inkColor.copy(alpha = 0.9f), Offset(cx - w * 0.30f, h * 0.56f), Size(w * 0.60f, h * 0.14f))
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.30f, h * 0.34f), Size(w * 0.60f, h * 0.60f), CornerRadius(3.5f, 3.5f), style = Stroke(0.75f))
                }

                IllustratedToolKind.MARKER -> {
                    drawRoundRect(inkColor, Offset(cx - w * 0.18f, 3f), Size(w * 0.36f, h * 0.26f), CornerRadius(2.5f, 2.5f))
                    drawRoundRect(Color(0xFF1F2937), Offset(cx - w * 0.31f, h * 0.27f), Size(w * 0.62f, h * 0.13f), CornerRadius(1.5f, 1.5f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(inkColor.copy(alpha = 0.72f), inkColor, inkColor.copy(alpha = 0.72f))),
                        Offset(cx - w * 0.31f, h * 0.40f), Size(w * 0.62f, h * 0.54f), CornerRadius(3.5f, 3.5f)
                    )
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.31f, h * 0.40f), Size(w * 0.62f, h * 0.54f), CornerRadius(3.5f, 3.5f), style = Stroke(0.75f))
                }

                IllustratedToolKind.DASHED -> {
                    val nib = Path().apply {
                        moveTo(cx, 2.2f)
                        lineTo(cx + w * 0.22f, h * 0.27f)
                        lineTo(cx - w * 0.22f, h * 0.27f)
                        close()
                    }
                    drawPath(nib, inkColor)
                    drawPath(nib, outlineStroke, style = Stroke(0.75f, join = StrokeJoin.Round))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(barrelDark, barrelSpec, barrelMid, barrelDark)),
                        Offset(cx - w * 0.25f, h * 0.27f), Size(w * 0.50f, h * 0.63f), CornerRadius(3f, 3f)
                    )
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.25f, h * 0.27f), Size(w * 0.50f, h * 0.63f), CornerRadius(3f, 3f), style = Stroke(0.75f))
                    drawLine(Color.White.copy(alpha = 0.78f), Offset(cx - w * 0.10f, h * 0.38f), Offset(cx - w * 0.10f, h * 0.48f), strokeWidth = 1.25f, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.78f), Offset(cx - w * 0.10f, h * 0.55f), Offset(cx - w * 0.10f, h * 0.65f), strokeWidth = 1.25f, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.78f), Offset(cx - w * 0.10f, h * 0.72f), Offset(cx - w * 0.10f, h * 0.82f), strokeWidth = 1.25f, cap = StrokeCap.Round)
                }

                IllustratedToolKind.DOTTED -> {
                    drawCircle(inkColor, radius = w * 0.10f, center = Offset(cx, h * 0.08f))
                    drawRoundRect(inkColor, Offset(cx - w * 0.22f, h * 0.13f), Size(w * 0.44f, h * 0.08f), CornerRadius(1.5f, 1.5f))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(inkColor.copy(alpha = 0.75f), inkColor, inkColor.copy(alpha = 0.75f))),
                        Offset(cx - w * 0.25f, h * 0.21f), Size(w * 0.50f, h * 0.69f), CornerRadius(3f, 3f)
                    )
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.25f, h * 0.21f), Size(w * 0.50f, h * 0.69f), CornerRadius(3f, 3f), style = Stroke(0.75f))
                    drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.25f, center = Offset(cx - w * 0.08f, h * 0.34f))
                    drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.25f, center = Offset(cx - w * 0.08f, h * 0.46f))
                    drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.25f, center = Offset(cx - w * 0.08f, h * 0.58f))
                    drawCircle(Color.White.copy(alpha = 0.82f), radius = 1.25f, center = Offset(cx - w * 0.08f, h * 0.70f))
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
                    drawRoundRect(outlineStroke, Offset(cx - w * 0.28f, 3f), Size(w * 0.56f, h * 0.90f), CornerRadius(4f, 4f), style = Stroke(0.75f))
                }
            }
        }
    }
}

/**
 * Tiny dot showing a stroke width preset with subtle shadow and active ring.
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
            .size(28.dp)
            .clip(CircleShape)
            .background(if (selected) palette.sageActive.copy(alpha = 0.24f) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.2.dp, palette.sageActive, CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(dotDiameterDp.dp)
                .shadow(if (selected) 3.dp else 1.dp, CircleShape)
                .clip(CircleShape)
                .background(if (selected) palette.primaryInk else palette.secondaryInk)
        )
    }
}

/**
 * Centered frosted dialog allowing Freenotes-style customization of the toolbar:
 * show/hide and reorder tools (persisted in DataStore).
 */
@Composable
fun CustomizeToolbarDialog(
    config: ToolbarConfig,
    onSave: (ToolbarConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var draftOrder by remember(config) { mutableStateOf(config.order) }
    var draftHidden by remember(config) { mutableStateOf(config.hidden) }

    FrostedFloatingDialog(
        onDismiss = onDismiss,
        accentColor = Color(0xFF60A5FA),
        maxWidth = 420.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Customize Toolbar",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    draftOrder = ToolbarToolId.DEFAULT_ORDER
                    draftHidden = emptySet()
                }) {
                    Text("Reset", color = palette.secondaryInk)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, "Close", tint = palette.secondaryInk)
                }
            }
            Text(
                text = "Toggle tools on or off and reorder your pen rack.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryInk
            )
            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                draftOrder.forEachIndexed { idx, tool ->
                    val isVisible = tool !in draftHidden
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isVisible) palette.cardSurface.copy(alpha = 0.72f)
                                else palette.cardSurface.copy(alpha = 0.25f)
                            )
                            .border(0.75.dp, palette.cardBorder.copy(alpha = if (isVisible) 0.7f else 0.3f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tool.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isVisible) palette.primaryInk else palette.secondaryInk,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    draftOrder = draftOrder.toMutableList().apply {
                                        val tmp = this[idx - 1]
                                        this[idx - 1] = this[idx]
                                        this[idx] = tmp
                                    }
                                }
                            },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Outlined.ArrowUpward, "Move up", tint = if (idx > 0) palette.secondaryInk else palette.secondaryInk.copy(alpha = 0.25f), modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                if (idx < draftOrder.lastIndex) {
                                    draftOrder = draftOrder.toMutableList().apply {
                                        val tmp = this[idx + 1]
                                        this[idx + 1] = this[idx]
                                        this[idx] = tmp
                                    }
                                }
                            },
                            enabled = idx < draftOrder.lastIndex
                        ) {
                            Icon(Icons.Outlined.ArrowDownward, "Move down", tint = if (idx < draftOrder.lastIndex) palette.secondaryInk else palette.secondaryInk.copy(alpha = 0.25f), modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                draftHidden = if (tool in draftHidden) draftHidden - tool
                                else if (draftOrder.size - draftHidden.size > 1) draftHidden + tool
                                else draftHidden
                            }
                        ) {
                            Icon(
                                imageVector = if (isVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = if (isVisible) "Hide tool" else "Show tool",
                                tint = if (isVisible) palette.sageActive else palette.secondaryInk.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF3B82F6),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable {
                            onSave(ToolbarConfig(order = draftOrder, hidden = draftHidden))
                            onDismiss()
                        }
                        .testTag("save_toolbar_customization_button")
                ) {
                    Text(
                        text = "Apply Layout",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
