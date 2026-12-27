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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.feature.library.model.FolderUiModel
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme
import java.io.File

private val StitchSpringEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Ported 1:1 from Google Stitch's Frosted-Glass 3D Tabbed Folders:
 * - Proportional ~1.42:1 horizontal geometry with zero outer square border.
 * - Tabbed SVG-path backplate tinted by folder accent (AMOLED chromatic or Light milky-slate).
 * - Fanned peeking document sheets rendered ONLY when fileCount > 0 && previewThumbnails.isNotEmpty().
 * - Translucent frosted front glass flap with top specular hairline, edge caustics, and ambient glow pool.
 * - Stylus/mouse pointer 3D tilt + Stitch press-fan lift animation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FrostedFolderCard(
    folder: FolderUiModel,
    isHighlighted: Boolean,
    frostedIntensity: Float,
    showLivePreviews: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    cardWidth: Dp = 204.dp,
    cardHeight: Dp = 144.dp
) {
    val palette = VellumTheme.palette
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    var pointerTiltX by remember { mutableFloatStateOf(0f) }
    var pointerTiltY by remember { mutableFloatStateOf(0f) }

    val animTiltX by animateFloatAsState(
        targetValue = pointerTiltX,
        animationSpec = tween(durationMillis = 200, easing = StitchSpringEasing),
        label = "folder_tilt_x"
    )
    val animTiltY by animateFloatAsState(
        targetValue = pointerTiltY,
        animationSpec = tween(durationMillis = 200, easing = StitchSpringEasing),
        label = "folder_tilt_y"
    )

    val activeExpand = isPressed || isHovered
    val liftY by animateDpAsState(
        targetValue = if (isPressed) 1.dp else if (isHovered) (-3).dp else 0.dp,
        animationSpec = tween(durationMillis = 220, easing = StitchSpringEasing),
        label = "folder_lift"
    )
    val flapTiltX by animateFloatAsState(
        targetValue = if (isPressed) 15f else if (isHovered) 11f else 5f,
        animationSpec = tween(durationMillis = 280, easing = StitchSpringEasing),
        label = "folder_flap_tilt"
    )
    val fanSpread by animateFloatAsState(
        targetValue = if (activeExpand) 1f else 0f,
        animationSpec = tween(durationMillis = 300, easing = StitchSpringEasing),
        label = "folder_sheet_fan"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = tween(durationMillis = 200, easing = StitchSpringEasing),
        label = "folder_press_scale"
    )

    val baseAccent = remember(folder.accentColorHex) {
        runCatching { Color(folder.accentColorHex.toColorInt()) }.getOrElse { Color(0xFF5B7E6C) }
    }
    val isEmptyFolder = folder.fileCount == 0
    val shouldRenderPeekingSheets =
        folder.fileCount > 0 && folder.previewThumbnails.isNotEmpty() && showLivePreviews

    val tokens = remember(palette.isDark, baseAccent, frostedIntensity, isEmptyFolder) {
        if (palette.isDark) {
            val backFill = if (isEmptyFolder) {
                Color(0xFF232730)
            } else {
                lerp(Color(0xFF141820), baseAccent, 0.36f)
            }
            val backStroke = if (isEmptyFolder) {
                Color.White.copy(alpha = 0.16f)
            } else {
                lerp(Color.White, baseAccent, 0.50f).copy(alpha = 0.24f)
            }
            val edgeTint = if (isEmptyFolder) Color.White.copy(alpha = 0.04f) else baseAccent.copy(alpha = 0.16f)
            val glassMidAlpha = (0.34f + frostedIntensity * 0.28f).coerceIn(0.30f, 0.78f)
            val glassBottomAlpha = (0.76f + frostedIntensity * 0.18f).coerceIn(0.72f, 0.95f)
            val glowColor = if (isEmptyFolder) Color(0xFF646973).copy(alpha = 0.12f) else baseAccent.copy(alpha = 0.26f)
            StitchFolderTokens(
                backplateFill = backFill,
                backplateStroke = backStroke,
                glassTop = Color.White.copy(alpha = 0.06f),
                glassMid = lerp(Color(0xFF080A0D), baseAccent, if (isEmptyFolder) 0f else 0.22f).copy(alpha = glassMidAlpha),
                glassBottom = lerp(Color(0xFF06080B), baseAccent, if (isEmptyFolder) 0f else 0.14f).copy(alpha = glassBottomAlpha),
                vignetteEdge = if (isEmptyFolder) Color.White.copy(alpha = 0.04f) else lerp(Color.White, baseAccent, 0.55f).copy(alpha = 0.08f),
                borderTint = if (isEmptyFolder) Color.White.copy(alpha = 0.12f) else lerp(Color.White, baseAccent, 0.55f).copy(alpha = 0.20f),
                topRimColor = Color.White.copy(alpha = 0.48f),
                glowPoolColor = glowColor,
                titleColor = Color(0xFFF5F5F7),
                subtitleColor = Color(0xFF9A9FA8)
            )
        } else {
            val topAlpha = (0.32f + frostedIntensity * 0.24f).coerceIn(0.28f, 0.65f)
            val bottomAlpha = (0.70f + frostedIntensity * 0.20f).coerceIn(0.65f, 0.92f)
            val glowColor = if (isEmptyFolder) Color(0xFF64748B).copy(alpha = 0.22f) else baseAccent.copy(alpha = 0.36f)
            StitchFolderTokens(
                backplateFill = Color(0xFFDCE2EA).copy(alpha = 0.94f),
                backplateStroke = Color.White.copy(alpha = 0.96f),
                glassTop = Color.White.copy(alpha = topAlpha),
                glassMid = Color(0xFFF8FAFC).copy(alpha = topAlpha * 0.85f),
                glassBottom = Color.White.copy(alpha = bottomAlpha),
                vignetteEdge = Color.White.copy(alpha = 0.55f),
                borderTint = Color.White.copy(alpha = 0.82f),
                topRimColor = Color.White.copy(alpha = 0.98f),
                glowPoolColor = glowColor,
                titleColor = Color(0xFF111318),
                subtitleColor = Color(0xFF1E242E)
            )
        }
    }

    val countLabel = if (folder.fileCount == 1) "1 File" else "${folder.fileCount} Files"
    val frontFlapHeight = cardHeight * 0.65f
    val flapShape = remember { StitchFrostedFlapShape(topCorner = 18.dp, bottomCorner = 22.dp) }

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight + 10.dp)
            .pointerInput(folder.id) {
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
                        } else if (event.type == PointerEventType.Press || event.type == PointerEventType.Exit) {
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
                cameraDistance = 12f * density.density
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = cardWidth * 0.55f),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("folder_card_${folder.id}"),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 0. Ambient Colored Refraction Glow Pool Underneath
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(30.dp)
                .align(Alignment.BottomCenter)
                .offset(y = 2.dp)
                .blur(radius = 12.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(tokens.glowPoolColor, Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        // Main 3D Folder Pocket Container
        Box(
            modifier = Modifier
                .width(cardWidth)
                .height(cardHeight)
                .padding(bottom = 4.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // 1. SVG Tabbed Backplate Silhouette (z=1)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp, vertical = 4.dp)
            ) {
                val sx = size.width / 192f
                val sy = size.height / 162f
                val path = Path().apply {
                    moveTo(16f * sx, 2f * sy)
                    lineTo(68f * sx, 2f * sy)
                    cubicTo(82f * sx, 2f * sy, 88f * sx, 18f * sy, 104f * sx, 18f * sy)
                    lineTo(176f * sx, 18f * sy)
                    cubicTo(185f * sx, 18f * sy, 190f * sx, 24f * sy, 190f * sx, 32f * sy)
                    lineTo(190f * sx, 146f * sy)
                    cubicTo(190f * sx, 154f * sy, 185f * sx, 160f * sy, 176f * sx, 160f * sy)
                    lineTo(16f * sx, 160f * sy)
                    cubicTo(7f * sx, 160f * sy, 2f * sx, 154f * sy, 2f * sx, 146f * sy)
                    lineTo(2f * sx, 16f * sy)
                    cubicTo(2f * sx, 8f * sy, 7f * sx, 2f * sy, 16f * sx, 2f * sy)
                    close()
                }
                drawPath(path = path, color = tokens.backplateFill)
                drawPath(
                    path = path,
                    color = tokens.backplateStroke,
                    style = Stroke(width = 1.25.dp.toPx())
                )
            }

            // 2. Peeking Document Cards (z=2) — Strictly hidden when 0 files or no thumbnails!
            if (shouldRenderPeekingSheets) {
                val thumbs = folder.previewThumbnails.take(3)
                val sheetWidth = cardWidth * 0.72f
                val sheetHeight = cardHeight * 0.78f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Back-right sheet (3rd item)
                    if (thumbs.size >= 3 && folder.fileCount >= 3) {
                        PeekingSheetCard(
                            thumbnailPath = thumbs[2],
                            fallbackHeading = folder.name,
                            accentColor = baseAccent,
                            isDark = palette.isDark,
                            modifier = Modifier
                                .width(sheetWidth * 0.94f)
                                .height(sheetHeight * 0.95f)
                                .graphicsLayer {
                                    translationX = with(density) { (10.dp + 12.dp * fanSpread).toPx() }
                                    translationY = with(density) { (-3.dp - 12.dp * fanSpread).toPx() }
                                    rotationZ = 4.5f + 4f * fanSpread
                                }
                        )
                    }

                    // Back-left sheet (2nd item)
                    if (thumbs.size >= 2 && folder.fileCount >= 2) {
                        PeekingSheetCard(
                            thumbnailPath = thumbs[1],
                            fallbackHeading = folder.name,
                            accentColor = baseAccent,
                            isDark = palette.isDark,
                            modifier = Modifier
                                .width(sheetWidth * 0.95f)
                                .height(sheetHeight * 0.96f)
                                .graphicsLayer {
                                    translationX = with(density) { (-10.dp - 12.dp * fanSpread).toPx() }
                                    translationY = with(density) { (-4.dp - 13.dp * fanSpread).toPx() }
                                    rotationZ = -5f - 4f * fanSpread
                                }
                        )
                    }

                    // Front-most peeking sheet (1st item)
                    PeekingSheetCard(
                        thumbnailPath = thumbs.first(),
                        fallbackHeading = folder.name,
                        accentColor = baseAccent,
                        isDark = palette.isDark,
                        modifier = Modifier
                            .width(sheetWidth)
                            .height(sheetHeight)
                            .graphicsLayer {
                                translationY = with(density) { (-2.dp - 10.dp * fanSpread).toPx() }
                                scaleX = 1f + 0.02f * fanSpread
                                scaleY = 1f + 0.02f * fanSpread
                            }
                    )
                }
            }

            // 3. Front Frosted Glass Flap (z=3)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .height(frontFlapHeight)
                    .align(Alignment.BottomCenter)
                    .graphicsLayer {
                        rotationX = flapTiltX
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                        cameraDistance = 10f * density.density
                    }
                    .shadow(
                        elevation = if (palette.isDark) 14.dp else 12.dp,
                        shape = flapShape,
                        ambientColor = if (palette.isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.22f),
                        spotColor = if (palette.isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.22f)
                    )
                    .clip(flapShape)
                    .background(
                        brush = Brush.verticalGradient(
                            0f to tokens.glassTop,
                            0.46f to tokens.glassMid,
                            1f to tokens.glassBottom
                        )
                    )
            ) {
                // Soft blurred translucent diffusion backdrop when peeking cards exist
                if (shouldRenderPeekingSheets) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(
                                radius = (frostedIntensity * 14f).dp,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle
                            )
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        baseAccent.copy(alpha = if (palette.isDark) 0.22f else 0.16f),
                                        tokens.glassMid
                                    )
                                )
                            )
                    )
                }

                // Specular rim, radial edge vignette, and top bright hairline
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val topR = 18.dp.toPx()
                    val botR = 22.dp.toPx()

                    // Edge radial sheen
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, tokens.vignetteEdge),
                            center = Offset(w * 0.5f, h * 0.44f),
                            radius = maxOf(w, h) * 0.72f
                        )
                    )

                    val flapPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(
                                    left = 0.5.dp.toPx(),
                                    top = 0.5.dp.toPx(),
                                    right = w - 0.5.dp.toPx(),
                                    bottom = h - 0.5.dp.toPx()
                                ),
                                topLeft = CornerRadius(topR, topR),
                                topRight = CornerRadius(topR, topR),
                                bottomLeft = CornerRadius(botR, botR),
                                bottomRight = CornerRadius(botR, botR)
                            )
                        )
                    }
                    drawPath(
                        path = flapPath,
                        color = if (isHighlighted && palette.isDark) {
                            lerp(tokens.borderTint, baseAccent, 0.45f).copy(alpha = 0.45f)
                        } else {
                            tokens.borderTint
                        },
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // Top specular caustic hairline
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, tokens.topRimColor, Color.Transparent)
                        ),
                        start = Offset(topR * 0.7f, 1.dp.toPx()),
                        end = Offset(w - topR * 0.7f, 1.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                // Folder Title & Real DB File Count
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, end = 14.dp, bottom = 13.dp)
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = VellumSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            lineHeight = 19.sp
                        ),
                        color = tokens.titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AnimatedCounterText(
                        countText = countLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = VellumSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        ),
                        color = tokens.subtitleColor
                    )
                }
            }
        }
    }
}

