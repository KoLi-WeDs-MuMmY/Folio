package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.LibraryUiState
import com.example.feature.library.model.LibraryViewMode
import com.example.feature.library.model.WorkspaceRailTab
import com.example.ui.theme.EditorialSerifFamily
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
    allFolders: List<FolderUiModel>,
    allDocumentsCount: Int,
    onSelectAllLibrary: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    var isDropdownExpanded by remember { mutableStateOf(false) }
    val displayTitle = if (currentFolderId == null && isUnfiledSelected) {
        stringResource(R.string.label_unfiled)
    } else {
        currentFolderName
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { isDropdownExpanded = true }
                .padding(horizontal = 8.dp)
                .testTag("folder_breadcrumb_dropdown"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedBreadcrumbTitle(
                title = displayTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primaryInk
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = stringResource(R.string.cd_folder_dropdown),
                tint = palette.secondaryInk,
                modifier = Modifier.size(18.dp)
            )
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
                            text = "All Library",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (currentFolderId == null && !isUnfiledSelected) FontWeight.SemiBold else FontWeight.Normal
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
                            fontWeight = if (currentFolderId == null && isUnfiledSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = palette.primaryInk
                    )
                },
                onClick = {
                    isDropdownExpanded = false
                    onSelectUnfiled()
                }
            )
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
                                    fontWeight = if (folder.id == currentFolderId) FontWeight.SemiBold else FontWeight.Normal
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

@Composable
fun WorkspaceMainCanvas(
    selectedRailTab: WorkspaceRailTab,
    uiState: LibraryUiState,
    settings: VellumSettingsState,
    compactMode: Boolean,
    isUnfiledSelected: Boolean,
    folderCardWidth: Dp,
    folderCardHeight: Dp,
    onSelectFolder: (String?) -> Unit,
    onFolderLongClick: (FolderUiModel) -> Unit,
    onClearTag: () -> Unit,
    onCycleSortOrder: () -> Unit,
    onSetFilesViewMode: (LibraryViewMode) -> Unit,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel) -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    showBottomRightLogo: Boolean = false
) {
    val activeFolder = remember(uiState.currentFolderId, uiState.allFoldersFlat) {
        uiState.currentFolderId?.let { id -> uiState.allFoldersFlat.firstOrNull { it.id == id } }
    }

    AnimatedContent(
        targetState = selectedRailTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "rail_tab_content",
        modifier = modifier.fillMaxSize()
    ) { tab ->
        when (tab) {
            WorkspaceRailTab.KNOWLEDGE_BASE -> {
                LibraryMainContent(
                    activeFolder = activeFolder,
                    uiState = uiState,
                    settings = settings,
                    compactMode = compactMode,
                    isUnfiledSelected = isUnfiledSelected,
                    folderCardWidth = folderCardWidth,
                    folderCardHeight = folderCardHeight,
                    onSelectFolder = onSelectFolder,
                    onFolderLongClick = onFolderLongClick,
                    onClearTag = onClearTag,
                    onCycleSortOrder = onCycleSortOrder,
                    onSetFilesViewMode = onSetFilesViewMode,
                    onDocumentClick = onDocumentClick,
                    onDocumentLongClick = onDocumentLongClick,
                    showBottomRightLogo = showBottomRightLogo
                )
            }
            WorkspaceRailTab.HOME -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.Home,
                    title = "Vellum Studio Home",
                    subtitle = "Your recent archival folios, .vlm ink notebooks, and 3D study models appear here.",
                    metricLabel = "${uiState.allFoldersFlat.size} Folders · ${uiState.allDocumentsCount} Notes",
                    recentDocuments = uiState.recentDocuments,
                    compactMode = compactMode,
                    onDocumentClick = onDocumentClick,
                    onDocumentLongClick = onDocumentLongClick,
                    onActionClick = onOpenLibrary,
                    actionLabel = "Browse Library",
                    showBottomRightLogo = showBottomRightLogo
                )
            }
            WorkspaceRailTab.SYNC -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.Sync,
                    title = settings.cloudProviderStatus,
                    subtitle = "All .vlm archives sync cleanly across your devices (${settings.autoSyncCadence.label}).",
                    metricLabel = "${uiState.allDocumentsCount} Packaged Notes · ${settings.lastBackupLabel}",
                    recentDocuments = uiState.recentDocuments,
                    compactMode = compactMode,
                    onDocumentClick = onDocumentClick,
                    onDocumentLongClick = onDocumentLongClick,
                    onActionClick = onOpenLibrary,
                    actionLabel = "Return to Folders",
                    showBottomRightLogo = showBottomRightLogo
                )
            }
            WorkspaceRailTab.INSIGHTS -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.BarChart,
                    title = "Library Cadence",
                    subtitle = "Overview of packaged .vlm folios, indexed pages, and active study collections.",
                    metricLabel = "${uiState.allDocumentsCount} Notes · ${uiState.totalPagesCount} Total Pages",
                    recentDocuments = uiState.recentDocuments,
                    compactMode = compactMode,
                    onDocumentClick = onDocumentClick,
                    onDocumentLongClick = onDocumentLongClick,
                    onActionClick = onOpenLibrary,
                    actionLabel = "Inspect Library",
                    showBottomRightLogo = showBottomRightLogo
                )
            }
        }
    }
}

