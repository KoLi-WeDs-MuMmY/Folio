package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.DocumentType
import com.example.core.settings.AccentPreset
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.ui.theme.AccentOchrePrimary
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumTheme
import kotlin.math.roundToInt

/**
 * Anchored floating 3D options window rendered beside the long-pressed folder or file card
 * (or sidebar tree row). Flips to the left side when near the right edge, clamps cleanly within
 * safe screen bounds, and centers neatly when no anchor bounds are available.
 */
@Composable
fun FloatingItemOptionsPopover(
    anchorRect: Rect?,
    onDismiss: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val palette = VellumTheme.palette
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val safeInsets = WindowInsets.safeDrawing

    BackHandler(onBack = onDismiss)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (palette.isDark) 0.36f else 0.14f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("floating_options_scrim")
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val gapPx = with(density) { 12.dp.toPx() }
        val marginPx = with(density) { 12.dp.toPx() }
        val topSafePx = safeInsets.getTop(density).toFloat() + marginPx
        val bottomSafePx = safeInsets.getBottom(density).toFloat() + marginPx
        val leftSafePx = safeInsets.getLeft(density, layoutDirection).toFloat() + marginPx
        val rightSafePx = safeInsets.getRight(density, layoutDirection).toFloat() + marginPx

        val targetPopoverWidthDp = 292.dp.coerceAtMost(maxWidth - 24.dp)
        val estWidthPx = with(density) { targetPopoverWidthDp.toPx() }

        var measuredSize by remember { mutableStateOf(IntSize.Zero) }
        val popW = if (measuredSize.width > 0) measuredSize.width.toFloat() else estWidthPx
        val popH = if (measuredSize.height > 0) {
            measuredSize.height.toFloat()
        } else {
            with(density) { 360.dp.toPx() }
        }

        val maxAllowedX = (containerWidthPx - rightSafePx - popW).coerceAtLeast(leftSafePx)
        val maxAllowedY = (containerHeightPx - bottomSafePx - popH).coerceAtLeast(topSafePx)

        val (targetX, targetY, anchorIsLeft) = if (anchorRect != null) {
            val rightCandidate = anchorRect.right + gapPx
            val leftCandidate = anchorRect.left - popW - gapPx
            val placeRight = rightCandidate + popW <= containerWidthPx - rightSafePx
            val chosenX = when {
                placeRight -> rightCandidate
                leftCandidate >= leftSafePx -> leftCandidate
                else -> ((containerWidthPx - popW) / 2f)
            }.coerceIn(leftSafePx, maxAllowedX)

            val chosenY = anchorRect.top.coerceIn(topSafePx, maxAllowedY)
            Triple(chosenX, chosenY, placeRight)
        } else {
            Triple(
                ((containerWidthPx - popW) / 2f).coerceIn(leftSafePx, maxAllowedX),
                ((containerHeightPx - popH) / 2f).coerceIn(topSafePx, maxAllowedY),
                true
            )
        }

        val shape = RoundedCornerShape(24.dp)
        val borderColor = if (palette.isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.Black.copy(alpha = 0.10f)
        }

        val maxPanelHeight = with(density) {
            (containerHeightPx - topSafePx - bottomSafePx).coerceAtLeast(220f).toDp()
        }

        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + scaleIn(
                initialScale = 0.90f,
                transformOrigin = TransformOrigin(if (anchorIsLeft) 0.08f else 0.92f, 0.15f),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .offset { IntOffset(targetX.roundToInt(), targetY.roundToInt()) }
                .onSizeChanged { measuredSize = it }
        ) {
            Box(
                modifier = Modifier
                    .width(targetPopoverWidthDp)
                    .heightIn(max = maxPanelHeight)
                    .shadow(
                        elevation = if (palette.isDark) 26.dp else 20.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (palette.isDark) 0.72f else 0.22f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.78f else 0.24f)
                    )
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.islandTop, palette.islandBottom)
                        )
                    )
                    .border(width = 1.dp, color = borderColor, shape = shape)
                    .drawWithContent {
                        drawContent()
                        val r = 24.dp.toPx().coerceAtMost(size.width * 0.35f)
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (palette.isDark) 0.26f else 0.92f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(r, 1.dp.toPx()),
                            end = Offset((size.width - r).coerceAtLeast(r), 1.dp.toPx()),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag(testTag)
            ) {
                content()
            }
        }
    }
}

