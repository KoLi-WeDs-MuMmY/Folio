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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FileKind
import com.example.model.NoteFileItem
import com.example.ui.theme.MutedSlateBlue
import com.example.ui.theme.MutedTerracotta
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily
import com.example.ui.theme.VellumTheme

/**
 * Large 3:4 portrait notebook/PDF cover card (Freenotes / Notewise style).
 * Top 75% displays a crisp first-page cover thumbnail with a floating type pill;
 * Bottom 25% shows bold document title, modified time, and muted sage page-count pill.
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
        FileKind.PDF -> MutedTerracotta
        FileKind.NOTE -> palette.sageAccent
        FileKind.DOCX -> MutedSlateBlue
    }
    val pagesLabel = if (file.pageCount == 1) "1 pg" else "${file.pageCount} pgs"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (!palette.isDark) {
                    Modifier.shadow(
                        elevation = palette.cardShadowElevation,
                        shape = RoundedCornerShape(18.dp),
                        ambientColor = palette.shadowTint.copy(alpha = 0.10f),
                        spotColor = palette.shadowTint.copy(alpha = 0.14f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(18.dp))
            .background(palette.cardSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(10.dp)
            .testTag("file_cover_card_${file.id}")
    ) {
        // Top 75%: Large Cover / First-Page Preview Thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.75f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, palette.cardBorder.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
        ) {
            DocumentPageArtwork(
                style = file.coverStyle,
                headingText = file.previewHeading,
                modifier = Modifier.fillMaxSize()
            )

            // Floating file-type badge in top-right corner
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

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom 25%: Bold Title + Modified & Sage Page Count Row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.25f)
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = file.previewHeading,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = VellumSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    lineHeight = 19.sp
                ),
                color = palette.primaryInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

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