@Composable
private fun LibraryMainContent(
    activeFolder: FolderUiModel?,
    uiState: LibraryUiState,
    settings: VellumSettingsState,
    compactMode: Boolean,
    isUnfiledSelected: Boolean,
    folderCardWidth: Dp,
    folderCardHeight: Dp,
    onSelectFolder: (String?) -> Unit,
    onFolderLongClick: (FolderUiModel) -> Unit,
    onClearTag: () -> Unit,
    onCycleSortOrder: () -> Unit,
    onSetFilesViewMode: (LibraryViewMode) -> Unit,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel) -> Unit,
    showBottomRightLogo: Boolean
) {
    val palette = VellumTheme.palette
    val horizontalPad = if (compactMode) 16.dp else 24.dp
    val gridGap = if (compactMode) 16.dp else 28.dp
    var foldersExpanded by rememberSaveable { mutableStateOf(true) }

    val visibleFolders = if (isUnfiledSelected && uiState.currentFolderId == null && uiState.searchQuery.isBlank()) {
        emptyList()
    } else {
        uiState.childFolders
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columnCount = if (compactMode) {
            2
        } else {
            val available = (maxWidth - horizontalPad * 2).coerceAtLeast(360.dp)
            ((available + gridGap) / (196.dp + gridGap)).toInt().coerceIn(2, 4)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = if (compactMode) 18.dp else 22.dp,
                bottom = 26.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(gridGap),
            verticalArrangement = Arrangement.spacedBy(if (compactMode) 18.dp else 24.dp)
        ) {
            if (uiState.selectedTag != null) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "active_tag_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filtered by tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.secondaryInk
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = palette.sageChipBg,
                            modifier = Modifier
                                .border(1.dp, palette.sageBorder, RoundedCornerShape(20.dp))
                                .clickable(onClick = onClearTag)
                                .testTag("active_tag_filter_chip")
                        ) {
                            Text(
                                text = "#${uiState.selectedTag} ×",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                                color = palette.sageActive,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Section 1: Folders (Responsive 4-col landscape / 2-col portrait matching Stitch)
            if (visibleFolders.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "folders_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { foldersExpanded = !foldersExpanded }
                                .padding(end = 10.dp)
                                .testTag("folders_section_toggle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (foldersExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                contentDescription = stringResource(R.string.cd_expand_folder),
                                tint = palette.secondaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.section_folders),
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.primaryInk
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (activeFolder != null) {
                            IconButton(
                                onClick = { onFolderLongClick(activeFolder) },
                                modifier = Modifier.testTag("active_folder_options_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.cd_folder_options),
                                    tint = palette.secondaryInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (foldersExpanded) {
                    itemsIndexed(
                        items = visibleFolders,
                        key = { _, folder -> "folder_${folder.id}" }
                    ) { index, folder ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            FrostedFolderCard(
                                folder = folder,
                                isHighlighted = index == 0,
                                frostedIntensity = if (settings.frostedBlurEnabled) settings.frostedGlassIntensity else 0.25f,
                                showLivePreviews = settings.liveFolderPreviews,
                                onClick = { onSelectFolder(folder.id) },
                                onLongClick = { onFolderLongClick(folder) },
                                cardWidth = folderCardWidth,
                                cardHeight = folderCardHeight
                            )
                        }
                    }
                }
            } else if (activeFolder != null) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "active_folder_banner") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardSurface
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = palette.sageActive,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeFolder.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryInk
                                )
                                Text(
                                    text = if (activeFolder.fileCount == 1) "1 file in this folio" else "${activeFolder.fileCount} files in this folio",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.secondaryInk
                                )
                            }
                            IconButton(
                                onClick = { onFolderLongClick(activeFolder) },
                                modifier = Modifier.testTag("active_folder_options_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.cd_folder_options),
                                    tint = palette.secondaryInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.selectedRowSurface,
                                modifier = Modifier
                                    .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                                    .clickable { onSelectFolder(activeFolder.parentId) }
                            ) {
                                Text(
                                    text = "Up",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primaryInk,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Section 2 Header: Files + Sort Pill + Stitch Dual Grid/List Switcher
            item(span = { GridItemSpan(maxLineSpan) }, key = "files_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUnfiledSelected && uiState.currentFolderId == null) {
                            stringResource(R.string.label_unfiled)
                        } else {
                            stringResource(R.string.section_files)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.primaryInk,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.cardSurface,
                        modifier = Modifier
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                            .clickable(onClick = onCycleSortOrder)
                            .testTag("cycle_sort_order_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort order",
                                tint = palette.secondaryInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = uiState.sortOrder.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                                color = palette.secondaryInk
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    StitchViewModeButton(
                        selected = uiState.viewMode == LibraryViewMode.GRID,
                        icon = Icons.Rounded.GridView,
                        contentDescription = stringResource(R.string.cd_grid_view),
                        onClick = { onSetFilesViewMode(LibraryViewMode.GRID) },
                        testTag = "toggle_files_grid_mode"
                    )

                    StitchViewModeButton(
                        selected = uiState.viewMode == LibraryViewMode.LIST,
                        icon = Icons.AutoMirrored.Rounded.ViewList,
                        contentDescription = stringResource(R.string.cd_list_view),
                        onClick = { onSetFilesViewMode(LibraryViewMode.LIST) },
                        testTag = "toggle_files_list_mode"
                    )
                }
            }

            // Section 2 Content: Stitch Tall Portrait File Cover Cards or List Mode Rows
            if (uiState.documents.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "empty_files") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardSurface
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp, horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No notes or PDFs in this view yet. Tap New Note to start writing.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.mutedInk
                            )
                        }
                    }
                }
            } else if (uiState.viewMode == LibraryViewMode.GRID) {
                itemsIndexed(
                    items = uiState.documents,
                    key = { _, doc -> doc.id }
                ) { _, document ->
                    LargeFileCoverCard(
                        document = document,
                        onClick = { onDocumentClick(document) },
                        onLongClick = { onDocumentLongClick(document) }
                    )
                }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }, key = "files_list_table") {
                    FilesTableCard(
                        documents = uiState.documents,
                        compactMode = compactMode,
                        onDocumentClick = onDocumentClick,
                        onDocumentLongClick = onDocumentLongClick
                    )
                }
            }

            if (showBottomRightLogo) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "portrait_footer_brand") {
                    PortraitWorkspaceFooterMark()
                }
            }
        }
    }
}

