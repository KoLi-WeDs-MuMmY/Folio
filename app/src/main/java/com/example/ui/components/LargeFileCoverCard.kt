package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.DocumentType
import com.example.feature.library.model.DocumentUiModel
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme

/**
 * Large visual notebook/PDF cover card with 3D lifted surface (R=18.dp).
 * Uses a fixed 1f / 1.15f thumbnail aspect ratio and a wrapContentHeight() bottom container
 * with 12.dp vertical padding so 2-line titles, modified date, and page count pills never clip.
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "file_cover_scale"
    )

    val badgeLabel = when {
        document.type == DocumentType.PDF -> "PDF"
        document.type == DocumentType.DOCX -> "DOCX"
        document.vlmPath != null -> "VLM"
        else -> "NOTE"
    }
    val badgeColor = when (document.type) {
        DocumentType.PDF -> AccentTerracottaPrimary
        DocumentType.NOTE -> palette.sageAccent
        DocumentType.DOCX -> AccentSlateBluePrimary
    }
    val pagesLabel = if (document.pageCount == 1) "1 pg" else "${document.pageCount} pgs"
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 10.dp,
                shape = cardShape,
                ambientColor = palette.shadowColor,
                spotColor = palette.shadowColor
            )
            .clip(cardShape)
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
                shape = cardShape
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(10.dp)
            .testTag("file_cover_card_${document.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f / 1.15f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, palette.cardBorder.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
        ) {
            ThumbnailPreviewSheet(
                thumbnailPath = document.thumbnailPath,
                fallbackHeading = document.title,
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                shape = RoundedCornerShape(7.dp),
                color = badgeColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = VellumMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    ),
                    color = Color(0xFFF2F0EB),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 4.dp, vertical = 12.dp)
        ) {
            Text(
                text = document.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = VellumSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                color = palette.primaryInk,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = document.lastModifiedFormatted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = VellumMonoFamily,
                        fontSize = 11.5.sp
                    ),
                    color = palette.secondaryInk,
                    maxLines = 1
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.sageChipBg,
                    modifier = Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(20.dp))
                ) {
                    Text(
                        text = pagesLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = VellumMonoFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        ),
                        color = palette.sageActive,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
