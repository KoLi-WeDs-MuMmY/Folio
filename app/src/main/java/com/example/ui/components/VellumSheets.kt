package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FileKind
import com.example.model.FolderNode
import com.example.model.FolderTint
import com.example.model.NoteFileItem
import com.example.ui.theme.AccentOchrePrimary
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

/**
 * Unified bottom-anchored ModalBottomSheet shell with 28.dp top rounded corners,
 * #121418 surface, top specular border highlight, and 36.dp x 4.dp drag handle pill.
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
            // Centered 36.dp x 4.dp drag handle pill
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotePreviewBottomSheet(
    file: NoteFileItem,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val kindIcon = when (file.kind) {
        FileKind.PDF -> Icons.Outlined.PictureAsPdf
        FileKind.DOCX -> Icons.Outlined.Description
        FileKind.NOTE -> Icons.Outlined.EditNote
    }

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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.sageChipBg,
                    modifier = Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(8.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = kindIcon,
                            contentDescription = null,
                            tint = palette.sageActive,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${file.kind.name} · ${file.pageCount} pages",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                            color = palette.sageActive
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Modified ${file.modifiedRelative}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                    color = palette.secondaryInk
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_preview_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = palette.secondaryInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            StaggeredWordRevealText(
                text = file.previewHeading,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = EditorialSerifFamily,
                    fontSize = 26.sp,
                    lineHeight = 32.sp
                ),
                color = palette.primaryInk
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = file.name,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                color = palette.mutedInk
            )

            Spacer(modifier = Modifier.height(16.dp))

            FloatingIslandSurface(
                cornerRadius = 16.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = file.previewSummary,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.primaryInk
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(palette.cardBorder)
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    file.previewSections.forEachIndexed { idx, section ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically { (idx + 1) * 12 }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(palette.sageActive)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = section,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.secondaryInk
                                )
                            }
                        }
                    }
                }
            }

            if (file.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    file.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.cardSurface,
                            modifier = Modifier.border(1.dp, palette.cardBorder, RoundedCornerShape(20.dp))
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                                color = palette.secondaryInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateItemBottomSheet(
    activeFolderName: String,
    onCreateFolder: (String, FolderTint) -> Unit,
    onCreateNote: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var isCreatingNote by remember { mutableStateOf(true) }
    var titleInput by remember { mutableStateOf("") }
    var summaryInput by remember { mutableStateOf("") }
    var selectedTint by remember { mutableStateOf(FolderTint.SAGE) }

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
                        text = "Create a new note or nested folder",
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
                placeholder = { Text(if (isCreatingNote) "Architecture-Sketch" else "Design Reviews") },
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
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = summaryInput,
                    onValueChange = { summaryInput = it },
                    minLines = 2,
                    maxLines = 3,
                    label = { Text("Opening summary (optional)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.sageAccent,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedLabelColor = palette.sageActive,
                        unfocusedLabelColor = palette.secondaryInk,
                        focusedTextColor = palette.primaryInk,
                        unfocusedTextColor = palette.primaryInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Frosted Pocket Tint",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryInk
                )
                Spacer(modifier = Modifier.height(10.dp))
                FolderTintPickerRow(
                    selectedTint = selectedTint,
                    onSelectTint = { selectedTint = it }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = {
                    if (isCreatingNote) {
                        onCreateNote(titleInput, summaryInput)
                    } else {
                        onCreateFolder(titleInput, selectedTint)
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
                    text = if (isCreatingNote) "Create Note" else "Create Folder",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
fun FolderOptionsBottomSheet(
    folder: FolderNode,
    onSave: (String, FolderTint) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var folderName by remember(folder.id) { mutableStateOf(folder.name) }
    var folderTint by remember(folder.id) { mutableStateOf(folder.tint) }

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
                        text = "Rename or adjust the frosted pocket glass color",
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
            FolderTintPickerRow(
                selectedTint = folderTint,
                onSelectTint = { folderTint = it }
            )

            Spacer(modifier = Modifier.height(22.dp))

            Button(
                onClick = { onSave(folderName, folderTint) },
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
        }
    }
}

@Composable
private fun FolderTintPickerRow(
    selectedTint: FolderTint,
    onSelectTint: (FolderTint) -> Unit
) {
    val palette = VellumTheme.palette
    val options = listOf(
        Triple(FolderTint.SAGE, "Sage", AccentSagePrimary),
        Triple(FolderTint.SLATE_BLUE, "Slate", AccentSlateBluePrimary),
        Triple(FolderTint.AMBER, "Ochre", AccentOchrePrimary),
        Triple(FolderTint.TERRACOTTA, "Clay", AccentTerracottaPrimary)
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { (tint, label, color) ->
            val selected = selectedTint == tint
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
                    .clickable { onSelectTint(tint) }
                    .padding(horizontal = 8.dp)
                    .testTag("folder_tint_${tint.name.lowercase()}"),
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
