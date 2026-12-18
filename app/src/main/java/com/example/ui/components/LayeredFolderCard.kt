package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FolderNode
import com.example.model.FolderTint
import com.example.model.PreviewCoverStyle
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme

/**
 * Large Frosted Glass Folder Card (185.dp–210.dp wide, 150.dp–165.dp tall) with unmistakable
 * peeking document thumbnails (60%–70% folder width, rising 22.dp–26.dp above the frosted rim)
 * and soft frosted glass diffusion over the lower pocket portion.
 */
@Composable
fun FrostedFolderCard(
    folder: FolderNode,
    fileCount: Int,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 198.dp,
    cardHeight: Dp = 158.dp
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

    val (backTint, glassTopTint, glassBottomTint, rimTint) = remember(folder.tint, palette.isDark) {
        when (folder.tint) {
            FolderTint.SAGE -> FrostedTintTokens(
                back = Color(0xFF33433B),
                glassTop = Color(0xFF567364).copy(alpha = 0.62f),
                glassBottom = Color(0xFF2B3B33).copy(alpha = 0.86f),
                rim = Color(0xFF91B3A0)
            )
            FolderTint.SLATE_BLUE -> FrostedTintTokens(
                back = Color(0xFF2D3A49),
                glassTop = Color(0xFF4D647D).copy(alpha = 0.62f),
                glassBottom = Color(0xFF273444).copy(alpha = 0.86f),
                rim = Color(0xFF8EA8C4)
            )
            FolderTint.AMBER -> FrostedTintTokens(
                back = Color(0xFF473728),
                glassTop = Color(0xFF866949).copy(alpha = 0.62f),
                glassBottom = Color(0xFF4A3826).copy(alpha = 0.86f),
                rim = Color(0xFFC8A985)
            )
            FolderTint.TERRACOTTA -> FrostedTintTokens(
                back = Color(0xFF462F2B),
                glassTop = Color(0xFF83554B).copy(alpha = 0.62f),
                glassBottom = Color(0xFF472D28).copy(alpha = 0.86f),
                rim = Color(0xFFC49288)
            )
        }
    }

    val countLabel = if (fileCount == 1) "1 File" else "$fileCount Files"
    // Front frosted flap begins at 54.dp from top of cardHeight (approx 158.dp),
    // leaving 22-24.dp of peeking document rising cleanly above the frosted lip!
    val flapTopOffset = 52.dp
    val frontFlapHeight = cardHeight - flapTopOffset
    val peekingPageWidth = cardWidth * 0.62f
    val peekingPageHeight = 112.dp

    Box(
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                onClick = onClick
            )
            .testTag("folder_card_${folder.id}")
    ) {
        // 1. Back Pocket with Top-Left Folder Tab
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight - 16.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val corner = 16.dp.toPx()
            val tabTop = 0f
            val shoulderY = 18.dp.toPx()

            val backPath = Path().apply {
                moveTo(0f, tabTop + corner)
                quadraticTo(0f, tabTop, corner, tabTop)
                lineTo(w * 0.36f, tabTop)
                quadraticTo(w * 0.42f, tabTop, w * 0.45f, shoulderY * 0.55f)
                lineTo(w * 0.48f, shoulderY)
                lineTo(w - corner, shoulderY)
                quadraticTo(w, shoulderY, w, shoulderY + corner)
                lineTo(w, h - corner)
                quadraticTo(w, h, w - corner, h)
                lineTo(corner, h)
                quadraticTo(0f, h, 0f, h - corner)
                close()
            }
            drawPath(backPath, color = backTint)
            drawPath(
                path = backPath,
                color = rimTint.copy(alpha = 0.25f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // 2. Large Peeking Document Thumbnails (Sharp above rim, diffused behind frosted glass)
        if (folder.hasPeekingPages) {
            // Optional secondary back sheet for multi-file folders
            if (fileCount > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 28.dp, top = 4.dp)
                        .width(peekingPageWidth * 0.90f)
                        .height(peekingPageHeight)
                        .graphicsLayer { rotationZ = -4.5f }
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color.Black.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                ) {
                    DocumentPageArtwork(
                        style = PreviewCoverStyle.EDITORIAL_PDF,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Primary peeking page rising 22-25.dp above the frosted flap
            val primaryPeekShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 14.dp, top = 14.dp)
                    .width(peekingPageWidth)
                    .height(peekingPageHeight)
                    .graphicsLayer { rotationZ = 4.5f }
            ) {
                // Sharp upper exposed document layer
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(primaryPeekShape)
                        .border(1.dp, Color.Black.copy(alpha = 0.12f), primaryPeekShape)
                ) {
                    DocumentPageArtwork(
                        style = folder.peekStyle,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Softly diffused lower portion inside the frosted pocket (API 31+ Gaussian blur + frost)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(peekingPageHeight - 36.dp)
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                        .blur(radius = 8.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                ) {
                    DocumentPageArtwork(
                        style = folder.peekStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(peekingPageHeight)
                            .offset(y = (-36).dp)
                    )
                }
            }
        }

        // 3. Frosted Front Glass Flap with Specular Top Highlight + Title & Count on Bottom-Left
        val flapShape = remember { FrostedFlapShape(cornerRadius = 16.dp) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(frontFlapHeight)
                .align(Alignment.BottomCenter)
                .clip(flapShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(glassTopTint, glassBottomTint)
                    )
                )
        ) {
            // Specular glass top-rim sheen & subtle edge border
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = 16.dp.toPx()

                // Outer frosted glass outline
                drawRoundRect(
                    color = if (isHighlighted) {
                        rimTint.copy(alpha = 0.65f)
                    } else {
                        rimTint.copy(alpha = 0.35f)
                    },
                    topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
                    size = Size(w - 1.dp.toPx(), h - 1.dp.toPx()),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = if (isHighlighted) 1.5.dp.toPx() else 1.dp.toPx())
                )

                // Specular bright glass rim along top edge
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.62f),
                            Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    start = Offset(r, 1.dp.toPx()),
                    end = Offset(w - r, 1.dp.toPx()),
                    strokeWidth = 1.6.dp.toPx()
                )
            }

            // Bottom-left Title (16.5.sp bold) and File Count (13.sp)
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
                        fontSize = 16.5.sp,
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
                        fontSize = 13.sp
                    ),
                    color = Color(0xFFF2F0EB).copy(alpha = 0.78f)
                )
            }
        }
    }
}

private data class FrostedTintTokens(
    val back: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val rim: Color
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
