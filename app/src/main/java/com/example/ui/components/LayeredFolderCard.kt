package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FolderNode
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

@Composable
fun LayeredFolderCard(
    folder: FolderNode,
    fileCount: Int,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 186.dp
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
        label = "folder_card_scale"
    )
    val containerBg by animateColorAsState(
        targetValue = if (palette.isDark) {
            if (isHighlighted) palette.selectedRowSurface else palette.cardSurface
        } else {
            if (isHighlighted) palette.cardElevatedSurface else palette.cardSurface
        },
        label = "folder_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted && palette.isDark) palette.sageBorder else palette.cardBorder,
        label = "folder_card_border"
    )

    val textMeasurer = rememberTextMeasurer()
    val countLabel = if (fileCount == 1) "1 File" else "$fileCount Files"

    Column(
        modifier = modifier
            .width(cardWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (!palette.isDark && isHighlighted) {
                    Modifier.shadow(
                        elevation = palette.cardShadowElevation,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = palette.shadowTint.copy(alpha = 0.12f),
                        spotColor = palette.shadowTint.copy(alpha = 0.16f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .testTag("folder_card_${folder.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            FolderSilhouetteArtwork(
                hasPeekingPages = folder.hasPeekingPages,
                textMeasurer = textMeasurer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
            )
            IntegrationBadgeStrip(
                badges = folder.badges,
                modifier = Modifier.padding(start = 12.dp, bottom = 10.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = folder.name,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        AnimatedCounterText(
            countText = countLabel,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = VellumMonoFamily,
                fontSize = 11.5.sp
            ),
            color = palette.secondaryInk
        )
    }
}

@Composable
private fun FolderSilhouetteArtwork(
    hasPeekingPages: Boolean,
    textMeasurer: TextMeasurer,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val pdfLabelStyle = remember {
        TextStyle(
            fontFamily = VellumMonoFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 7.sp,
            color = Color(0xFF3E4345)
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val corner = 12.dp.toPx()

        if (!palette.isDark) {
            drawRoundRect(
                color = palette.shadowTint.copy(alpha = 0.12f),
                topLeft = Offset(w * 0.05f, h * 0.28f),
                size = Size(w * 0.90f, h * 0.72f),
                cornerRadius = CornerRadius(corner, corner)
            )
        }

        // Back flap with top-left architectural folder tab
        val backPath = Path().apply {
            val topY = h * 0.08f
            val shoulderY = h * 0.17f
            moveTo(0f, topY + corner)
            quadraticTo(0f, topY, corner, topY)
            lineTo(w * 0.34f, topY)
            quadraticTo(w * 0.39f, topY, w * 0.42f, shoulderY * 0.85f)
            lineTo(w * 0.45f, shoulderY)
            lineTo(w - corner, shoulderY)
            quadraticTo(w, shoulderY, w, shoulderY + corner)
            lineTo(w, h - corner)
            quadraticTo(w, h, w - corner, h)
            lineTo(corner, h)
            quadraticTo(0f, h, 0f, h - corner)
            close()
        }
        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(
                colors = listOf(palette.folderBack, palette.folderBack.copy(alpha = 0.94f))
            )
        )

        // Peeking ivory document sheets
        if (hasPeekingPages) {
            val sheetCorner = 6.dp.toPx()
            rotate(degrees = -5f, pivot = Offset(w * 0.26f, h * 0.32f)) {
                drawRoundRect(
                    color = palette.folderPage,
                    topLeft = Offset(w * 0.10f, h * 0.06f),
                    size = Size(w * 0.32f, h * 0.46f),
                    cornerRadius = CornerRadius(sheetCorner, sheetCorner)
                )
            }
            rotate(degrees = 1.5f, pivot = Offset(w * 0.50f, h * 0.32f)) {
                drawRoundRect(
                    color = palette.folderPage,
                    topLeft = Offset(w * 0.33f, h * 0.04f),
                    size = Size(w * 0.34f, h * 0.48f),
                    cornerRadius = CornerRadius(sheetCorner, sheetCorner)
                )
                drawRoundRect(
                    color = palette.folderPageEdge,
                    topLeft = Offset(w * 0.33f, h * 0.04f),
                    size = Size(w * 0.34f, h * 0.48f),
                    cornerRadius = CornerRadius(sheetCorner, sheetCorner),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            rotate(degrees = 6f, pivot = Offset(w * 0.72f, h * 0.34f)) {
                val left = w * 0.57f
                val top = h * 0.08f
                val sw = w * 0.32f
                val sh = h * 0.46f
                drawRoundRect(
                    color = palette.folderPage,
                    topLeft = Offset(left, top),
                    size = Size(sw, sh),
                    cornerRadius = CornerRadius(sheetCorner, sheetCorner)
                )
                drawRoundRect(
                    color = palette.folderPageEdge,
                    topLeft = Offset(left, top),
                    size = Size(sw, sh),
                    cornerRadius = CornerRadius(sheetCorner, sheetCorner),
                    style = Stroke(width = 1.dp.toPx())
                )
                val measured = textMeasurer.measure("PDF", style = pdfLabelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(left + sw * 0.18f, top + sh * 0.24f)
                )
            }
        }

        // Front folder flap
        val frontTop = h * 0.24f
        val frontPath = Path().apply {
            moveTo(0f, frontTop + corner)
            quadraticTo(0f, frontTop, corner, frontTop)
            lineTo(w - corner, frontTop)
            quadraticTo(w, frontTop, w, frontTop + corner)
            lineTo(w, h - corner)
            quadraticTo(w, h, w - corner, h)
            lineTo(corner, h)
            quadraticTo(0f, h, 0f, h - corner)
            close()
        }
        drawPath(
            path = frontPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.folderFront,
                    palette.folderBack
                ),
                startY = frontTop,
                endY = h
            )
        )
        drawLine(
            color = palette.folderHighlight.copy(alpha = 0.6f),
            start = Offset(corner, frontTop + 1.dp.toPx()),
            end = Offset(w - corner, frontTop + 1.dp.toPx()),
            strokeWidth = 1.1.dp.toPx()
        )
    }
}
