package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.components.WorkspaceMainCanvas
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.launch

/**
 * Dedicated 9:16 Portrait Workspace Screen on pure #000000 AMOLED black (or #EEF1F5 Stitch Light).
 * Detached floating Top Bar (R=24dp), Main Workspace Island (R=24dp), and Floating Pill Bottom Dock (R=28dp).
 * Settings gear + VellumFolioLogo sit anchored at bottom-left of the Library drawer.
 */
@Composable
fun Portrait9x16Screen(
    uiState: LibraryUiState,
    settings: VellumSettingsState,
    cacheManager: LibraryWebCacheManager,
    webSnapshot: LibraryWebCacheManager.SnapshotBuildResult?,
    selectedRailTab: WorkspaceRailTab,
    filterMode: SidebarFilterMode,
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
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onCycleSortOrder: () -> Unit,
    onSetFilesViewMode: (LibraryViewMode) -> Unit,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel) -> Unit
) {
    val palette = VellumTheme.palette
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        modifier = Modifier
            .background(palette.rootBackdrop)
            .testTag("portrait_9x16_root"),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.islandTop,
                drawerContentColor = palette.primaryInk,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier
                    .width(304.dp)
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
                    onSelectAllLibrary = {
                        onSelectAllLibrary()
                        scope.launch { drawerState.close() }
                    },
                    onSelectUnfiled = {
                        onSelectUnfiled()
                        scope.launch { drawerState.close() }
                    },
                    onSelectFolder = { id ->
                        onSelectFolder(id)
                        scope.launch { drawerState.close() }
                    },
                    onToggleExpand = onToggleExpand,
                    onFolderLongClick = { folder ->
                        scope.launch { drawerState.close() }
                        onFolderLongClick(folder)
                    },
                    onSelectTag = { tag ->
                        onSelectTag(tag)
                        scope.launch { drawerState.close() }
                    },
                    onAddClick = {
                        scope.launch { drawerState.close() }
                        onAddClick()
                    },
                    onOpenSettings = {
                        scope.launch { drawerState.close() }
                        onOpenSettings()
                    },
                    showBottomBrandFooter = true
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.rootBackdrop)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp)
        ) {
            // Detached Floating Top Bar Island (R=24.dp, 12.dp horizontal margin)
            FloatingIslandSurface(
                cornerRadius = 24.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(58.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 6.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                if (drawerState.isOpen) drawerState.close() else drawerState.open()
                            }
                        },
                        modifier = Modifier.testTag("fixed_sidebar_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                            contentDescription = stringResource(R.string.cd_toggle_sidebar),
                            tint = palette.secondaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    FolderBreadcrumbDropdown(
                        currentFolderName = uiState.currentFolderName,
                        currentFolderId = uiState.currentFolderId,
                        isUnfiledSelected = isUnfiledSelected,
                        allFolders = uiState.allFoldersFlat,
                        allDocumentsCount = uiState.allDocumentsCount,
                        onSelectAllLibrary = onSelectAllLibrary,
                        onSelectUnfiled = onSelectUnfiled,
                        onSelectFolder = onSelectFolder,
                        modifier = Modifier.weight(1f, fill = false)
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

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.sageAccent,
                        modifier = Modifier
                            .height(48.dp)
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onAddClick)
                            .testTag("topbar_new_note_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = Color(0xFFF5F5F7),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_new_note),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFF5F5F7)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Detached Main Workspace Island (R=24.dp, 12.dp horizontal margin)
            FloatingIslandSurface(
                cornerRadius = 24.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                WorkspaceMainCanvas(
                    selectedRailTab = selectedRailTab,
                    uiState = uiState,
                    settings = settings,
                    cacheManager = cacheManager,
                    webSnapshot = webSnapshot,
                    compactMode = true,
                    isUnfiledSelected = isUnfiledSelected,
                    folderCardWidth = 164.dp,
                    folderCardHeight = 116.dp,
                    onSelectFolder = onSelectFolder,
                    onFolderLongClick = onFolderLongClick,
                    onClearTag = onClearTag,
                    onCycleSortOrder = onCycleSortOrder,
                    onSetFilesViewMode = onSetFilesViewMode,
                    onDocumentClick = onDocumentClick,
                    onDocumentLongClick = onDocumentLongClick,
                    onOpenLibrary = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                    showBottomRightLogo = drawerState.isClosed
                )
            }

            // Floating Detached Pill Dock (R=28.dp) with 16.dp horizontal and 12.dp bottom margin
            FloatingIslandSurface(
                cornerRadius = 28.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                    .height(64.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FloatingDockItem(
                        selected = selectedRailTab == WorkspaceRailTab.HOME,
                        icon = if (selectedRailTab == WorkspaceRailTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                        label = "Home",
                        contentDescription = stringResource(R.string.cd_rail_home),
                        onClick = { onSelectRailTab(WorkspaceRailTab.HOME) },
                        modifier = Modifier.weight(1f).testTag("portrait_dock_home")
                    )
                    FloatingDockItem(
                        selected = selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE,
                        icon = if (selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE) Icons.Rounded.Storage else Icons.Outlined.Storage,
                        label = "Library",
                        contentDescription = stringResource(R.string.cd_rail_library),
                        onClick = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                        modifier = Modifier.weight(1f).testTag("portrait_dock_library")
                    )
                    FloatingDockItem(
                        selected = selectedRailTab == WorkspaceRailTab.SYNC,
                        icon = Icons.Outlined.SwapHoriz,
                        label = "Sync",
                        contentDescription = stringResource(R.string.cd_rail_sync),
                        onClick = { onSelectRailTab(WorkspaceRailTab.SYNC) },
                        modifier = Modifier.weight(1f).testTag("portrait_dock_sync")
                    )
                    FloatingDockItem(
                        selected = selectedRailTab == WorkspaceRailTab.INSIGHTS,
                        icon = Icons.Outlined.BarChart,
                        label = "Stats",
                        contentDescription = stringResource(R.string.cd_rail_insights),
                        onClick = { onSelectRailTab(WorkspaceRailTab.INSIGHTS) },
                        modifier = Modifier.weight(1f).testTag("portrait_dock_stats")
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingDockItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Column(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) palette.sageChipBg else Color.Transparent)
            .then(
                if (selected) {
                    Modifier.border(1.dp, palette.sageBorder, RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) palette.sageActive else palette.secondaryInk,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) palette.primaryInk else palette.secondaryInk,
            maxLines = 1
        )
    }
}