@Composable
private fun StitchViewModeButton(
    selected: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = VellumTheme.palette
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .then(
                    if (selected) {
                        Modifier
                            .shadow(
                                elevation = if (palette.isDark) 4.dp else 3.dp,
                                shape = RoundedCornerShape(8.dp),
                                ambientColor = palette.shadowColor,
                                spotColor = palette.shadowColor
                            )
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.cardSurface)
                            .border(
                                width = 1.dp,
                                color = if (palette.isDark) Color.White.copy(alpha = 0.08f) else palette.cardBorder,
                                shape = RoundedCornerShape(8.dp)
                            )
                    } else {
                        Modifier.clip(RoundedCornerShape(8.dp))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) palette.primaryInk else palette.secondaryInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SecondaryRailOverview(
    icon: ImageVector,
    title: String,
    subtitle: String,
    metricLabel: String,
    recentDocuments: List<DocumentUiModel>,
    compactMode: Boolean,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel) -> Unit,
    onActionClick: () -> Unit,
    actionLabel: String,
    showBottomRightLogo: Boolean
) {
    val palette = VellumTheme.palette
    val horizontalPad = if (compactMode) 16.dp else 26.dp

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (compactMode) 156.dp else 185.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compactMode) 16.dp else 24.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactMode) 16.dp else 24.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            FloatingIslandSurface(
                cornerRadius = 18.dp,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.sageChipBg)
                                .border(1.dp, palette.sageBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.sageActive,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = metricLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                            color = palette.sageActive
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    StaggeredWordRevealText(
                        text = title,
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = EditorialSerifFamily),
                        color = palette.primaryInk
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.secondaryInk
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.sageAccent,
                        modifier = Modifier.clickable(onClick = onActionClick)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFF5F5F7),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        if (recentDocuments.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Quick Access",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryInk,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            itemsIndexed(recentDocuments, key = { _, doc -> "overview_${doc.id}" }) { _, doc ->
                LargeFileCoverCard(
                    document = doc,
                    onClick = { onDocumentClick(doc) },
                    onLongClick = { onDocumentLongClick(doc) }
                )
            }
        }

        if (showBottomRightLogo) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "overview_footer_brand") {
                PortraitWorkspaceFooterMark()
            }
        }
    }
}

@Composable
private fun PortraitWorkspaceFooterMark() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .alpha(0.70f),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        VellumFolioLogo(
            size = 20.dp,
            contentDescription = stringResource(R.string.cd_brand_logo)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = EditorialSerifFamily,
                fontWeight = FontWeight.Medium
            ),
            color = VellumTheme.palette.mutedInk
        )
    }
}
