package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FileOpen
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.database.PageTemplate
import com.example.core.settings.AccentPreset
import com.example.ui.theme.AccentOchrePrimary
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumTheme

/**
 * Unified bottom-anchored ModalBottomSheet shell with 28.dp top rounded corners,
 * top specular border highlight, and 36.dp x 4.dp drag handle pill.
 * Used exclusively for "+ New" item creation and "Empty Trash" confirmation.
 * (Folder/file long-press actions live in FloatingItemOptionsPopover beside the pressed card.)
 */
@Composable
private fun VellumBottomSheetShell(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    FrostedFloatingDialog(
        onDismiss = onDismiss,
        maxWidth = 520.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp)
        ) {
            content()
        }
    }
}

@Composable
fun CreateItemBottomSheet(
    activeFolderName: String,
    defaultTemplate: PageTemplate,
    defaultAccentHex: String,
    initialModeFolder: Boolean = false,
    onQuickScratchpad: () -> Unit,
    onImportVlmClick: () -> Unit,
    onCreateFolder: (name: String, accentColorHex: String) -> Unit,
    onCreateNote: (title: String, template: PageTemplate, canvasMode: com.example.core.vlm.VlmCanvasMode) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var isCreatingNote by remember(initialModeFolder) { mutableStateOf(!initialModeFolder) }
    var titleInput by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(defaultTemplate) }
    var selectedCanvasMode by remember { mutableStateOf(com.example.core.vlm.VlmCanvasMode.PAGED) }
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
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = EditorialSerifFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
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
                    text = "Canvas Type (set once on creation)",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryInk
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val pagedSelected = selectedCanvasMode == com.example.core.vlm.VlmCanvasMode.PAGED
                    val infiniteSelected = selectedCanvasMode == com.example.core.vlm.VlmCanvasMode.INFINITE
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (pagedSelected) palette.sageChipBg else palette.cardSurface)
                            .border(
                                width = if (pagedSelected) 1.5.dp else 1.dp,
                                color = if (pagedSelected) palette.sageBorder else palette.cardBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedCanvasMode = com.example.core.vlm.VlmCanvasMode.PAGED }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("create_mode_paged_card"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Paged Sheet",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (pagedSelected) palette.primaryInk else palette.secondaryInk
                        )
                        Text(
                            text = "Multi-page, custom px & flip",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryInk
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (infiniteSelected) palette.sageChipBg else palette.cardSurface)
                            .border(
                                width = if (infiniteSelected) 1.5.dp else 1.dp,
                                color = if (infiniteSelected) palette.sageBorder else palette.cardBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedCanvasMode = com.example.core.vlm.VlmCanvasMode.INFINITE }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("create_mode_infinite_card"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "∞ Infinite Canvas",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (infiniteSelected) palette.primaryInk else palette.secondaryInk
                        )
                        Text(
                            text = "Limitless pan & zoom board",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryInk
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Paper Template",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryInk
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PageTemplate.entries.forEach { tmpl ->
                        val selected = selectedTemplate == tmpl
                        val label = tmpl.name
                            .replace('_', ' ')
                            .lowercase()
                            .split(' ')
                            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) palette.sageChipBg else palette.cardSurface)
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.sageBorder else palette.cardBorder,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedTemplate = tmpl }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                .testTag("template_card_${tmpl.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val lineColor = if (selected) {
                                palette.sageActive.copy(alpha = 0.52f)
                            } else {
                                palette.secondaryInk.copy(alpha = 0.28f)
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (palette.isDark) Color(0xFF0E1015) else Color(0xFFFFFFFF))
                                    .border(
                                        width = 0.75.dp,
                                        color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                            ) {
                                when (tmpl) {
                                    PageTemplate.RULED -> {
                                        val step = size.height / 5f
                                        for (i in 1..4) {
                                            val y = i * step
                                            drawLine(
                                                color = lineColor,
                                                start = Offset(6.dp.toPx(), y),
                                                end = Offset(size.width - 6.dp.toPx(), y),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }
                                    }
                                    PageTemplate.GRID -> {
                                        val stepY = size.height / 4f
                                        val stepX = size.width / 5f
                                        for (i in 1..3) {
                                            val y = i * stepY
                                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 0.75.dp.toPx())
                                        }
                                        for (j in 1..4) {
                                            val x = j * stepX
                                            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 0.75.dp.toPx())
                                        }
                                    }
                                    PageTemplate.NARROW_RULED -> {
                                        val step = size.height / 8f
                                        for (i in 1..7) {
                                            val y = i * step
                                            drawLine(
                                                color = lineColor,
                                                start = Offset(6.dp.toPx(), y),
                                                end = Offset(size.width - 6.dp.toPx(), y),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }
                                    }
                                    PageTemplate.CORNELL -> {
                                        val step = size.height / 5f
                                        for (i in 1..4) {
                                            val y = i * step
                                            drawLine(
                                                color = lineColor,
                                                start = Offset(size.width * 0.38f, y),
                                                end = Offset(size.width - 6.dp.toPx(), y),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }
                                        drawLine(
                                            color = lineColor,
                                            start = Offset(size.width * 0.38f, 4.dp.toPx()),
                                            end = Offset(size.width * 0.38f, size.height - 4.dp.toPx()),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                    }
                                    PageTemplate.CHECKLIST -> {
                                        val step = size.height / 4f
                                        val boxSize = 5.dp.toPx()
                                        for (i in 1..3) {
                                            val y = i * step
                                            drawRect(
                                                color = lineColor,
                                                topLeft = Offset(7.dp.toPx(), y - boxSize / 2f),
                                                size = androidx.compose.ui.geometry.Size(boxSize, boxSize),
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
                                            )
                                            drawLine(
                                                color = lineColor,
                                                start = Offset(16.dp.toPx(), y),
                                                end = Offset(size.width - 6.dp.toPx(), y),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }
                                    }
                                    PageTemplate.ISOMETRIC -> {
                                        val step = size.width / 4f
                                        var x = -size.height
                                        while (x < size.width + size.height) {
                                            drawLine(lineColor, Offset(x, 0f), Offset(x + size.height * 0.8f, size.height), 0.75.dp.toPx())
                                            drawLine(lineColor, Offset(x, 0f), Offset(x - size.height * 0.8f, size.height), 0.75.dp.toPx())
                                            x += step
                                        }
                                    }
                                    PageTemplate.DOTTED -> {
                                        val stepY = size.height / 4f
                                        val stepX = size.width / 5f
                                        for (i in 1..3) {
                                            for (j in 1..4) {
                                                drawCircle(
                                                    color = lineColor,
                                                    radius = 1.4.dp.toPx(),
                                                    center = Offset(j * stepX, i * stepY)
                                                )
                                            }
                                        }
                                    }
                                    PageTemplate.BLANK -> Unit
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) palette.primaryInk else palette.secondaryInk,
                                maxLines = 1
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
                        onCreateNote(titleInput, selectedTemplate, selectedCanvasMode)
                    } else {
                        onCreateFolder(titleInput, selectedAccentHex)
                    }
                },
                enabled = titleInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sageAccent,
                    contentColor = Color(0xFFF5F5F7)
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
fun TrashConfirmBottomSheet(
    trashedCount: Int,
    onConfirmEmpty: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    VellumBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.action_empty_trash),
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                        color = palette.primaryInk
                    )
                    Text(
                        text = "Permanently remove $trashedCount item${if (trashedCount == 1) "" else "s"} from Trash. This cannot be undone.",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("Cancel", color = palette.primaryInk)
                }
                Button(
                    onClick = onConfirmEmpty,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.errorRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("confirm_empty_trash_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteForever,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Empty")
                }
            }
        }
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
                            tint = Color(0xFFF5F5F7),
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
