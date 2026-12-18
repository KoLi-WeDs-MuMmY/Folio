package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.example.model.FileKind
import com.example.model.NoteFileItem
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme

/**
 * Large visual notebook/PDF cover card with 3D lifted surface.
 * Uses a fixed 1f / 1.15f thumbnail aspect ratio and a wrapContentHeight() bottom container
 * with 12.dp vertical padding so 2-line titles and metadata pills never clip.
 */
@Composable
fun LargeFileCoverCard(
    file: NoteFileItem,
    onClick: () -> Unit,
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

    val badgeColor = when (file.kind) {
        FileKind.PDF -> AccentTerracottaPrimary
        FileKind.NOTE -> palette.sageAccent
        FileKind.DOCX -> AccentSlateBluePrimary
    }
    val pagesLabel = if (file.pageCount == 1) "1 pg" else "${file.pageCount} pgs"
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
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(10.dp)
            .testTag("file_cover_card_${file.id}")
    ) {
        // Fixed thumbnail aspect ratio so covers remain uniform without clipping footer text
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f / 1.15f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, palette.cardBorder.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
        ) {
            DocumentPageArtwork(
                style = file.coverStyle,
                headingText = file.previewHeading,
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
                    text = file.kind.name,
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

        // Unclipped footer with natural wrapContentHeight() and generous 12.dp vertical padding
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .padding(horizontal = 4.dp, vertical = 12.dp)
        ) {
            Text(
                text = file.previewHeading,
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
                    text = file.modifiedRelative,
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
