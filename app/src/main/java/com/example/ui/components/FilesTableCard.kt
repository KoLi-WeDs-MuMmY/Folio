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
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = palette.shadowTint.copy(alpha = 0.08f),
                spotColor = palette.shadowTint.copy(alpha = 0.12f)
            )
            .border(1.dp, palette.hairlineRule, RoundedCornerShape(14.dp))
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        shape = RoundedCornerShape(14.dp),
        color = palette.workspaceSurface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Table Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.sidebarSurface.copy(alpha = 0.45f))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.col_name),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.secondaryInk,
                    modifier = Modifier.weight(if (compactMode) 1.35f else 1.25f)
                )
                Text(
                    text = stringResource(R.string.col_added_by),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.secondaryInk,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(thickness = 1.dp, color = palette.hairlineRule)

            if (files.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 34.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No notes or files match this filter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.tertiaryInk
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
                            color = palette.hairlineRule.copy(alpha = 0.7f),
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .testTag("file_row_${file.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.weight(if (compactMode) 1.35f else 1.25f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (file.kind == FileKind.NOTE) palette.sageAccent else palette.secondaryInk,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (compactMode) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = file.updatedAt,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                        color = palette.tertiaryInk,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OwnerAvatarBadge(
                initials = file.avatarInitials,
                style = file.avatarStyle
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = file.addedByEmail,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
