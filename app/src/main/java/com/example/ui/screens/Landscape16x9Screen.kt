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
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.data.LibraryWebCacheManager
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.LibraryUiState
import com.example.feature.library.model.LibraryViewMode
import com.example.feature.library.model.SidebarFilterMode
import com.example.feature.library.model.WorkspaceRailTab
import com.example.ui.components.FloatingIslandSurface
import com.example.ui.components.FolderBreadcrumbDropdown
import com.example.ui.components.KnowledgeBaseSidebar
import com.example.ui.components.VellumFolioLogo
import com.example.ui.components.WorkspaceMainCanvas
import com.example.ui.theme.VellumTheme

/**
 * Dedicated 16:9 Landscape Workspace Screen on pure #000000 AMOLED black (or #EEF1F5 Stitch Light).
 * Top-left header contains ONLY the fixed sidebar toggle and active folder breadcrumb dropdown;
 * Settings gear and VellumFolioLogo sit anchored at the bottom-left of the Left Navigation Rail.
 */
@Composable
fun Landscape16x9Screen(
    uiState: LibraryUiState,
    settings: VellumSettingsState,
    cacheManager: LibraryWebCacheManager,
    webSnapshot: LibraryWebCacheManager.SnapshotBuildResult?,
    selectedRailTab: WorkspaceRailTab,
    filterMode: SidebarFilterMode,
    isSidebarVisible: Boolean,
    isUnfiledSelected: Boolean,
    onSelectRailTab: (WorkspaceRailTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (SidebarFilterMode) -> Unit,
    onSelectAllLibrary: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleExpand: (String) -> Unit,
    onFolderLongClick: (FolderUiModel) -> Unit,
    onSelectTag: (String) -> Unit,
    onClearTag: () -> Unit,
    onAddClick: () -> Unit,
    onToggleSidebar: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onCycleSortOrder: () -> Unit,
    onSetFilesViewMode: (LibraryViewMode) -> Unit,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel) -> Unit
) {
    val palette = VellumTheme.palette
    val sidebarWidth = 272.dp
    val animatedSidebarSlotWidth by animateDpAsState(
        targetValue = if (isSidebarVisible) sidebarWidth + 12.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "landscape_sidebar_slot_width"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.rootBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
            .testTag("landscape_16x9_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Detached Top Bar Island (R=24.dp): Fixed Toggle + Breadcrumb on left (NO logo)
        FloatingIslandSurface(
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleSidebar,
                    modifier = Modifier.testTag("fixed_sidebar_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                        contentDescription = stringResource(R.string.cd_toggle_sidebar),
                        tint = if (isSidebarVisible) palette.sageActive else palette.secondaryInk,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                FolderBreadcrumbDropdown(
                    currentFolderName = uiState.currentFolderName,
                    currentFolderId = uiState.currentFolderId,
                    isUnfiledSelected = isUnfiledSelected,
                    allFolders = uiState.allFoldersFlat,
                    allDocumentsCount = uiState.allDocumentsCount,
                    onSelectAllLibrary = onSelectAllLibrary,
                    onSelectUnfiled = onSelectUnfiled,
                    onSelectFolder = onSelectFolder
                )

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("topbar_theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (settings.isAmoledDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = palette.secondaryInk,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.sageAccent,
                    modifier = Modifier
                        .height(48.dp)
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddClick)
                        .testTag("topbar_new_note_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = Color(0xFFF5F5F7),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_new_note),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFF5F5F7)
                        )
                    }
                }
            }
        }

        // Detached 3-Pane Floating Islands Row (12.dp pure backdrop gaps)
        Row(modifier = Modifier.fillMaxSize()) {
            // Island 1: Left Navigation Rail (R=26.dp) with Settings Gear + VellumFolioLogo anchored at bottom-left
            FloatingIslandSurface(
                cornerRadius = 26.dp,
                modifier = Modifier
                    .width(64.dp)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RailIconButton(
                        selected = selectedRailTab == WorkspaceRailTab.HOME,
                        icon = if (selectedRailTab == WorkspaceRailTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                        contentDescription = stringResource(R.string.cd_rail_home),
                        onClick = { onSelectRailTab(WorkspaceRailTab.HOME) },
                        testTag = "rail_tab_home"
                    )
                    RailIconButton(
                        selected = selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE,
                        icon = if (selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE) Icons.Rounded.Storage else Icons.Outlined.Storage,
                        contentDescription = stringResource(R.string.cd_rail_library),
                        onClick = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                        testTag = "rail_tab_kb"
                    )
                    RailIconButton(
                        selected = selectedRailTab == WorkspaceRailTab.SYNC,
                        icon = Icons.Outlined.SwapHoriz,
                        contentDescription = stringResource(R.string.cd_rail_sync),
                        onClick = { onSelectRailTab(WorkspaceRailTab.SYNC) },
                        testTag = "rail_tab_sync"
                    )
                    RailIconButton(
                        selected = selectedRailTab == WorkspaceRailTab.INSIGHTS,
                        icon = Icons.Outlined.BarChart,
                        contentDescription = stringResource(R.string.cd_rail_insights),
                        onClick = { onSelectRailTab(WorkspaceRailTab.INSIGHTS) },
                        testTag = "rail_tab_insights"
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("bottom_left_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings),
                            tint = palette.secondaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier.padding(bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VellumFolioLogo(
                            size = 28.dp,
                            contentDescription = stringResource(R.string.cd_brand_logo)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Island 2: Collapsible Library Sidebar (R=24.dp)
            if (animatedSidebarSlotWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .width(animatedSidebarSlotWidth)
                        .fillMaxHeight()
                        .clipToBounds()
                ) {
                    FloatingIslandSurface(
                        cornerRadius = 24.dp,
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .width(sidebarWidth)
                            .fillMaxHeight()
                    ) {
                        KnowledgeBaseSidebar(
                            folderTree = uiState.folderTree,
                            allDocumentsCount = uiState.allDocumentsCount,
                            tags = uiState.tags,
                            currentFolderId = uiState.currentFolderId,
                            isUnfiledSelected = isUnfiledSelected,
                            expandedFolderIds = uiState.expandedFolderIds,
                            filterMode = filterMode,
                            searchQuery = uiState.searchQuery,
                            selectedTag = uiState.selectedTag,
                            onSearchQueryChange = onSearchQueryChange,
                            onFilterModeChange = onFilterModeChange,
                            onSelectAllLibrary = onSelectAllLibrary,
                            onSelectUnfiled = onSelectUnfiled,
                            onSelectFolder = onSelectFolder,
                            onToggleExpand = onToggleExpand,
                            onFolderLongClick = onFolderLongClick,
                            onSelectTag = onSelectTag,
                            onAddClick = onAddClick
                        )
                    }
                }
            }

            // Island 3: Main Workspace Island (R=24.dp)
            FloatingIslandSurface(
                cornerRadius = 24.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                WorkspaceMainCanvas(
                    selectedRailTab = selectedRailTab,
                    uiState = uiState,
                    settings = settings,
                    cacheManager = cacheManager,
                    webSnapshot = webSnapshot,
                    compactMode = false,
                    isUnfiledSelected = isUnfiledSelected,
                    folderCardWidth = 204.dp,
                    folderCardHeight = 144.dp,
                    onSelectFolder = onSelectFolder,
                    onFolderLongClick = onFolderLongClick,
                    onClearTag = onClearTag,
                    onCycleSortOrder = onCycleSortOrder,
                    onSetFilesViewMode = onSetFilesViewMode,
                    onDocumentClick = onDocumentClick,
                    onDocumentLongClick = onDocumentLongClick,
                    onOpenLibrary = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) }
                )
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
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.selectedRowSurface else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(14.dp))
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
