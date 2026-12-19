package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.R
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.data.LibraryWebCacheManager
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.LibraryFilterChip
import com.example.feature.library.model.LibraryUiState
import com.example.feature.library.model.LibraryViewMode
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

/**
 * Shared top-bar breadcrumb dropdown positioned immediately to the right of the fixed sidebar toggle.
 */
@Composable
fun FolderBreadcrumbDropdown(
    currentFolderName: String,
    currentFolderId: String?,
    isUnfiledSelected: Boolean,
    isTrashSelected: Boolean,
    allFolders: List<FolderUiModel>,
    allDocumentsCount: Int,
    trashedCount: Int,
    onSelectAllLibrary: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectTrash: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    var isDropdownExpanded by remember { mutableStateOf(false) }
    val displayTitle = when {
        currentFolderId == null && isTrashSelected -> stringResource(R.string.label_trash)
        currentFolderId == null && isUnfiledSelected -> stringResource(R.string.label_unfiled)
        else -> currentFolderName
    }
    val activeFolderAccent = remember(currentFolderId, allFolders, palette.sageActive) {
        val hex = allFolders.firstOrNull { it.id == currentFolderId }?.accentColorHex
        if (hex != null) runCatching { Color(hex.toColorInt()) }.getOrElse { palette.sageActive }
        else palette.sageActive
    }
    val wellBg = if (palette.isDark) Color(0xFF090B0E) else Color(0xFFE6ECF3)
    val pillShape = RoundedCornerShape(14.dp)

    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        Box(
            modifier = Modifier
                .height(48.dp)
                .clip(pillShape)
                .clickable { isDropdownExpanded = true }
                .testTag("folder_breadcrumb_dropdown"),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(pillShape)
                    .background(wellBg.copy(alpha = if (palette.isDark) 0.9f else 0.92f))
                    .border(
                        width = 1.dp,
                        color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
                        shape = pillShape
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isTrashSelected && currentFolderId == null) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = palette.errorRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(activeFolderAccent)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                AnimatedBreadcrumbTitle(
                    title = displayTitle,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primaryInk
                )
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_folder_dropdown),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        DropdownMenu(
            expanded = isDropdownExpanded,
            onDismissRequest = { isDropdownExpanded = false },
            containerColor = palette.cardSurface
        ) {
            DropdownMenuItem(
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_library),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (currentFolderId == null && !isUnfiledSelected && !isTrashSelected) {
                                    FontWeight.SemiBold
                                } else {
                                    FontWeight.Normal
                                }
                            ),
                            color = palette.primaryInk
                        )
                        Text(
                            text = allDocumentsCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = palette.secondaryInk
                        )
                    }
                },
                onClick = {
                    isDropdownExpanded = false
                    onSelectAllLibrary()
                }
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.label_unfiled),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (currentFolderId == null && isUnfiledSelected && !isTrashSelected) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            }
                        ),
                        color = palette.primaryInk
                    )
                },
                onClick = {
                    isDropdownExpanded = false
                    onSelectUnfiled()
                }
            )
            DropdownMenuItem(
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_trash),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isTrashSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isTrashSelected) palette.errorRed else palette.primaryInk
                        )
                        Text(
                            text = trashedCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = palette.secondaryInk
                        )
                    }
                },
                onClick = {
                    isDropdownExpanded = false
                    onSelectTrash()
                }
            )
            if (allFolders.isNotEmpty()) {
                HorizontalDivider(color = palette.cardBorder, modifier = Modifier.padding(vertical = 4.dp))
            }
            allFolders.forEach { folder ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (folder.id == currentFolderId && !isTrashSelected) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Normal
                                    }
                                ),
                                color = palette.primaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = folder.fileCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                                color = palette.secondaryInk
                            )
                        }
                    },
                    onClick = {
                        isDropdownExpanded = false
                        onSelectFolder(folder.id)
                    }
                )
            }
        }
    }
}

/**
 * Sole workspace canvas hosting the offline VellumLibraryWebViewPane with live Room snapshots,
 * Trash support, 3-stage touch gestures, and cross-boundary drag-and-drop callbacks.
 */
@Composable
fun WorkspaceMainCanvas(
    uiState: LibraryUiState,
    settings: VellumSettingsState,
    cacheManager: LibraryWebCacheManager,
    webSnapshot: LibraryWebCacheManager.SnapshotBuildResult?,
    onSelectFolder: (String?) -> Unit,
    onFolderLongClick: (FolderUiModel, Rect?) -> Unit,
    onClearTag: () -> Unit,
    onEmptyTrash: () -> Unit,
    onCycleSortOrder: () -> Unit,
    onSetFilesViewMode: (LibraryViewMode) -> Unit,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel, Rect?) -> Unit,
    onDropItemOnFolder: (itemType: String, itemId: String, targetFolderId: String) -> Unit,
    onExternalDragMove: (itemType: String, itemId: String, rootPos: Offset) -> Unit,
    onExternalDragEnd: (itemType: String, itemId: String, rootPos: Offset) -> Unit,
    onExternalDragCancel: () -> Unit,
    onWebReady: () -> Unit,
    onQuickNoteClick: () -> Unit = {},
    onVoiceNoteClick: () -> Unit = {},
    onImportClick: () -> Unit = {},
    onAskAiClick: () -> Unit = {},
    onSelectFilterChip: (LibraryFilterChip) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            QuickToolsStrip(
                onQuickNoteClick = onQuickNoteClick,
                onVoiceNoteClick = onVoiceNoteClick,
                onImportClick = onImportClick,
                onAskAiClick = onAskAiClick
            )
            LibraryFilterChipsRow(
                activeChip = uiState.activeFilterChip,
                onSelectChip = onSelectFilterChip
            )
        }

        VellumLibraryWebViewPane(
            isAmoledDark = settings.isAmoledDark,
            cacheManager = cacheManager,
            snapshotResult = webSnapshot,
            onOpenFolder = onSelectFolder,
            onFolderLongPress = { folderId, rect ->
                (uiState.allFoldersFlat + uiState.trashedFolders)
                    .firstOrNull { it.id == folderId }
                    ?.let { onFolderLongClick(it, rect) }
            },
            onOpenDocument = { docId ->
                val activeDoc = uiState.documents.firstOrNull { it.id == docId }
                if (activeDoc != null) {
                    onDocumentClick(activeDoc)
                } else {
                    // Tapping a trashed document opens its Restore / Delete Permanently options
                    uiState.trashedDocuments.firstOrNull { it.id == docId }?.let { onDocumentLongClick(it, null) }
                }
            },
            onDocumentLongPress = { docId, rect ->
                (uiState.documents + uiState.trashedDocuments)
                    .firstOrNull { it.id == docId }
                    ?.let { onDocumentLongClick(it, rect) }
            },
            onSetFilesViewMode = onSetFilesViewMode,
            onCycleSortOrder = onCycleSortOrder,
            onClearTag = onClearTag,
            onEmptyTrash = onEmptyTrash,
            onDropItemOnFolder = onDropItemOnFolder,
            onExternalDragMove = onExternalDragMove,
            onExternalDragEnd = onExternalDragEnd,
            onExternalDragCancel = onExternalDragCancel,
            onWebReady = onWebReady,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}
