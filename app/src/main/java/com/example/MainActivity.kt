package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.WorkspaceRailTab
import com.example.ui.components.CreateItemBottomSheet
import com.example.ui.components.NotePreviewBottomSheet
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.screens.Landscape16x9Screen
import com.example.ui.screens.Portrait9x16Screen
import com.example.ui.theme.VellumAppTheme
import com.example.viewmodel.VellumViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: VellumViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            VellumAppTheme(darkTheme = uiState.isDarkTheme) {
                VellumAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun VellumAppRoot(
    viewModel: VellumViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    val activeFolder = remember(uiState.folders, uiState.activeFolderId) {
        uiState.folders.find { it.id == uiState.activeFolderId }
    }
    val childFolders = remember(uiState) {
        viewModel.visibleChildFolders(uiState)
    }
    val visibleFiles = remember(uiState) {
        viewModel.visibleFiles(uiState)
    }
    val tags = remember(uiState.files) {
        viewModel.computeTags(uiState)
    }

    BackHandler(
        enabled = uiState.previewFile != null ||
            uiState.isCreateSheetOpen ||
            uiState.isSettingsOpen ||
            uiState.selectedRailTab != WorkspaceRailTab.KNOWLEDGE_BASE ||
            activeFolder?.parentId != null
    ) {
        when {
            uiState.previewFile != null -> viewModel.closeFilePreview()
            uiState.isCreateSheetOpen -> viewModel.closeCreateSheet()
            uiState.isSettingsOpen -> viewModel.closeSettings()
            uiState.selectedRailTab != WorkspaceRailTab.KNOWLEDGE_BASE -> {
                viewModel.selectRailTab(WorkspaceRailTab.KNOWLEDGE_BASE)
            }
            activeFolder?.parentId != null -> viewModel.selectFolder(activeFolder.parentId)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape16x9 = maxWidth >= maxHeight
            if (isLandscape16x9) {
                Landscape16x9Screen(
                    uiState = uiState,
                    tags = tags,
                    activeFolder = activeFolder,
                    childFolders = childFolders,
                    visibleFiles = visibleFiles,
                    onSelectRailTab = viewModel::selectRailTab,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onFilterModeChange = viewModel::setFilterMode,
                    onSelectFolder = viewModel::selectFolder,
                    onToggleExpand = viewModel::toggleFolderExpanded,
                    onSelectTag = viewModel::selectTag,
                    onClearTag = { viewModel.selectTag(null) },
                    onAddClick = viewModel::openCreateSheet,
                    onToggleSidebar = viewModel::toggleSidebar,
                    onOpenSettings = viewModel::openSettings,
                    onToggleFilesViewMode = viewModel::toggleFilesViewMode,
                    onFileClick = viewModel::openFilePreview
                )
            } else {
                Portrait9x16Screen(
                    uiState = uiState,
                    tags = tags,
                    activeFolder = activeFolder,
                    childFolders = childFolders,
                    visibleFiles = visibleFiles,
                    onSelectRailTab = viewModel::selectRailTab,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onFilterModeChange = viewModel::setFilterMode,
                    onSelectFolder = viewModel::selectFolder,
                    onToggleExpand = viewModel::toggleFolderExpanded,
                    onSelectTag = viewModel::selectTag,
                    onClearTag = { viewModel.selectTag(null) },
                    onAddClick = viewModel::openCreateSheet,
                    onDrawerOpenChange = viewModel::setPortraitDrawerOpen,
                    onOpenSettings = viewModel::openSettings,
                    onToggleFilesViewMode = viewModel::toggleFilesViewMode,
                    onFileClick = viewModel::openFilePreview
                )
            }
        }

        uiState.previewFile?.let { file ->
            NotePreviewBottomSheet(
                file = file,
                onDismiss = viewModel::closeFilePreview
            )
        }

        if (uiState.isCreateSheetOpen) {
            CreateItemBottomSheet(
                activeFolderName = activeFolder?.name ?: "Library",
                onCreateFolder = viewModel::createFolder,
                onCreateNote = viewModel::createNote,
                onDismiss = viewModel::closeCreateSheet
            )
        }

        if (uiState.isSettingsOpen) {
            SettingsBottomSheet(
                isDarkTheme = uiState.isDarkTheme,
                onSelectDarkTheme = viewModel::setDarkTheme,
                onDismiss = viewModel::closeSettings
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )
    }
}
