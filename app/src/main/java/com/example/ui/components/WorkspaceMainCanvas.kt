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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FolderNode
import com.example.model.NoteFileItem
import com.example.model.WorkspaceRailTab
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

@Composable
fun WorkspaceMainCanvas(
    selectedRailTab: WorkspaceRailTab,
    activeFolder: FolderNode?,
    allFolders: List<FolderNode>,
    childFolders: List<FolderNode>,
    visibleFiles: List<NoteFileItem>,
    selectedTag: String?,
    compactMode: Boolean,
    folderCardWidth: Dp,
    onSelectFolder: (String) -> Unit,
    onClearTag: () -> Unit,
    onFileClick: (NoteFileItem) -> Unit,
    onOpenKnowledgeBase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette

    AnimatedContent(
        targetState = selectedRailTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "rail_tab_content",
        modifier = modifier
            .fillMaxSize()
            .background(palette.workspaceSurface)
    ) { tab ->
        when (tab) {
            WorkspaceRailTab.KNOWLEDGE_BASE -> {
                KnowledgeBaseMainContent(
                    activeFolder = activeFolder,
                    allFolders = allFolders,
                    childFolders = childFolders,
                    visibleFiles = visibleFiles,
                    selectedTag = selectedTag,
                    compactMode = compactMode,
                    folderCardWidth = folderCardWidth,
                    onSelectFolder = onSelectFolder,
                    onClearTag = onClearTag,
                    onFileClick = onFileClick
                )
            }
            WorkspaceRailTab.HOME -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.Home,
                    title = "Vellum Studio Home",
                    subtitle = "Your recent archival folios, pinned PDF guides, and studio drafts appear here.",
                    metricLabel = "${allFolders.size} Folios · ${visibleFiles.size} Open Docs",
                    recentFiles = visibleFiles.take(3),
                    onFileClick = onFileClick,
                    onActionClick = onOpenKnowledgeBase,
                    actionLabel = "Browse Knowledge Base"
                )
            }
            WorkspaceRailTab.SYNC -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.Sync,
                    title = "Connected Sources",
                    subtitle = "Drive, Notion, Slack, and Word mirrors remain aligned with your Vellum folders.",
                    metricLabel = "Last snapshot synced 2m ago",
                    recentFiles = visibleFiles.take(2),
                    onFileClick = onFileClick,
                    onActionClick = onOpenKnowledgeBase,
                    actionLabel = "Return to Folders"
                )
            }
            WorkspaceRailTab.INSIGHTS -> {
                SecondaryRailOverview(
                    icon = Icons.Outlined.BarChart,
                    title = "Library Cadence",
                    subtitle = "Track annotation volume, folder distribution, and active collaborators across teams.",
                    metricLabel = "30 Total Files · 4 Active Contributors",
                    recentFiles = visibleFiles.take(3),
                    onFileClick = onFileClick,
                    onActionClick = onOpenKnowledgeBase,
                    actionLabel = "Inspect Knowledge Base"
                )
            }
        }
    }
}

@Composable
private fun KnowledgeBaseMainContent(
    activeFolder: FolderNode?,
    allFolders: List<FolderNode>,
    childFolders: List<FolderNode>,
    visibleFiles: List<NoteFileItem>,
    selectedTag: String?,
    compactMode: Boolean,
    folderCardWidth: Dp,
    onSelectFolder: (String) -> Unit,
    onClearTag: () -> Unit,
    onFileClick: (NoteFileItem) -> Unit
) {
    val palette = VellumTheme.palette
    var isDropdownExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Breadcrumb Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = if (compactMode) 16.dp else 26.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { isDropdownExpanded = true }
                        .padding(horizontal = 6.dp)
                        .testTag("folder_breadcrumb_dropdown"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedBreadcrumbTitle(
                        title = activeFolder?.name ?: stringResource(R.string.label_knowledge_base),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Medium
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
                    containerColor = palette.workspaceSurface
                ) {
                    allFolders.forEach { folder ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (folder.id == activeFolder?.id) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = palette.primaryInk
                                )
                            },
                            onClick = {
                                isDropdownExpanded = false
                                onSelectFolder(folder.id)
                            }
                        )
                    }
                }
            }

            if (selectedTag != null) {
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.sageSoft,
                    modifier = Modifier
                        .clickable(onClick = onClearTag)
                        .testTag("active_tag_filter_chip")
                ) {
                    Text(
                        text = "#$selectedTag ×",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                        color = palette.sageAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = palette.hairlineRule)

        // Scrollable Workspace Body
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = if (compactMode) 16.dp else 28.dp,
                    vertical = if (compactMode) 18.dp else 24.dp
                )
        ) {
            if (childFolders.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.section_folders),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = if (compactMode) 20.sp else 23.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = palette.primaryInk
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(if (compactMode) 12.dp else 18.dp)
                ) {
                    childFolders.forEachIndexed { index, folder ->
                        LayeredFolderCard(
                            folder = folder,
                            isHighlighted = index == 0,
                            onClick = { onSelectFolder(folder.id) },
                            cardWidth = folderCardWidth
                        )
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            } else {
                // Leaf folder summary banner when inside a subfolder without nested folders
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.hairlineRule, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.sidebarSurface
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = null,
                            tint = palette.sageAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeFolder?.name ?: "Folder",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primaryInk
                            )
                            Text(
                                text = "Showing notes & documents inside this folio",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryInk
                            )
                        }
                        if (activeFolder?.parentId != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.workspaceSurface,
                                modifier = Modifier
                                    .border(1.dp, palette.hairlineRule, RoundedCornerShape(8.dp))
                                    .clickable { onSelectFolder(activeFolder.parentId) }
                            ) {
                                Text(
                                    text = "Up",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.primaryInk,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            Text(
                text = stringResource(R.string.section_files),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (compactMode) 20.sp else 23.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = palette.primaryInk
            )

            Spacer(modifier = Modifier.height(14.dp))

            FilesTableCard(
                files = visibleFiles,
                compactMode = compactMode,
                onFileClick = onFileClick
            )

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun SecondaryRailOverview(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    metricLabel: String,
    recentFiles: List<NoteFileItem>,
    onFileClick: (NoteFileItem) -> Unit,
    onActionClick: () -> Unit,
    actionLabel: String
) {
    val palette = VellumTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(28.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = palette.shadowTint.copy(alpha = 0.08f))
                .border(1.dp, palette.hairlineRule, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = palette.sidebarSurface
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.sageSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = palette.sageAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = metricLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                        color = palette.sageAccent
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
                        color = palette.workspaceSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (recentFiles.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Quick Access",
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryInk
            )
            Spacer(modifier = Modifier.height(12.dp))
            FilesTableCard(
                files = recentFiles,
                compactMode = false,
                onFileClick = onFileClick
            )
        }
    }
}
