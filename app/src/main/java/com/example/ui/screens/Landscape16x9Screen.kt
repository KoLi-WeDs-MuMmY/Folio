package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FolderNode
import com.example.model.NoteFileItem
import com.example.model.SidebarFilterMode
import com.example.model.WorkspaceRailTab
import com.example.model.WorkspaceTag
import com.example.model.WorkspaceUiState
import com.example.ui.components.KnowledgeBaseSidebar
import com.example.ui.components.VellumFolioLogo
import com.example.ui.components.WorkspaceMainCanvas
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumTheme

/**
 * Dedicated 16:9 Landscape Workspace Screen.
 * Fixed top-left sidebar toggle immediately right of the V-folio logo never shifts when collapsing.
 */
@Composable
fun Landscape16x9Screen(
    uiState: WorkspaceUiState,
    tags: List<WorkspaceTag>,
    activeFolder: FolderNode?,
    childFolders: List<FolderNode>,
    visibleFiles: List<NoteFileItem>,
    onSelectRailTab: (WorkspaceRailTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (SidebarFilterMode) -> Unit,
    onSelectFolder: (String) -> Unit,
    onToggleExpand: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onClearTag: () -> Unit,
    onAddClick: () -> Unit,
    onToggleSidebar: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFilesViewMode: () -> Unit,
    onFileClick: (NoteFileItem) -> Unit
) {
    val palette = VellumTheme.palette
    val animatedSidebarWidth by animateDpAsState(
        targetValue = if (uiState.isSidebarVisible) 268.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "landscape_sidebar_width"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvasBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("landscape_16x9_root")
    ) {
        // Fixed Top App Bar: [V-Folio] [Fixed Toggle] Vellum ... [+ New Note] [Settings]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(palette.railSidebarSurface)
                .padding(start = 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VellumFolioLogo(
                size = 26.dp,
                contentDescription = stringResource(R.string.cd_brand_logo)
            )
            Spacer(modifier = Modifier.width(6.dp))
            // Fixed-position sidebar toggle button — never jumps on collapse/expand
            IconButton(
                onClick = onToggleSidebar,
                modifier = Modifier.testTag("fixed_sidebar_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ViewSidebar,
                    contentDescription = stringResource(R.string.cd_toggle_sidebar),
                    tint = if (uiState.isSidebarVisible) palette.sageActive else palette.secondaryInk,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = EditorialSerifFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.primaryInk
            )

            Spacer(modifier = Modifier.weight(1f))

            // Compact "+ New Note" primary sage action button
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.sageAccent,
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAddClick)
                    .testTag("topbar_new_note_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = Color(0xFFF2F0EB),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_new_note),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF2F0EB)
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("topbar_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = palette.cardBorder)

        // 3-Pane Split Content
        Row(modifier = Modifier.fillMaxSize()) {
            // Pane 1: Left Navigation Rail (#141619)
            Column(
                modifier = Modifier
                    .width(60.dp)
                    .fillMaxHeight()
                    .background(palette.railSidebarSurface)
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RailIconButton(
                    selected = uiState.selectedRailTab == WorkspaceRailTab.HOME,
                    icon = if (uiState.selectedRailTab == WorkspaceRailTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = stringResource(R.string.cd_rail_home),
                    onClick = { onSelectRailTab(WorkspaceRailTab.HOME) },
                    testTag = "rail_tab_home"
                )
                RailIconButton(
                    selected = uiState.selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE,
                    icon = if (uiState.selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE) Icons.Rounded.Storage else Icons.Outlined.Storage,
                    contentDescription = stringResource(R.string.cd_rail_library),
                    onClick = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                    testTag = "rail_tab_kb"
                )
                RailIconButton(
                    selected = uiState.selectedRailTab == WorkspaceRailTab.SYNC,
                    icon = Icons.Outlined.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_rail_sync),
                    onClick = { onSelectRailTab(WorkspaceRailTab.SYNC) },
                    testTag = "rail_tab_sync"
                )
                RailIconButton(
                    selected = uiState.selectedRailTab == WorkspaceRailTab.INSIGHTS,
                    icon = Icons.Outlined.BarChart,
                    contentDescription = stringResource(R.string.cd_rail_insights),
                    onClick = { onSelectRailTab(WorkspaceRailTab.INSIGHTS) },
                    testTag = "rail_tab_insights"
                )
            }

            VerticalDivider(thickness = 1.dp, color = palette.cardBorder)

            // Pane 2: Smooth Width-Animated Library Sidebar (#141619)
            if (animatedSidebarWidth > 0.dp) {
                Row(
                    modifier = Modifier
                        .width(animatedSidebarWidth)
                        .fillMaxHeight()
                        .clipToBounds()
                ) {
                    KnowledgeBaseSidebar(
                        folders = uiState.folders,
                        folderCounts = uiState.folderCounts,
                        tags = tags,
                        activeFolderId = uiState.activeFolderId,
                        expandedFolderIds = uiState.expandedFolderIds,
                        filterMode = uiState.filterMode,
                        searchQuery = uiState.searchQuery,
                        selectedTag = uiState.selectedTag,
                        onSearchQueryChange = onSearchQueryChange,
                        onFilterModeChange = onFilterModeChange,
                        onSelectFolder = onSelectFolder,
                        onToggleExpand = onToggleExpand,
                        onSelectTag = onSelectTag,
                        onAddClick = onAddClick,
                        modifier = Modifier.width(267.dp)
                    )
                    VerticalDivider(thickness = 1.dp, color = palette.cardBorder)
                }
            }

            // Pane 3: Main Folders & Files Canvas (#0E0F11)
            WorkspaceMainCanvas(
                selectedRailTab = uiState.selectedRailTab,
                activeFolder = activeFolder,
                allFolders = uiState.folders,
                allFiles = uiState.files,
                folderCounts = uiState.folderCounts,
                childFolders = childFolders,
                visibleFiles = visibleFiles,
                selectedTag = uiState.selectedTag,
                filesViewMode = uiState.filesViewMode,
                compactMode = false,
                folderCardWidth = 198.dp,
                folderCardHeight = 158.dp,
                onSelectFolder = onSelectFolder,
                onClearTag = onClearTag,
                onToggleFilesViewMode = onToggleFilesViewMode,
                onFileClick = onFileClick,
                onOpenLibrary = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RailIconButton(
    selected: Boolean,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = VellumTheme.palette
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) palette.selectedRowSurface else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, palette.cardBorder, RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) palette.sageActive else palette.secondaryInk,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
