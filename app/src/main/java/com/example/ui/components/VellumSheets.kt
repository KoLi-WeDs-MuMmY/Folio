package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.PageTemplate
import com.example.core.settings.AccentPreset
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.ui.theme.AccentOchrePrimary
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumTheme

/**
 * Unified bottom-anchored ModalBottomSheet shell with 28.dp top rounded corners,
 * #121418 surface, top specular border highlight, and 36.dp x 4.dp drag handle pill.
 * Zero AlertDialogs or centered popups anywhere in Vellum.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VellumBottomSheetShell(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = VellumTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bottomSheetSurface,
        contentColor = palette.primaryInk,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        shape = sheetShape,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val r = 28.dp.toPx().coerceAtMost(size.width * 0.3f)
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.75f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(r, 1.dp.toPx()),
                        end = Offset((size.width - r).coerceAtLeast(r), 1.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.24f) else palette.cardBorder
                        )
                )
            }
            content()
        }
    }
}

@Composable
fun CreateItemBottomSheet(
    activeFolderName: String,
    defaultTemplate: PageTemplate,
    defaultAccentHex: String,
    onQuickScratchpad: () -> Unit,
    onImportVlmClick: () -> Unit,
    onCreateFolder: (name: String, accentColorHex: String) -> Unit,
    onCreateNote: (title: String, template: PageTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var isCreatingNote by remember { mutableStateOf(true) }
    var titleInput by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(defaultTemplate) }
    var selectedAccentHex by remember { mutableStateOf(defaultAccentHex) }

    VellumBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add to $activeFolderName",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                        color = palette.primaryInk
                    )
                    Text(
                        text = "Jump straight into ink, create a folio, or open a .vlm file",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.secondaryInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1-Tap Quick-Capture Scratchpad + Import .vlm row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onQuickScratchpad,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_scratchpad_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = null,
                        tint = palette.sageActive,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_quick_scratchpad),
                        color = palette.primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onImportVlmClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("import_vlm_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileOpen,
                        contentDescription = null,
                        tint = palette.sageActive,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open .vlm",
                        color = palette.primaryInk,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeChip(
                    selected = isCreatingNote,
                    icon = Icons.Outlined.EditNote,
                    label = "New Note",
                    onClick = { isCreatingNote = true },
                    modifier = Modifier.weight(1f).testTag("create_mode_note")
                )
                ModeChip(
                    selected = !isCreatingNote,
                    icon = Icons.Outlined.CreateNewFolder,
                    label = "New Folder",
                    onClick = { isCreatingNote = false },
                    modifier = Modifier.weight(1f).testTag("create_mode_folder")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                singleLine = true,
                label = { Text(if (isCreatingNote) "Note title" else "Folder name") },
                placeholder = { Text(if (isCreatingNote) "Organic Chemistry Lecture 4" else "Design Reviews") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.sageAccent,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedLabelColor = palette.sageActive,
                    unfocusedLabelColor = palette.secondaryInk,
                    focusedTextColor = palette.primaryInk,
                    unfocusedTextColor = palette.primaryInk
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_title_input")
            )

            if (isCreatingNote) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Paper Template",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryInk
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PageTemplate.entries.forEach { tmpl ->
                        val selected = selectedTemplate == tmpl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.sageChipBg else palette.cardSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.sageBorder else palette.cardBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedTemplate = tmpl },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tmpl.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.primaryInk else palette.secondaryInk
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Frosted Pocket Tint",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryInk
                )
                Spacer(modifier = Modifier.height(10.dp))
                FolderAccentHexPickerRow(
                    selectedHex = selectedAccentHex,
                    onSelectHex = { selectedAccentHex = it }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    if (isCreatingNote) {
                        onCreateNote(titleInput, selectedTemplate)
                    } else {
                        onCreateFolder(titleInput, selectedAccentHex)
                    }
                },
                enabled = titleInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sageAccent,
                    contentColor = Color(0xFFF2F0EB)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("create_confirm_button")
            ) {
                Text(
                    text = if (isCreatingNote) "Create & Open Note" else "Create Folder",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
fun FolderOptionsBottomSheet(
    folder: FolderUiModel,
    onSave: (newName: String, newAccentHex: String) -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var folderName by remember(folder.id) { mutableStateOf(folder.name) }
    var folderHex by remember(folder.id) { mutableStateOf(folder.accentColorHex) }

    VellumBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cd_folder_options),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                        color = palette.primaryInk
                    )
                    Text(
                        text = "Rename, re-tint, or remove this folder",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.secondaryInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = folderName,
                onValueChange = { folderName = it },
                singleLine = true,
                label = { Text("Folder name") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.sageAccent,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedLabelColor = palette.sageActive,
                    unfocusedLabelColor = palette.secondaryInk,
                    focusedTextColor = palette.primaryInk,
                    unfocusedTextColor = palette.primaryInk
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("folder_rename_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Folder Tint",
                style = MaterialTheme.typography.labelLarge,
                color = palette.secondaryInk
            )
            Spacer(modifier = Modifier.height(10.dp))
            FolderAccentHexPickerRow(
                selectedHex = folderHex,
                onSelectHex = { folderHex = it }
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = { onSave(folderName, folderHex) },
                enabled = folderName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sageAccent,
                    contentColor = Color(0xFFF2F0EB)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("folder_save_options_button")
            ) {
                Text(
                    text = "Save Folder Changes",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onDeleteFolder,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("folder_delete_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = AccentTerracottaPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Delete Folder & Contents",
                    color = AccentTerracottaPrimary
                )
            }
        }
    }
}

@Composable
fun DocumentActionsBottomSheet(
    document: DocumentUiModel,
    allFolders: List<FolderUiModel>,
    onOpenInCanvas: () -> Unit,
    onMoveToFolder: (targetFolderId: String?) -> Unit,
    onDeleteDocument: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    VellumBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = document.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                        color = palette.primaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${document.pageCount} pg · Modified ${document.lastModifiedFormatted}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.secondaryInk
                    )
                }
            }

            Button(
                onClick = onOpenInCanvas,
                colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = Color(0xFFF2F0EB),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open in Note Canvas", color = Color(0xFFF2F0EB))
            }

            Text(
                text = "Move to Folder",
                style = MaterialTheme.typography.labelLarge,
                color = palette.secondaryInk,
                modifier = Modifier.padding(top = 4.dp)
            )

            // Root option
            MoveTargetRow(
                label = "All Library (Root)",
                isCurrent = document.folderId == null,
                icon = Icons.Outlined.FolderSpecial,
                onClick = { onMoveToFolder(null) }
            )

            allFolders.forEach { folder ->
                MoveTargetRow(
                    label = folder.name,
                    isCurrent = document.folderId == folder.id,
                    icon = Icons.Outlined.Folder,
                    onClick = { onMoveToFolder(folder.id) }
                )
            }

            OutlinedButton(
                onClick = onDeleteDocument,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = AccentTerracottaPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Note", color = AccentTerracottaPrimary)
            }
        }
    }
}

@Composable
private fun MoveTargetRow(
    label: String,
    isCurrent: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val palette = VellumTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCurrent) palette.sageChipBg else palette.cardSurface)
            .border(
                width = 1.dp,
                color = if (isCurrent) palette.sageBorder else palette.cardBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isCurrent) palette.sageActive else palette.secondaryInk,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = palette.primaryInk,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = if (isCurrent) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.DriveFileMove,
            contentDescription = null,
            tint = if (isCurrent) palette.sageActive else palette.mutedInk,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun FolderAccentHexPickerRow(
    selectedHex: String,
    onSelectHex: (String) -> Unit
) {
    val palette = VellumTheme.palette
    val options = listOf(
        Triple(AccentPreset.SAGE.hex, "Sage", AccentSagePrimary),
        Triple(AccentPreset.SLATE_BLUE.hex, "Slate", AccentSlateBluePrimary),
        Triple(AccentPreset.WARM_OCHRE.hex, "Ochre", AccentOchrePrimary),
        Triple(AccentPreset.TERRACOTTA.hex, "Clay", AccentTerracottaPrimary)
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { (hex, label, color) ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) palette.selectedRowSurface else palette.cardSurface)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) color else palette.cardBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectHex(hex) }
                    .padding(horizontal = 8.dp)
                    .testTag("folder_tint_${label.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(color),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color(0xFFF2F0EB),
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = palette.primaryInk,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ModeChip(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.sageChipBg else palette.cardSurface)
            .border(
                width = 1.dp,
                color = if (selected) palette.sageBorder else palette.cardBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.sageActive else palette.secondaryInk,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) palette.primaryInk else palette.secondaryInk
        )
    }
}
