package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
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
import com.example.feature.library.model.LibraryUiState
import com.example.feature.library.model.LibraryViewMode
import com.example.feature.library.model.SidebarFilterMode
import com.example.ui.components.FloatingIslandSurface
import com.example.ui.components.FolderBreadcrumbDropdown
import com.example.ui.components.KnowledgeBaseSidebar
import com.example.ui.components.WorkspaceMainCanvas
import com.example.ui.theme.VellumTheme

/**
 * Dedicated 16:9 Landscape Workspace Screen with zero navigation rail —
 * Library is the sole workspace canvas with a collapsible 3D Sidebar Island
 * (hosting Settings gear + Vellum brand footer at bottom-left).
 */
@Composable
fun Landscape16x9Screen(
    uiState: LibraryUiState,
    settings: VellumSettingsState,
    cacheManager: LibraryWebCacheManager,
    webSnapshot: LibraryWebCacheManager.SnapshotBuildResult?,
    filterMode: SidebarFilterMode,
    isSidebarVisible: Boolean,
    isUnfiledSelected: Boolean,
    isTrashSelected: Boolean,
    highlightedDropKey: String?,
    onSidebarRowBoundsChanged: (key: String, bounds: Rect) -> Unit,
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
    onToggleSidebar: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onCycleSortOrder: () -> Unit,
    onSetFilesViewMode: (LibraryViewMode) -> Unit,
    onDocumentClick: (DocumentUiModel) -> Unit,
    onDocumentLongClick: (DocumentUiModel, Rect?) -> Unit,
    onDropItemOnFolder: (itemType: String, itemId: String, targetFolderId: String) -> Unit,
    onExternalDragMove: (itemType: String, itemId: String, rootPos: Offset) -> Unit,
    onExternalDragEnd: (itemType: String, itemId: String, rootPos: Offset) -> Unit,
    onExternalDragCancel: () -> Unit,
    onWebReady: () -> Unit
) {
    val palette = VellumTheme.palette
    val sidebarWidth = 278.dp
    val islandGap = 14.dp
    val animatedSidebarSlotWidth by animateDpAsState(
        targetValue = if (isSidebarVisible) sidebarWidth + islandGap else 0.dp,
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
            .padding(islandGap)
            .testTag("landscape_16x9_root"),
        verticalArrangement = Arrangement.spacedBy(islandGap)
    ) {
        // Detached Top Bar Island (R=26.dp)
        FloatingIslandSurface(
            cornerRadius = 26.dp,
            shadowElevation = if (palette.isDark) 18.dp else 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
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
                    isTrashSelected = isTrashSelected,
                    allFolders = uiState.allFoldersFlat,
                    allDocumentsCount = uiState.allDocumentsCount,
                    trashedCount = uiState.trashedCount,
                    onSelectAllLibrary = onSelectAllLibrary,
                    onSelectUnfiled = onSelectUnfiled,
                    onSelectTrash = onSelectTrash,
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

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.sageAccent,
                    modifier = Modifier
                        .height(48.dp)
                        .padding(vertical = 4.dp)
                        .shadow(
                            elevation = if (palette.isDark) 8.dp else 6.dp,
                            shape = RoundedCornerShape(14.dp),
                            ambientColor = palette.sageAccent.copy(alpha = 0.45f),
                            spotColor = palette.sageAccent.copy(alpha = 0.45f)
                        )
                        .clip(RoundedCornerShape(14.dp))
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

        // 2-Island Body Row: Collapsible Sidebar Island + Main Library Island
        Row(modifier = Modifier.fillMaxSize()) {
            if (animatedSidebarSlotWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .width(animatedSidebarSlotWidth)
                        .fillMaxHeight()
                        .clipToBounds()
                ) {
                    FloatingIslandSurface(
                        cornerRadius = 26.dp,
                        shadowElevation = if (palette.isDark) 18.dp else 14.dp,
                        modifier = Modifier
                            .padding(end = islandGap)
                            .width(sidebarWidth)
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
                            highlightedDropKey = highlightedDropKey,
                            onRowBoundsChanged = onSidebarRowBoundsChanged,
                            onSearchQueryChange = onSearchQueryChange,
                            onFilterModeChange = onFilterModeChange,
                            onSelectAllLibrary = onSelectAllLibrary,
                            onSelectUnfiled = onSelectUnfiled,
                            onSelectTrash = onSelectTrash,
                            onTrashLongClick = onTrashLongClick,
                            onSelectFolder = onSelectFolder,
                            onToggleExpand = onToggleExpand,
                            onFolderLongClick = onFolderLongClick,
                            onSelectTag = onSelectTag,
                            onAddClick = onAddClick,
                            onOpenSettings = onOpenSettings,
                            showBottomBrandFooter = true
                        )
                    }
                }
            }

            FloatingIslandSurface(
                cornerRadius = 26.dp,
                shadowElevation = if (palette.isDark) 20.dp else 16.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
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
                    onWebReady = onWebReady
                )
            }
        }
    }
}
