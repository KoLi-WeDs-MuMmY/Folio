package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FileKind
import com.example.model.NoteFileItem
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

@Composable
fun FilesTableCard(
    files: List<NoteFileItem>,
    compactMode: Boolean,
    onFileClick: (NoteFileItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!palette.isDark) {
                    Modifier.shadow(
                        elevation = palette.cardShadowElevation,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = palette.shadowTint.copy(alpha = 0.08f),
                        spotColor = palette.shadowTint.copy(alpha = 0.12f)
                    )
                } else {
                    Modifier
                }
            )
            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(14.dp),
        color = palette.cardSurface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Table Header Row: Name | Modified | Pages
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.railSidebarSurface.copy(alpha = if (palette.isDark) 0.55f else 0.45f))
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.col_name),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.secondaryInk,
                    modifier = Modifier.weight(if (compactMode) 1.7f else 2.1f)
                )
                Text(
                    text = stringResource(R.string.col_modified),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.secondaryInk,
                    modifier = Modifier.weight(0.95f)
                )
                Text(
                    text = stringResource(R.string.col_pages),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.secondaryInk,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.75f)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = palette.cardBorder)

            if (files.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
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
                files.forEachIndexed { index, file ->
                    FileTableRow(
                        file = file,
                        compactMode = compactMode,
                        onClick = { onFileClick(file) }
                    )
                    if (index < files.lastIndex) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = palette.cardBorder.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileTableRow(
    file: NoteFileItem,
    compactMode: Boolean,
    onClick: () -> Unit
) {
    val palette = VellumTheme.palette
    val icon = when (file.kind) {
        FileKind.PDF -> Icons.Outlined.PictureAsPdf
        FileKind.DOCX -> Icons.Outlined.Description
        FileKind.NOTE -> Icons.Outlined.EditNote
    }
    val pagesLabel = if (file.pageCount == 1) "1 pg" else "${file.pageCount} pgs"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("file_row_${file.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(if (compactMode) 1.7f else 2.1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (file.kind == FileKind.NOTE) palette.sageActive else palette.secondaryInk,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = file.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = file.modifiedRelative,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = VellumMonoFamily,
                fontSize = 11.5.sp
            ),
            color = palette.secondaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.95f)
        )

        Box(
            modifier = Modifier.weight(0.75f),
            contentAlignment = Alignment.CenterEnd
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = palette.sageChipBg,
                modifier = Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(6.dp))
            ) {
                Text(
                    text = pagesLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = VellumMonoFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.sageActive,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
