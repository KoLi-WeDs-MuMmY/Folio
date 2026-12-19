package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

/**
 * Stitch-styled List Mode rows for Files (`vellum-files-list`):
 * Rounded 16.dp floating sheet cards with top-left/leading type badge pill,
 * 1-line title, modified timestamp, and "1 pg" / "N pgs" mono badge.
 */
@Composable
fun FilesTableCard(
    documents: List<DocumentUiModel>,
    compactMode: Boolean,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (documents.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.cardSurface)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                    .padding(vertical = 34.dp, horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No notes or PDFs in this view yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedInk
                )
            }
        } else {
            documents.forEach { document ->
                StitchFileListRow(
                    document = document,
                    compactMode = compactMode,
                    onClick = { onDocumentClick(document) },
                    onLongClick = { onDocumentLongClick(document) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StitchFileListRow(
    document: DocumentUiModel,
    compactMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val palette = VellumTheme.palette
    val safePageCount = document.pageCount.coerceAtLeast(1)
    val pagesLabel = if (safePageCount == 1) "1 pg" else "$safePageCount pgs"

    val badgeLabel = when {
        document.type == DocumentType.PDF -> "PDF"
        document.type == DocumentType.DOCX -> "DOCX"
        document.type == DocumentType.VOICE -> "VOICE"
        document.vlmPath != null -> "VLM"
        else -> "NOTE"
    }

    val (pillBg, pillText) = if (palette.isDark) {
        when (document.type) {
            DocumentType.PDF -> Color(0xFFE57373).copy(alpha = 0.16f) to Color(0xFFFCA5A5)
            DocumentType.DOCX -> Color(0xFF7BA6D4).copy(alpha = 0.16f) to Color(0xFFBAE6FD)
            DocumentType.VOICE -> Color(0xFFD99B52).copy(alpha = 0.18f) to Color(0xFFFDE68A)
            DocumentType.NOTE -> if (safePageCount == 1) {
                Color.White.copy(alpha = 0.08f) to Color(0xFFD1D5DB)
            } else {
                Color(0xFF7EB396).copy(alpha = 0.18f) to Color(0xFFD3FAE4)
            }
        }
    } else {
        when (document.type) {
            DocumentType.PDF -> Color(0xFFFDECEC) to Color(0xFF991B1B)
            DocumentType.DOCX -> Color(0xFFEAF1F8) to Color(0xFF1E3A5F)
            DocumentType.VOICE -> Color(0xFFFEF3C7) to Color(0xFF92400E)
            DocumentType.NOTE -> if (safePageCount == 1) {
                Color(0xFFF1F5F9) to Color(0xFF334155)
            } else {
                Color(0xFFE2EFE8) to Color(0xFF1C382B)
            }
        }
    }

    val rowShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.isDark) 8.dp else 5.dp,
                shape = rowShape,
                ambientColor = palette.shadowColor,
                spotColor = palette.shadowColor
            )
            .clip(rowShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.fileSheetTop, palette.fileSheetBottom)
                )
            )
            .border(
                width = 1.dp,
                color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF0F172A).copy(alpha = 0.09f),
                shape = rowShape
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("file_row_${document.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = pillBg
        ) {
            Text(
                text = badgeLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VellumMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.4.sp
                ),
                color = pillText,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        Text(
            text = document.title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = VellumSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            ),
            color = palette.primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (!compactMode) {
            Text(
                text = document.lastModifiedFormatted,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = VellumSansFamily,
                    fontSize = 11.sp
                ),
                color = palette.secondaryInk,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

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
