package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.ui.components.VellumPrismLogo
import com.example.ui.components.WorkspaceMainCanvas
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

/**
 * Dedicated 16:9 Landscape Workspace Screen.
 * Mirrors the exact 3-pane layout from the reference design:
 * Left icon rail + Knowledge Base folder tree sidebar + Main Folders & Files canvas.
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
    onFileClick: (NoteFileItem) -> Unit
) {
    val palette = VellumTheme.palette

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.outerBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp)
            .testTag("landscape_16x9_root")
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(18.dp),
                    ambientColor = palette.shadowTint.copy(alpha = 0.10f),
                    spotColor = palette.shadowTint.copy(alpha = 0.16f)
                )
                .border(1.dp, palette.hairlineRule, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = palette.workspaceSurface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Brand Chrome Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(palette.workspaceSurface)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VellumPrismLogo(
                        size = 24.dp,
                        contentDescription = stringResource(R.string.cd_brand_logo)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.primaryInk
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    if (!uiState.isSidebarVisible) {
                        IconButton(
                            onClick = onToggleSidebar,
                            modifier = Modifier.testTag("reopen_sidebar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ViewSidebar,
                                contentDescription = stringResource(R.string.cd_toggle_sidebar),
                                tint = palette.secondaryInk,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.sageSoft
                    ) {
                        Text(
                            text = "16:9 Workspace",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = palette.sageAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = palette.hairlineRule)

                // 3-Pane Split Content
                Row(modifier = Modifier.fillMaxSize()) {
                    // Pane 1: Slim Icon Navigation Rail
                    Column(
                        modifier = Modifier
                            .width(60.dp)
                            .fillMaxHeight()
                            .background(palette.workspaceSurface)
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
                            contentDescription = stringResource(R.string.cd_rail_knowledge_base),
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

                    VerticalDivider(thickness = 1.dp, color = palette.hairlineRule)

                    // Pane 2: Knowledge Base Tree Sidebar
                    AnimatedVisibility(
                        visible = uiState.isSidebarVisible,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            KnowledgeBaseSidebar(
                                folders = uiState.folders,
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
                                onToggleSidebar = onToggleSidebar,
                                modifier = Modifier.width(268.dp)
                            )
                            VerticalDivider(thickness = 1.dp, color = palette.hairlineRule)
                        }
                    }

                    // Pane 3: Main Folders & Files Canvas
                    WorkspaceMainCanvas(
                        selectedRailTab = uiState.selectedRailTab,
                        activeFolder = activeFolder,
                        allFolders = uiState.folders,
                        childFolders = childFolders,
                        visibleFiles = visibleFiles,
                        selectedTag = uiState.selectedTag,
                        compactMode = false,
                        folderCardWidth = 186.dp,
                        onSelectFolder = onSelectFolder,
                        onClearTag = onClearTag,
                        onFileClick = onFileClick,
                        onOpenKnowledgeBase = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.selectedRowSurface else palette.workspaceSurface)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) palette.primaryInk else palette.secondaryInk,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
