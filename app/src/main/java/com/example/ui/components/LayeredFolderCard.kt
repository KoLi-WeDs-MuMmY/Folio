package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.ContentScale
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

/**
 * Proportional Horizontal Frosted Glass Folder Card (1.42:1 ratio, e.g., 200x140.dp or 188x132.dp).
 * Back tab occupies 18% of height, front frosted flap occupies 74% with 20.dp rounded corners.
 * Empty folders (fileCount == 0 or empty previewThumbnails) strictly render ZERO peeking paper sheets.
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
    cardWidth: Dp = 200.dp,
    cardHeight: Dp = 140.dp
) {
    val palette = VellumTheme.palette
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "frosted_folder_scale"
    )

    val topGlassAlpha = (0.36f + frostedIntensity * 0.34f).coerceIn(0.34f, 0.85f)
    val bottomGlassAlpha = (0.64f + frostedIntensity * 0.30f).coerceIn(0.64f, 0.96f)

    val baseAccent = remember(folder.accentColorHex) {
        runCatching { Color(folder.accentColorHex.toColorInt()) }.getOrElse { Color(0xFF5B7E6C) }
    }

    val tintTokens = remember(baseAccent, topGlassAlpha, bottomGlassAlpha) {
        val backTabBg = lerp(Color(0xFF14161B), baseAccent, 0.28f)
        val glassTop = lerp(Color(0xFF1E232B), baseAccent, 0.56f).copy(alpha = topGlassAlpha)
        val glassBottom = lerp(Color(0xFF0E1115), baseAccent, 0.32f).copy(alpha = bottomGlassAlpha)
        val rim = lerp(Color.White, baseAccent, 0.45f)
        FrostedTintTokens(
            back = backTabBg,
            glassTop = glassTop,
            glassBottom = glassBottom,
            rim = rim,
            ambientShadow = baseAccent.copy(alpha = 0.26f)
        )
    }

    val countLabel = if (folder.fileCount == 1) "1 File" else "${folder.fileCount} Files"
    val backTabHeight = cardHeight * 0.18f
    val frontFlapHeight = cardHeight * 0.74f
    val backPocketHeight = cardHeight - 8.dp
    val peekingPageWidth = cardWidth * 0.56f
    val peekingPageHeight = cardHeight * 0.70f

    val shouldRenderPeekingSheets =
        folder.fileCount > 0 && folder.previewThumbnails.isNotEmpty() && showLivePreviews

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = tintTokens.ambientShadow,
                spotColor = tintTokens.ambientShadow
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("folder_card_${folder.id}")
    ) {
        // 1. Sleek Horizontal Back Pocket with Proportional 18% Top-Left Tab
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(backPocketHeight)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val corner = 18.dp.toPx()
            val tabCorner = 14.dp.toPx()
            val shoulderY = backTabHeight.toPx()

            val backPath = Path().apply {
                moveTo(0f, tabCorner)
                quadraticTo(0f, 0f, tabCorner, 0f)
                lineTo(w * 0.35f, 0f)
                quadraticTo(w * 0.41f, 0f, w * 0.45f, shoulderY * 0.58f)
                lineTo(w * 0.48f, shoulderY)
                lineTo(w - corner, shoulderY)
                quadraticTo(w, shoulderY, w, shoulderY + corner)
                lineTo(w, h - corner)
                quadraticTo(w, h, w - corner, h)
                lineTo(corner, h)
                quadraticTo(0f, h, 0f, h - corner)
                close()
            }
            drawPath(backPath, color = tintTokens.back)
            drawPath(
                path = backPath,
                color = tintTokens.rim.copy(alpha = 0.24f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // 2. Peeking Real Page-1 Thumbnails — Strictly empty when fileCount == 0!
        if (shouldRenderPeekingSheets) {
            val thumbs = folder.previewThumbnails
            if (thumbs.size > 1 && folder.fileCount > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 28.dp, top = 2.dp)
                        .width(peekingPageWidth * 0.90f)
                        .height(peekingPageHeight)
                        .graphicsLayer { rotationZ = -4.5f }
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color.Black.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                ) {
                    ThumbnailPreviewSheet(
                        thumbnailPath = thumbs[1],
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            val primaryPeekShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 14.dp, top = 10.dp)
                    .width(peekingPageWidth)
                    .height(peekingPageHeight)
                    .graphicsLayer { rotationZ = 4.2f }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(primaryPeekShape)
                        .border(1.dp, Color.Black.copy(alpha = 0.14f), primaryPeekShape)
                ) {
                    ThumbnailPreviewSheet(
                        thumbnailPath = thumbs.first(),
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((peekingPageHeight - 28.dp).coerceAtLeast(16.dp))
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                        .blur(radius = (frostedIntensity * 10f).dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                ) {
                    ThumbnailPreviewSheet(
                        thumbnailPath = thumbs.first(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(peekingPageHeight)
                            .offset(y = (-28).dp)
                    )
                }
            }
        }

        // 3. Frosted Front Glass Flap (74% height, 20.dp rounded corners)
        val flapShape = remember { FrostedFlapShape(cornerRadius = 20.dp) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(frontFlapHeight)
                .align(Alignment.BottomCenter)
                .clip(flapShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(tintTokens.glassTop, tintTokens.glassBottom)
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = 20.dp.toPx()

                drawRoundRect(
                    color = if (isHighlighted) {
                        tintTokens.rim.copy(alpha = 0.62f)
                    } else {
                        tintTokens.rim.copy(alpha = 0.34f)
                    },
                    topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                    size = Size(w - 1.dp.toPx(), h - 1.dp.toPx()),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = if (isHighlighted) 1.4.dp.toPx() else 1.dp.toPx())
                )

                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.64f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    ),
                    start = Offset(r, 1.dp.toPx()),
                    end = Offset(w - r, 1.dp.toPx()),
                    strokeWidth = 1.3.dp.toPx()
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, end = 14.dp, bottom = 14.dp)
            ) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = VellumSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 20.sp
                    ),
                    color = Color(0xFFF2F0EB),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                AnimatedCounterText(
                    countText = countLabel,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = VellumSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp
                    ),
                    color = Color(0xFFF2F0EB).copy(alpha = 0.80f)
                )
            }
        }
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

private data class FrostedTintTokens(
    val back: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val rim: Color,
    val ambientShadow: Color
)

private class FrostedFlapShape(private val cornerRadius: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { cornerRadius.toPx() }
        val path = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            )
        }
        return Outline.Generic(path)
    }
}
