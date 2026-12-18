package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.model.FolderNode
import com.example.model.NoteFileItem
import com.example.model.SidebarFilterMode
import com.example.model.WorkspaceRailTab
import com.example.model.WorkspaceTag
import com.example.model.WorkspaceUiState
import com.example.ui.components.FloatingIslandSurface
import com.example.ui.components.FolderBreadcrumbDropdown
import com.example.ui.components.KnowledgeBaseSidebar
import com.example.ui.components.WorkspaceMainCanvas
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.launch

/**
 * Dedicated 9:16 Portrait Workspace Screen on pure #000000 AMOLED black.
 * Detached floating Top Bar (R=24dp), Main Workspace Island (R=24dp), and Floating Pill Bottom Dock (R=28dp).
 * VellumFolioLogo sits in the bottom-left of the Library drawer and subtly in the workspace bottom-right footer.
 */
@Composable
fun Portrait9x16Screen(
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
    onFolderLongClick: (FolderNode) -> Unit,
    onSelectTag: (String) -> Unit,
    onClearTag: () -> Unit,
    onAddClick: () -> Unit,
    onDrawerOpenChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFilesViewMode: () -> Unit,
    onFileClick: (NoteFileItem) -> Unit
) {
    val palette = VellumTheme.palette
    val drawerState = rememberDrawerState(
        initialValue = if (uiState.isPortraitDrawerOpen) DrawerValue.Open else DrawerValue.Closed
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.isPortraitDrawerOpen) {
        if (uiState.isPortraitDrawerOpen && drawerState.isClosed) {
            drawerState.open()
        } else if (!uiState.isPortraitDrawerOpen && drawerState.isOpen) {
            drawerState.close()
        }
    }

    LaunchedEffect(drawerState.currentValue) {
        onDrawerOpenChange(drawerState.currentValue == DrawerValue.Open)
    }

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
                        .padding(start = 6.dp, end = 6.dp),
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
                            imageVector = Icons.Outlined.ViewSidebar,
                            contentDescription = stringResource(R.string.cd_toggle_sidebar),
                            tint = palette.secondaryInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    FolderBreadcrumbDropdown(
                        activeFolder = activeFolder,
                        allFolders = uiState.folders,
                        folderCounts = uiState.folderCounts,
                        onSelectFolder = onSelectFolder,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.sageAccent,
                        modifier = Modifier
                            .height(36.dp)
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
                                tint = Color(0xFFF2F0EB),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_new_note),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFF2F0EB)
                            )
                        }
                    }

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
                    selectedRailTab = uiState.selectedRailTab,
                    activeFolder = activeFolder,
                    allFolders = uiState.folders,
                    allFiles = uiState.files,
                    folderCounts = uiState.folderCounts,
                    childFolders = childFolders,
                    visibleFiles = visibleFiles,
                    selectedTag = uiState.selectedTag,
                    filesViewMode = uiState.filesViewMode,
                    frostedIntensity = uiState.settings.frostedGlassIntensity,
                    showLiveFolderPreviews = uiState.settings.liveFolderPreviews,
                    compactMode = true,
                    folderCardWidth = 188.dp,
                    folderCardHeight = 132.dp,
                    onSelectFolder = onSelectFolder,
                    onFolderLongClick = onFolderLongClick,
                    onClearTag = onClearTag,
                    onToggleFilesViewMode = onToggleFilesViewMode,
                    onFileClick = onFileClick,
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
                        selected = uiState.selectedRailTab == WorkspaceRailTab.HOME,
                        icon = if (uiState.selectedRailTab == WorkspaceRailTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                        label = "Home",
                        contentDescription = stringResource(R.string.cd_rail_home),
                        onClick = { onSelectRailTab(WorkspaceRailTab.HOME) },
                        modifier = Modifier.weight(1f).testTag("portrait_dock_home")
                    )
                    FloatingDockItem(
                        selected = uiState.selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE,
                        icon = if (uiState.selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE) Icons.Rounded.Storage else Icons.Outlined.Storage,
                        label = "Library",
                        contentDescription = stringResource(R.string.cd_rail_library),
                        onClick = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                        modifier = Modifier.weight(1f).testTag("portrait_dock_library")
                    )
                    FloatingDockItem(
                        selected = uiState.selectedRailTab == WorkspaceRailTab.SYNC,
                        icon = Icons.Outlined.SwapHoriz,
                        label = "Sync",
                        contentDescription = stringResource(R.string.cd_rail_sync),
                        onClick = { onSelectRailTab(WorkspaceRailTab.SYNC) },
                        modifier = Modifier.weight(1f).testTag("portrait_dock_sync")
                    )
                    FloatingDockItem(
                        selected = uiState.selectedRailTab == WorkspaceRailTab.INSIGHTS,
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