@Composable
fun FloatingFolderOptionsContent(
    folder: FolderUiModel,
    allFolders: List<FolderUiModel>,
    onSave: (newName: String, newAccentHex: String) -> Unit,
    onNewSubfolder: () -> Unit,
    onCopyFolder: () -> Unit,
    onMoveFolder: (targetParentId: String?) -> Unit,
    onTrashFolder: () -> Unit,
    onRestoreFolder: () -> Unit,
    onDeleteForever: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var folderName by remember(folder.id) { mutableStateOf(folder.name) }
    var folderHex by remember(folder.id) { mutableStateOf(folder.accentColorHex) }
    var showRenameEditor by remember(folder.id) { mutableStateOf(false) }
    var showMoveTargets by remember(folder.id) { mutableStateOf(false) }

    val disallowedMoveIds = remember(folder.id, allFolders) {
        collectDescendantIds(folder.id, allFolders) + folder.id
    }
    val moveCandidates = remember(allFolders, disallowedMoveIds) {
        allFolders.filter { it.id !in disallowedMoveIds && !it.isTrashed }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (folder.isTrashed) {
                        "In Trash · Restore or delete"
                    } else {
                        "${folder.fileCount} ${if (folder.fileCount == 1) "file" else "files"} · Folder options"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("floating_options_close_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.7f))

        if (folder.isTrashed) {
            Button(
                onClick = onRestoreFolder,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sageAccent,
                    contentColor = Color(0xFFF5F5F7)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("folder_restore_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestoreFromTrash,
                    contentDescription = null,
                    tint = Color(0xFFF5F5F7),
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_restore))
            }

            OutlinedButton(
                onClick = onDeleteForever,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("folder_delete_forever_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = null,
                    tint = palette.errorRed,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_delete_forever), color = palette.errorRed)
            }
        } else {
            // 4 compact tint swatches
            PopoverTintRow(
                selectedHex = folderHex,
                onSelectHex = { hex ->
                    folderHex = hex
                    onSave(folderName, hex)
                }
            )

            // Rename toggle / inline input
            if (showRenameEditor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        singleLine = true,
                        label = { Text("Rename") },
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
                            .weight(1f)
                            .testTag("folder_rename_input")
                    )
                    Button(
                        onClick = { onSave(folderName, folderHex) },
                        enabled = folderName.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.sageAccent,
                            contentColor = Color(0xFFF5F5F7)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("folder_save_options_button")
                    ) {
                        Text("Save")
                    }
                }
            } else {
                PopoverActionRow(
                    icon = Icons.Outlined.EditNote,
                    label = "Rename Folder",
                    onClick = { showRenameEditor = true },
                    testTag = "folder_rename_toggle_button"
                )
            }

            // Quick tiles row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PopoverActionTile(
                    icon = Icons.Outlined.CreateNewFolder,
                    label = "Subfolder",
                    onClick = onNewSubfolder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("folder_new_subfolder_button")
                )
                PopoverActionTile(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(R.string.action_copy),
                    onClick = onCopyFolder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("folder_copy_button")
                )
            }

            PopoverActionRow(
                icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                label = if (showMoveTargets) "Hide Move Targets" else "Move to Folder",
                onClick = { showMoveTargets = !showMoveTargets },
                testTag = "folder_move_toggle_button"
            )

            if (showMoveTargets) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PopoverMoveTargetRow(
                        label = "Library Root",
                        isCurrent = folder.parentId == null,
                        icon = Icons.Outlined.FolderSpecial,
                        onClick = { onMoveFolder(null) }
                    )
                    moveCandidates.forEach { target ->
                        PopoverMoveTargetRow(
                            label = target.name,
                            isCurrent = folder.parentId == target.id,
                            icon = Icons.Outlined.Folder,
                            onClick = { onMoveFolder(target.id) }
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.7f))

            PopoverActionRow(
                icon = Icons.Outlined.DeleteOutline,
                label = stringResource(R.string.action_move_to_trash),
                onClick = onTrashFolder,
                isDestructive = true,
                testTag = "folder_delete_button"
            )
        }
    }
}

