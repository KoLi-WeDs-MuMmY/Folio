package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.data.LibraryWebCacheManager
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.LibraryFilterChip
import com.example.feature.library.model.LibraryUiState
import com.example.feature.library.model.LibraryViewMode
import com.example.feature.library.model.SidebarFilterMode
import com.example.ui.components.FloatingIslandSurface
import com.example.ui.components.FolderBreadcrumbDropdown
import com.example.ui.components.KnowledgeBaseSidebar
import com.example.ui.components.NewNoteGradientPill
import com.example.ui.components.ThemeSegmentedPill
import com.example.ui.components.WorkspaceMainCanvas
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.launch

/**
 * Dedicated 9:16 Portrait Workspace Screen with zero bottom navigation dock —
 * Library is the sole workspace canvas with a slide-over 3D drawer hosting the
 * collapsible tree, Trash bucket, and bottom-left Settings + brand footer.
 */
@Composable
fun Portrait9x16Screen(
    uiState: LibraryUiState,
    settings: VellumSettingsState,
    cacheManager: LibraryWebCacheManager,
    webSnapshot: LibraryWebCacheManager.SnapshotBuildResult?,
    filterMode: SidebarFilterMode,
    isUnfiledSelected: Boolean,
    isTrashSelected: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onFilterModeChange: (SidebarFilterMode) -> Unit,
    onSelectAllLibrary: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectTrash: () -> Unit,
    onTrashLongClick: () -> Unit,
    onEmptyTrash: () -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleExpand: (String) -> Unit,
    onFolderLongClick: (FolderUiModel, Rect?) -> Unit,
    onSelectTag: (String) -> Unit,
    onClearTag: () -> Unit,
    onAddClick: () -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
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
    onSelectFilterChip: (LibraryFilterChip) -> Unit = {}
) {
    val palette = VellumTheme.palette
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = if (palette.isDark) 0.78f else 0.44f),
        modifier = Modifier
            .background(palette.rootBackdrop)
            .testTag("portrait_9x16_root"),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = palette.islandTop,
                drawerContentColor = palette.primaryInk,
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                modifier = Modifier
                    .width(312.dp)
                    .fillMaxHeight()
            ) {
                KnowledgeBaseSidebar(
                    folderTree = uiState.folderTree,
                    allDocumentsCount = uiState.allDocumentsCount,
                    unfiledCount = uiState.unfiledDocumentsCount,
                    trashedCount = uiState.trashedCount,
                    tags = uiState.tags,
                    currentFolderId = uiState.currentFolderId,
                    isUnfiledSelected = isUnfiledSelected,
                    isTrashSelected = isTrashSelected,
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
                    onSelectTrash = {
                        onSelectTrash()
                        scope.launch { drawerState.close() }
                    },
                    onTrashLongClick = {
                        scope.launch { drawerState.close() }
                        onTrashLongClick()
                    },
                    onSelectFolder = { id ->
                        onSelectFolder(id)
                        scope.launch { drawerState.close() }
                    },
                    onToggleExpand = onToggleExpand,
                    onFolderLongClick = { folder, _ ->
                        scope.launch { drawerState.close() }
                        onFolderLongClick(folder, null)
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
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            // Detached Floating Top Bar Island (R=26.dp)
            FloatingIslandSurface(
                cornerRadius = 26.dp,
                shadowElevation = if (palette.isDark) 18.dp else 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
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
                        isTrashSelected = isTrashSelected,
                        allFolders = uiState.allFoldersFlat,
                        allDocumentsCount = uiState.allDocumentsCount,
                        trashedCount = uiState.trashedCount,
                        onSelectAllLibrary = onSelectAllLibrary,
                        onSelectUnfiled = onSelectUnfiled,
                        onSelectTrash = onSelectTrash,
                        onSelectFolder = onSelectFolder,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    ThemeSegmentedPill(
                        isAmoledDark = settings.isAmoledDark,
                        compact = true,
                        onSelectDark = onToggleTheme
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    NewNoteGradientPill(
                        compact = true,
                        onClick = onAddClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Full-Height Detached Main Library Island (R=26.dp) — no bottom dock!
            FloatingIslandSurface(
                cornerRadius = 26.dp,
                shadowElevation = if (palette.isDark) 20.dp else 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                WorkspaceMainCanvas(
                    uiState = uiState,
                    settings = settings,
                    cacheManager = cacheManager,
                    webSnapshot = webSnapshot,
                    onSelectFolder = onSelectFolder,
                    onFolderLongClick = onFolderLongClick,
                    onClearTag = onClearTag,
                    onEmptyTrash = onEmptyTrash,
                    onCycleSortOrder = onCycleSortOrder,
                    onSetFilesViewMode = onSetFilesViewMode,
                    onDocumentClick = onDocumentClick,
                    onDocumentLongClick = onDocumentLongClick,
                    onDropItemOnFolder = onDropItemOnFolder,
                    onExternalDragMove = onExternalDragMove,
                    onExternalDragEnd = onExternalDragEnd,
                    onExternalDragCancel = onExternalDragCancel,
                    onWebReady = onWebReady,
                    onQuickNoteClick = onQuickNoteClick,
                    onVoiceNoteClick = onVoiceNoteClick,
                    onImportClick = onImportClick,
                    onAskAiClick = onAskAiClick,
                    onSelectFilterChip = onSelectFilterChip
                )
            }
        }
    }
}
