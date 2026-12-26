package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.DocumentType
import com.example.feature.library.model.DocumentUiModel
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme
import java.io.File
import kotlin.math.abs

private val FileCardSpringEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Ported 1:1 from Google Stitch's Portrait Paper/Vellum File Cover Cards:
 * - Radius 26.dp, 3-level paper stack thickness (`thick` >= 10 pgs, `thin` 2-9 pgs, `zero` 1 pg).
 * - Organic resting tilt straightening on hover/press + stylus/mouse pointer 3D tilt.
 * - Top-left page label ("p. 1"), top-right colored type badge (PDF / DOCX / NOTE / VLM).
 * - Center cached bitmap thumbnail or Stitch ruled/doodle artwork.
 * - wrapContentHeight() footer so 2-line titles never clip modified time or page-count pill ("1 pg").
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LargeFileCoverCard(
    document: DocumentUiModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    var pointerTiltX by remember { mutableFloatStateOf(0f) }
    var pointerTiltY by remember { mutableFloatStateOf(0f) }

    val restingAngle = remember(document.id) {
        val options = floatArrayOf(-0.9f, 0.75f, -0.55f, 1.05f)
        options[abs(document.id.hashCode()) % options.size]
    }

    val effectiveRestAngle by animateFloatAsState(
        targetValue = if (isPressed || isHovered) 0f else restingAngle,
        animationSpec = tween(durationMillis = 240, easing = FileCardSpringEasing),
        label = "file_rest_angle"
    )
    val liftY by animateDpAsState(
        targetValue = when {
            isPressed -> 1.dp
            isHovered && palette.isLiquidGlass -> (-10).dp
            isHovered -> (-6).dp
            else -> 0.dp
        },
        animationSpec = if (palette.isLiquidGlass) com.example.ui.theme.LiquidMotion.expandSizeSpring else tween(durationMillis = 240, easing = FileCardSpringEasing),
        label = "file_hover_lift"
    )
    val stackSpread by animateFloatAsState(
        targetValue = if (isHovered || isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FileCardSpringEasing),
        label = "file_stack_spread"
    )
    val pressScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.965f
            isHovered && palette.isLiquidGlass -> 1.075f
            isHovered -> 1.035f
            else -> 1f
        },
        animationSpec = if (palette.isLiquidGlass) com.example.ui.theme.LiquidMotion.expandSpring else tween(durationMillis = 200, easing = FileCardSpringEasing),
        label = "file_press_scale"
    )
    val animTiltX by animateFloatAsState(
        targetValue = pointerTiltX,
        animationSpec = tween(durationMillis = 200, easing = FileCardSpringEasing),
        label = "file_tilt_x"
    )
    val animTiltY by animateFloatAsState(
        targetValue = pointerTiltY,
        animationSpec = tween(durationMillis = 200, easing = FileCardSpringEasing),
        label = "file_tilt_y"
    )

    val safePageCount = document.pageCount.coerceAtLeast(1)
    val badgeLabel = when {
        document.type == DocumentType.PDF -> "PDF"
        document.type == DocumentType.DOCX -> "DOCX"
        document.vlmPath != null -> "VLM"
        else -> "NOTE"
    }

    val accentStyle = remember(document.type, safePageCount, palette.isDark) {
        if (palette.isDark) {
            when {
                document.type == DocumentType.PDF -> StitchFileAccent(
                    accent = Color(0xFFE57373),
                    pillBg = Color(0xFFE57373).copy(alpha = 0.16f),
                    pillText = Color(0xFFFCA5A5),
                    glow = Color(0xFFE57373).copy(alpha = 0.14f)
                )
                document.type == DocumentType.DOCX -> StitchFileAccent(
                    accent = Color(0xFF7BA6D4),
                    pillBg = Color(0xFF7BA6D4).copy(alpha = 0.16f),
                    pillText = Color(0xFFBAE6FD),
                    glow = Color(0xFF7BA6D4).copy(alpha = 0.14f)
                )
                safePageCount == 1 -> StitchFileAccent(
                    accent = Color(0xFF9A9FA8),
                    pillBg = Color.White.copy(alpha = 0.08f),
                    pillText = Color(0xFFD1D5DB),
                    glow = Color(0xFF9A9FA8).copy(alpha = 0.10f)
                )
                else -> StitchFileAccent(
                    accent = Color(0xFF7EB396),
                    pillBg = Color(0xFF7EB396).copy(alpha = 0.18f),
                    pillText = Color(0xFFD3FAE4),
                    glow = Color(0xFF7EB396).copy(alpha = 0.14f)
                )
            }
        } else {
            when {
                document.type == DocumentType.PDF -> StitchFileAccent(
                    accent = Color(0xFFC82822),
                    pillBg = Color(0xFFFDECEC),
                    pillText = Color(0xFF991B1B),
                    glow = Color(0xFFC8443A).copy(alpha = 0.16f)
                )
                document.type == DocumentType.DOCX -> StitchFileAccent(
                    accent = Color(0xFF36526D),
                    pillBg = Color(0xFFEAF1F8),
                    pillText = Color(0xFF1E3A5F),
                    glow = Color(0xFF4A6B8A).copy(alpha = 0.18f)
                )
                safePageCount == 1 -> StitchFileAccent(
                    accent = Color(0xFF4B5563),
                    pillBg = Color(0xFFF1F5F9),
                    pillText = Color(0xFF334155),
                    glow = Color(0xFF64748B).copy(alpha = 0.14f)
                )
                else -> StitchFileAccent(
                    accent = Color(0xFF2C4D3E),
                    pillBg = Color(0xFFE2EFE8),
                    pillText = Color(0xFF1C382B),
                    glow = Color(0xFF5B7E6C).copy(alpha = 0.18f)
                )
            }
        }
    }

    val pagesLabel = if (safePageCount == 1) "1 pg" else "$safePageCount pgs"
    val showStack1 = safePageCount >= 2
    val showStack2 = safePageCount >= 10
    val cardShape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 10.dp)
            .pointerInput(document.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pointerType = event.changes.firstOrNull()?.type
                        val isStylusOrMouse = pointerType == PointerType.Stylus || pointerType == PointerType.Mouse
                        if (isStylusOrMouse && event.type == PointerEventType.Move) {
                            val pos = event.changes.first().position
                            val nx = (pos.x / size.width.coerceAtLeast(1)) - 0.5f
                            val ny = (pos.y / size.height.coerceAtLeast(1)) - 0.5f
                            pointerTiltY = (nx * 10f).coerceIn(-6f, 6f)
                            pointerTiltX = (-ny * 8f).coerceIn(-5f, 5f)
                        } else if (event.type == PointerEventType.Exit) {
                            pointerTiltX = 0f
                            pointerTiltY = 0f
                        }
                    }
                }
            }
            .graphicsLayer {
                translationY = with(density) { liftY.toPx() }
                scaleX = pressScale
                scaleY = pressScale
                rotationX = animTiltX
                rotationY = animTiltY
                rotationZ = effectiveRestAngle
                cameraDistance = 12f * density.density
            }
    ) {
        // Ambient Bottom Glow Pool
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(20.dp)
                .align(Alignment.BottomCenter)
                .offset(y = 8.dp)
                .blur(radius = 12.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(accentStyle.glow, Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        // Stack Layer 2 (10+ pages)
        if (showStack2) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        translationX = with(density) { (7.dp + 2.dp * stackSpread).toPx() }
                        translationY = with(density) { (7.dp + 1.dp * stackSpread).toPx() }
                        rotationZ = 3.2f + 1.0f * stackSpread
                    }
                    .shadow(
                        elevation = if (palette.isDark) 10.dp else 6.dp,
                        shape = cardShape,
                        ambientColor = palette.shadowColor,
                        spotColor = palette.shadowColor
                    )
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.fileStack2Top, palette.fileStack2Bottom)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.08f),
                        shape = cardShape
                    )
            )
        }

        // Stack Layer 1 (2+ pages)
        if (showStack1) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        translationX = with(density) { (3.5.dp + 1.dp * stackSpread).toPx() }
                        translationY = with(density) { (3.5.dp + 0.5.dp * stackSpread).toPx() }
                        rotationZ = 1.6f + 0.5f * stackSpread
                    }
                    .shadow(
                        elevation = if (palette.isDark) 8.dp else 5.dp,
                        shape = cardShape,
                        ambientColor = palette.shadowColor,
                        spotColor = palette.shadowColor
                    )
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.fileStack1Top, palette.fileStack1Bottom)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (palette.isDark) Color.White.copy(alpha = 0.11f) else Color(0xFF0F172A).copy(alpha = 0.09f),
                        shape = cardShape
                    )
            )
        }

        // Front Paper/Vellum Sheet (R=26.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .shadow(
                    elevation = if (palette.isDark) 14.dp else 10.dp,
                    shape = cardShape,
                    ambientColor = palette.shadowColor,
                    spotColor = palette.shadowColor
                )
                .clip(cardShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.fileSheetTop, palette.fileSheetBottom)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color.White,
                            if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.09f)
                        )
                    ),
                    shape = cardShape
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("file_cover_card_${document.id}"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Page Label ("p. 1") & Top-Right Type Badge ("PDF" / "DOCX" / "NOTE" / "VLM")
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "p. 1",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = VellumMonoFamily,
                        fontSize = 10.sp
                    ),
                    color = palette.secondaryInk,
                    maxLines = 1
                )

                Surface(
                    shape = CircleShape,
                    color = accentStyle.pillBg
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = VellumMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.4.sp
                        ),
                        color = accentStyle.pillText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Center Thumbnail / Stitch Procedural Sheet Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 10.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                StitchFileCoverArtwork(
                    document = document,
                    safePageCount = safePageCount,
                    accentColor = accentStyle.accent,
                    isDark = palette.isDark,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Unclipped wrapContentHeight Footer (Title + Modified Time + Page Count Pill)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = VellumSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        lineHeight = 17.5.sp
                    ),
                    color = palette.primaryInk,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = document.lastModifiedFormatted,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = VellumSansFamily,
                            fontSize = 11.sp
                        ),
                        color = palette.secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = pagesLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = VellumMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp
                        ),
                        color = if (palette.isDark) Color(0xFFD1D5DB) else Color(0xFF1F2937),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StitchFileCoverArtwork(
    document: DocumentUiModel,
    safePageCount: Int,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val bitmap: ImageBitmap? = remember(document.thumbnailPath) {
        val path = document.thumbnailPath
        if (path.isNullOrBlank()) {
            null
        } else {
            val file = File(path)
            if (file.exists() && file.isFile) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() }.getOrNull()
            } else {
                null
            }
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        val ruleColor = if (isDark) Color.White.copy(alpha = 0.07f) else Color(0xFF0F172A).copy(alpha = 0.06f)
        val lineColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.11f)
        val doodleStroke = if (isDark) Color(0xFF8A919E) else Color(0xFF94A3B8)

        Canvas(modifier = modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            val w = size.width
            val h = size.height

            when {
                document.type == DocumentType.PDF -> {
                    // Ruled horizontal lines + accent bar + paragraph strokes
                    val step = 16.dp.toPx()
                    var y = step
                    while (y < h) {
                        drawLine(ruleColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                        y += step
                    }
                    val widths = floatArrayOf(0.48f, 0.86f, 0.72f, 0.80f, 0.58f)
                    widths.forEachIndexed { idx, frac ->
                        val barY = h * (0.14f + idx * 0.17f)
                        drawLine(
                            color = if (idx == 0) accentColor.copy(alpha = 0.78f) else lineColor,
                            start = Offset(w * 0.04f, barY),
                            end = Offset(w * frac, barY),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                document.type == DocumentType.DOCX -> {
                    // Ruled lines + bullet milestone strokes
                    val step = 16.dp.toPx()
                    var y = step
                    while (y < h) {
                        drawLine(ruleColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                        y += step
                    }
                    val widths = floatArrayOf(0.76f, 0.64f, 0.82f)
                    val alphas = floatArrayOf(1f, 0.70f, 0.45f)
                    widths.forEachIndexed { idx, frac ->
                        val rowY = h * (0.24f + idx * 0.25f)
                        drawCircle(
                            color = accentColor.copy(alpha = alphas[idx]),
                            radius = 3.5.dp.toPx(),
                            center = Offset(w * 0.08f, rowY)
                        )
                        drawLine(
                            color = lineColor,
                            start = Offset(w * 0.18f, rowY),
                            end = Offset(w * frac, rowY),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                safePageCount == 1 -> {
                    // Minimalist flower doodle matching Stitch "Spatial Scratchpad" 1 pg card
                    val cx = w * 0.5f
                    val cy = h * 0.38f
                    val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val r = minOf(w, h) * 0.065f
                    drawCircle(color = doodleStroke, radius = r, center = Offset(cx, cy), style = stroke)
                    // Petals
                    val petalOffsets = listOf(
                        Offset(0f, -r * 2.4f),
                        Offset(r * 2.3f, -r * 0.7f),
                        Offset(r * 1.5f, r * 2.0f),
                        Offset(-r * 1.5f, r * 2.0f),
                        Offset(-r * 2.3f, -r * 0.7f)
                    )
                    petalOffsets.forEach { d ->
                        drawOval(
                            color = doodleStroke,
                            topLeft = Offset(cx + d.x - r * 0.9f, cy + d.y - r * 0.9f),
                            size = androidx.compose.ui.geometry.Size(r * 1.8f, r * 1.8f),
                            style = stroke
                        )
                    }
                    // Stem + leaves
                    drawLine(
                        color = doodleStroke,
                        start = Offset(cx, cy + r),
                        end = Offset(cx, h * 0.88f),
                        strokeWidth = 1.7.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = doodleStroke,
                        start = Offset(cx, h * 0.76f),
                        end = Offset(cx - r * 2.2f, h * 0.66f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = doodleStroke,
                        start = Offset(cx, h * 0.76f),
                        end = Offset(cx + r * 2.2f, h * 0.66f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                else -> {
                    // Flowing node-link curve matching Stitch "Sync Pipeline & Flow" NOTE card
                    val p0 = Offset(w * 0.18f, h * 0.72f)
                    val p1 = Offset(w * 0.42f, h * 0.30f)
                    val p2 = Offset(w * 0.78f, h * 0.78f)
                    val flowPath = Path().apply {
                        moveTo(p0.x, p0.y)
                        cubicTo(w * 0.14f, h * 0.45f, w * 0.44f, h * 0.50f, p1.x, p1.y)
                        cubicTo(w * 0.38f, h * 0.12f, w * 0.84f, h * 0.22f, p2.x, p2.y)
                    }
                    drawPath(
                        path = flowPath,
                        color = doodleStroke,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(color = accentColor.copy(alpha = 0.20f), radius = 6.dp.toPx(), center = p1)
                    drawCircle(color = accentColor, radius = 6.dp.toPx(), center = p1, style = Stroke(2.dp.toPx()))
                    drawCircle(color = accentColor.copy(alpha = 0.20f), radius = 5.dp.toPx(), center = p2)
                    drawCircle(color = accentColor, radius = 5.dp.toPx(), center = p2, style = Stroke(2.dp.toPx()))
                    drawCircle(color = doodleStroke, radius = 4.dp.toPx(), center = p0, style = Stroke(1.8.dp.toPx()))
                }
            }
        }
    }
}

private data class StitchFileAccent(
    val accent: Color,
    val pillBg: Color,
    val pillText: Color,
    val glow: Color
)
