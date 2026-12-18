package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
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
import kotlinx.coroutines.launch

/**
 * Dedicated 9:16 Portrait Screen.
 * Fixed top-left sidebar toggle immediately right of the V-folio logo opens ModalNavigationDrawer.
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
        modifier = Modifier.testTag("portrait_9x16_root"),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.railSidebarSurface,
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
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
                    onSelectTag = { tag ->
                        onSelectTag(tag)
                        scope.launch { drawerState.close() }
                    },
                    onAddClick = {
                        scope.launch { drawerState.close() }
                        onAddClick()
                    }
                )
            }
        }
    ) {
        Scaffold(
            containerColor = palette.canvasBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = palette.railSidebarSurface,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(start = 14.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VellumFolioLogo(
                                size = 24.dp,
                                contentDescription = stringResource(R.string.cd_brand_logo)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            // Fixed-position toggle button immediately right of the V-folio logo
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
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.primaryInk
                            )

                            Spacer(modifier = Modifier.weight(1f))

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
                                    modifier = Modifier.padding(horizontal = 10.dp),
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
                        HorizontalDivider(thickness = 1.dp, color = palette.cardBorder)
                    }
                }
            },
            bottomBar = {
                Surface(
                    color = palette.railSidebarSurface,
                    shadowElevation = 0.dp
                ) {
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = palette.cardBorder)
                        NavigationBar(
                            containerColor = palette.railSidebarSurface,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = uiState.selectedRailTab == WorkspaceRailTab.HOME,
                                onClick = { onSelectRailTab(WorkspaceRailTab.HOME) },
                                icon = {
                                    Icon(
                                        imageVector = if (uiState.selectedRailTab == WorkspaceRailTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                                        contentDescription = stringResource(R.string.cd_rail_home)
                                    )
                                },
                                label = { Text("Home") },
                                colors = portraitNavColors()
                            )
                            NavigationBarItem(
                                selected = uiState.selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE,
                                onClick = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) },
                                icon = {
                                    Icon(
                                        imageVector = if (uiState.selectedRailTab == WorkspaceRailTab.KNOWLEDGE_BASE) Icons.Rounded.Storage else Icons.Outlined.Storage,
                                        contentDescription = stringResource(R.string.cd_rail_library)
                                    )
                                },
                                label = { Text("Library") },
                                colors = portraitNavColors()
                            )
                            NavigationBarItem(
                                selected = uiState.selectedRailTab == WorkspaceRailTab.SYNC,
                                onClick = { onSelectRailTab(WorkspaceRailTab.SYNC) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.SwapHoriz,
                                        contentDescription = stringResource(R.string.cd_rail_sync)
                                    )
                                },
                                label = { Text("Sync") },
                                colors = portraitNavColors()
                            )
                            NavigationBarItem(
                                selected = uiState.selectedRailTab == WorkspaceRailTab.INSIGHTS,
                                onClick = { onSelectRailTab(WorkspaceRailTab.INSIGHTS) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Outlined.BarChart,
                                        contentDescription = stringResource(R.string.cd_rail_insights)
                                    )
                                },
                                label = { Text("Stats") },
                                colors = portraitNavColors()
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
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
                    compactMode = true,
                    folderCardWidth = 186.dp,
                    folderCardHeight = 152.dp,
                    onSelectFolder = onSelectFolder,
                    onClearTag = onClearTag,
                    onToggleFilesViewMode = onToggleFilesViewMode,
                    onFileClick = onFileClick,
                    onOpenLibrary = { onSelectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE) }
                )
            }
        }
    }
}

@Composable
private fun portraitNavColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = VellumTheme.palette.sageActive,
    selectedTextColor = VellumTheme.palette.primaryInk,
    indicatorColor = VellumTheme.palette.sageChipBg,
    unselectedIconColor = VellumTheme.palette.secondaryInk,
    unselectedTextColor = VellumTheme.palette.secondaryInk
)