@Composable
private fun PeekingSheetCard(
    thumbnailPath: String?,
    fallbackHeading: String,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.78f)

    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.16f),
                spotColor = if (isDark) Color.Black else Color(0xFF0F172A).copy(alpha = 0.16f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lerp(Color(0xFFFFFFFF), accentColor, 0.25f),
                        lerp(Color(0xFFE5EAF1), accentColor, 0.40f)
                    )
                )
            )
            .border(1.dp, borderColor, shape)
    ) {
        ThumbnailPreviewSheet(
            thumbnailPath = thumbnailPath,
            fallbackHeading = fallbackHeading,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun ThumbnailPreviewSheet(
    thumbnailPath: String?,
    modifier: Modifier = Modifier,
    fallbackHeading: String = ""
) {
    val bitmap: ImageBitmap? = remember(thumbnailPath) {
        if (thumbnailPath.isNullOrBlank()) {
            null
        } else {
            val file = File(thumbnailPath)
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
        DocumentPageArtwork(
            style = PreviewCoverStyle.HANDWRITTEN_SKETCH,
            headingText = fallbackHeading,
            modifier = modifier
        )
    }
}

private data class StitchFolderTokens(
    val backplateFill: Color,
    val backplateStroke: Color,
    val glassTop: Color,
    val glassMid: Color,
    val glassBottom: Color,
    val vignetteEdge: Color,
    val borderTint: Color,
    val topRimColor: Color,
    val glowPoolColor: Color,
    val titleColor: Color,
    val subtitleColor: Color
)

private class StitchFrostedFlapShape(
    private val topCorner: Dp,
    private val bottomCorner: Dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val topR = with(density) { topCorner.toPx() }
        val botR = with(density) { bottomCorner.toPx() }
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    topLeft = CornerRadius(topR, topR),
                    topRight = CornerRadius(topR, topR),
                    bottomLeft = CornerRadius(botR, botR),
                    bottomRight = CornerRadius(botR, botR)
                )
            )
        }
        return Outline.Generic(path)
    }
}