@Composable
fun FloatingDocumentOptionsContent(
    document: DocumentUiModel,
    allFolders: List<FolderUiModel>,
    onOpenInCanvas: () -> Unit,
    onRenameDocument: (newTitle: String) -> Unit,
    onCopyDocument: () -> Unit,
    onExportDocument: () -> Unit,
    onMoveToFolder: (targetFolderId: String?) -> Unit,
    onTrashDocument: () -> Unit,
    onRestoreDocument: () -> Unit,
    onDeleteForever: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var titleDraft by remember(document.id) { mutableStateOf(document.title) }
    var showRenameEditor by remember(document.id) { mutableStateOf(false) }
    var showMoveTargets by remember(document.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primaryInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val isVoice = document.type == DocumentType.VOICE
                Text(
                    text = when {
                        document.isTrashed && isVoice -> "In Trash · Voice note"
                        document.isTrashed -> "In Trash · ${document.pageCount} pg"
                        isVoice -> "Audio · ${document.lastModifiedFormatted}"
                        else -> "${document.pageCount} ${if (document.pageCount == 1) "pg" else "pgs"} · ${document.lastModifiedFormatted}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("floating_options_close_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.7f))

        if (document.isTrashed) {
            Button(
                onClick = onRestoreDocument,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.sageAccent,
                    contentColor = Color(0xFFF5F5F7)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("doc_restore_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestoreFromTrash,
                    contentDescription = null,
                    tint = Color(0xFFF5F5F7),
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_restore))
            }

            OutlinedButton(
                onClick = onDeleteForever,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("doc_delete_forever_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = null,
                    tint = palette.errorRed,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_delete_forever), color = palette.errorRed)
            }
        } else {
            Button(
                onClick = onOpenInCanvas,
                colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("doc_open_canvas_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = Color(0xFFF5F5F7),
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (document.type == DocumentType.VOICE) "Play Recording" else "Open Note",
                    color = Color(0xFFF5F5F7)
                )
            }

            if (showRenameEditor) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        singleLine = true,
                        label = { Text("Rename") },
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
                            .weight(1f)
                            .testTag("doc_rename_input")
                    )
                    Button(
                        onClick = { onRenameDocument(titleDraft) },
                        enabled = titleDraft.isNotBlank() && titleDraft.trim() != document.title,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.sageAccent,
                            contentColor = Color(0xFFF5F5F7)
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("doc_rename_save_button")
                    ) {
                        Text("Save")
                    }
                }
            } else {
                PopoverActionRow(
                    icon = Icons.Outlined.EditNote,
                    label = "Rename Note",
                    onClick = { showRenameEditor = true },
                    testTag = "doc_rename_toggle_button"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PopoverActionTile(
                    icon = Icons.Outlined.ContentCopy,
                    label = stringResource(R.string.action_copy),
                    onClick = onCopyDocument,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("doc_copy_button")
                )
                PopoverActionTile(
                    icon = Icons.Outlined.Share,
                    label = if (document.type == DocumentType.VOICE) "Export .m4a" else "Export .vlm",
                    onClick = onExportDocument,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("doc_export_button")
                )
            }

            PopoverActionRow(
                icon = Icons.AutoMirrored.Outlined.DriveFileMove,
                label = if (showMoveTargets) "Hide Move Targets" else "Move to Folder",
                onClick = { showMoveTargets = !showMoveTargets },
                testTag = "doc_move_toggle_button"
            )

            if (showMoveTargets) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PopoverMoveTargetRow(
                        label = stringResource(R.string.label_unfiled),
                        isCurrent = document.folderId == null,
                        icon = Icons.Outlined.FolderSpecial,
                        onClick = { onMoveToFolder(null) }
                    )
                    allFolders.filter { !it.isTrashed }.forEach { folder ->
                        PopoverMoveTargetRow(
                            label = folder.name,
                            isCurrent = document.folderId == folder.id,
                            icon = Icons.Outlined.Folder,
                            onClick = { onMoveToFolder(folder.id) }
                        )
                    }
                }
            }

            HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.7f))

            PopoverActionRow(
                icon = Icons.Outlined.DeleteOutline,
                label = stringResource(R.string.action_move_to_trash),
                onClick = onTrashDocument,
                isDestructive = true,
                testTag = "doc_trash_button"
            )
        }
    }
}

@Composable
private fun PopoverTintRow(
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
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { (hex, label, color) ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (selected) palette.selectedRowSurface else Color.Transparent)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) color else palette.cardBorder,
                        shape = CircleShape
                    )
                    .clickable { onSelectHex(hex) }
                    .testTag("folder_tint_${label.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = label,
                            tint = Color(0xFFF5F5F7),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PopoverActionTile(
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
            .background(palette.cardSurface)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.sageActive,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PopoverActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
    testTag: String
) {
    val palette = VellumTheme.palette
    val tint = if (isDestructive) palette.errorRed else palette.sageActive
    val textColor = if (isDestructive) palette.errorRed else palette.primaryInk
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isDestructive) palette.errorRed.copy(alpha = if (palette.isDark) 0.12f else 0.08f)
                else palette.cardSurface
            )
            .border(
                width = 1.dp,
                color = if (isDestructive) palette.errorRed.copy(alpha = 0.28f) else palette.cardBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PopoverMoveTargetRow(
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
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) palette.sageChipBg else palette.recessedWell)
            .border(
                width = 1.dp,
                color = if (isCurrent) palette.sageBorder else palette.cardBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isCurrent) palette.sageActive else palette.secondaryInk,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isCurrent) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = palette.sageActive,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun collectDescendantIds(rootId: String, allFolders: List<FolderUiModel>): Set<String> {
    val byParent = allFolders.groupBy { it.parentId }
    val visited = mutableSetOf<String>()
    val stack = ArrayDeque<String>()
    stack.add(rootId)
    while (stack.isNotEmpty()) {
        val current = stack.removeFirst()
        byParent[current].orEmpty().forEach { child ->
            if (visited.add(child.id)) stack.add(child.id)
        }
    }
    return visited
}
