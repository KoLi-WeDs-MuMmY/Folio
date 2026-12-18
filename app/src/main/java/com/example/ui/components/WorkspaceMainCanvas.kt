package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Sync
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import com.example.model.FilesViewMode
import com.example.model.FolderNode
import com.example.model.NoteFileItem
import com.example.model.WorkspaceRailTab
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

/**
 * Shared top-bar breadcrumb dropdown positioned immediately to the right of the fixed sidebar toggle.
 */
@Composable
fun FolderBreadcrumbDropdown(
    activeFolder: FolderNode?,
    allFolders: List<FolderNode>,
    folderCounts: Map<String, Int>,
    onSelectFolder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    var isDropdownExpanded by remember { mutableStateOf(false) }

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
                title = activeFolder?.name ?: stringResource(R.string.label_library),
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
            allFolders.forEach { folder ->
                val count = folderCounts[folder.id] ?: 0
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (folder.id == activeFolder?.id) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = palette.primaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = count.toString(),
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
    activeFolder: FolderNode?,
    allFolders: List<FolderNode>,
    allFiles: List<NoteFileItem>,
    folderCounts: Map<String, Int>,
    childFolders: List<FolderNode>,
    visibleFiles: List<NoteFileItem>,
    selectedTag: String?,
    filesViewMode: FilesViewMode,
    frostedIntensity: Float,
    showLiveFolderPreviews: Boolean,
    compactMode: Boolean,
    folderCardWidth: Dp,
    folderCardHeight: Dp,
    onSelectFolder: (String) -> Unit,
    onFolderLongClick: (FolderNode) -> Unit,
    onClearTag: () -> Unit,
    onToggleFilesViewMode: () -> Unit,
    onFileClick: (NoteFileItem) -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    showBottomRightLogo: Boolean = false
) {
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
                    folderCounts = folderCounts,
                    childFolders = childFolders,
                    visibleFiles = visibleFiles,
                    selectedTag = selectedTag,
                    filesViewMode = filesViewMode,
                    frostedIntensity = frostedIntensity,
                    showLiveFolderPreviews = showLiveFolderPreviews,
                    compactMode = compactMode,
                    folderCardWidth = folderCardWidth,
                    folderCardHeight = folderCardHeight,
                    onSelectFolder = onSelectFolder,
                    onFolderLongClick = onFolderLongClick,
                    onClearTag = onClearTag,
                    onToggleFilesViewMode = onToggleFilesViewMode,
                    onFileClick = onFileClick,
                    showBottomRightLogo = showBottomRightLogo
                )
            }
            WorkspaceRailTab.HOME -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.Home,
                    title = "Vellum Studio Home",
                    subtitle = "Your recent archival folios, pinned PDF guides, and studio drafts appear here.",
                    metricLabel = "${allFolders.size} Folders · ${allFiles.size} Notes & PDFs",
                    recentFiles = allFiles.take(4),
                    compactMode = compactMode,
                    onFileClick = onFileClick,
                    onActionClick = onOpenLibrary,
                    actionLabel = "Browse Library",
                    showBottomRightLogo = showBottomRightLogo
                )
            }
            WorkspaceRailTab.SYNC -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.Sync,
                    title = "Connected Sources",
                    subtitle = "Drive, Notion, Slack, and Word mirrors remain aligned with your Vellum folders.",
                    metricLabel = "${allFiles.size} Synced Documents · Up to date",
                    recentFiles = allFiles.take(4),
                    compactMode = compactMode,
                    onFileClick = onFileClick,
                    onActionClick = onOpenLibrary,
                    actionLabel = "Return to Folders",
                    showBottomRightLogo = showBottomRightLogo
                )
            }
            WorkspaceRailTab.INSIGHTS -> {
                val totalPages = remember(allFiles) { allFiles.sumOf { it.pageCount } }
                SecondaryRailOverview(
                    icon = Icons.Outlined.BarChart,
                    title = "Library Cadence",
                    subtitle = "Overview of note volume, indexed PDF pages, and active folder collections.",
                    metricLabel = "${allFiles.size} Files · $totalPages Total Pages",
                    recentFiles = allFiles.take(4),
                    compactMode = compactMode,
                    onFileClick = onFileClick,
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
    activeFolder: FolderNode?,
    folderCounts: Map<String, Int>,
    childFolders: List<FolderNode>,
    visibleFiles: List<NoteFileItem>,
    selectedTag: String?,
    filesViewMode: FilesViewMode,
    frostedIntensity: Float,
    showLiveFolderPreviews: Boolean,
    compactMode: Boolean,
    folderCardWidth: Dp,
    folderCardHeight: Dp,
    onSelectFolder: (String) -> Unit,
    onFolderLongClick: (FolderNode) -> Unit,
    onClearTag: () -> Unit,
    onToggleFilesViewMode: () -> Unit,
    onFileClick: (NoteFileItem) -> Unit,
    showBottomRightLogo: Boolean
) {
    val palette = VellumTheme.palette
    val horizontalPad = if (compactMode) 16.dp else 26.dp

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (compactMode) 156.dp else 185.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = horizontalPad,
            end = horizontalPad,
            top = if (compactMode) 18.dp else 24.dp,
            bottom = 24.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (selectedTag != null) {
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
                            text = "#$selectedTag ×",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                            color = palette.sageActive,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Section 1: Proportional 1.42:1 Frosted Folders
        item(span = { GridItemSpan(maxLineSpan) }, key = "folders_section") {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (childFolders.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.section_folders),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = if (compactMode) 19.sp else 22.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = palette.primaryInk,
                            modifier = Modifier.weight(1f)
                        )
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

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        childFolders.forEachIndexed { index, folder ->
                            FrostedFolderCard(
                                folder = folder,
                                fileCount = folderCounts[folder.id] ?: 0,
                                isHighlighted = index == 0,
                                frostedIntensity = frostedIntensity,
                                showLivePreviews = showLiveFolderPreviews,
                                onClick = { onSelectFolder(folder.id) },
                                onLongClick = { onFolderLongClick(folder) },
                                cardWidth = folderCardWidth,
                                cardHeight = folderCardHeight
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                } else if (activeFolder != null) {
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
                                    text = "Showing notes & PDFs inside this folio",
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
                            if (activeFolder.parentId != null) {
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
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // Section 2 Header: Files + Grid/List toggle
        item(span = { GridItemSpan(maxLineSpan) }, key = "files_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_files),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (compactMode) 19.sp else 22.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onToggleFilesViewMode,
                    modifier = Modifier.testTag("toggle_files_view_mode")
                ) {
                    Icon(
                        imageVector = if (filesViewMode == FilesViewMode.GRID) {
                            Icons.AutoMirrored.Rounded.ViewList
                        } else {
                            Icons.Rounded.GridView
                        },
                        contentDescription = stringResource(R.string.cd_toggle_files_view),
                        tint = palette.secondaryInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Section 2 Content: Large Unclipped Visual Cover Grid (default) or List fallback
        if (visibleFiles.isEmpty()) {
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
                            text = "No notes or PDFs in this view yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedInk
                        )
                    }
                }
            }
        } else if (filesViewMode == FilesViewMode.GRID) {
            items(
                items = visibleFiles,
                key = { it.id }
            ) { file ->
                LargeFileCoverCard(
                    file = file,
                    onClick = { onFileClick(file) }
                )
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }, key = "files_list_table") {
                FilesTableCard(
                    files = visibleFiles,
                    compactMode = compactMode,
                    onFileClick = onFileClick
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

@Composable
private fun SecondaryRailOverview(
    icon: ImageVector,
    title: String,
    subtitle: String,
    metricLabel: String,
    recentFiles: List<NoteFileItem>,
    compactMode: Boolean,
    onFileClick: (NoteFileItem) -> Unit,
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
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            color = Color(0xFFF2F0EB),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        if (recentFiles.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "Quick Access",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryInk,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(recentFiles, key = { "overview_${it.id}" }) { file ->
                LargeFileCoverCard(
                    file = file,
                    onClick = { onFileClick(file) }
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
