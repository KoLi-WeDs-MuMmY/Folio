package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.database.VellumDatabase
import com.example.core.settings.SettingsCategory
import com.example.core.settings.SettingsRepository
import com.example.feature.editor.ui.NoteCanvasScreen
import com.example.feature.editor.viewmodel.NoteEditorViewModel
import com.example.feature.library.data.LibraryRepository
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.SidebarFilterMode
import com.example.feature.library.model.SortOrder
import com.example.feature.library.model.WorkspaceRailTab
import com.example.feature.library.viewmodel.LibraryViewModel
import com.example.ui.components.CreateItemBottomSheet
import com.example.ui.components.DocumentActionsBottomSheet
import com.example.ui.components.FolderOptionsBottomSheet
import com.example.ui.screens.Landscape16x9Screen
import com.example.ui.screens.Portrait9x16Screen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.VellumAppTheme
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface AppRoute {
    data object Workspace : AppRoute
    data class Editor(val documentId: String) : AppRoute
    data object Settings : AppRoute
}

class MainActivity : ComponentActivity() {

    private val incomingVlmUriFlow = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractVlmUriFromIntent(intent)?.let { incomingVlmUriFlow.value = it }

        val database = VellumDatabase.getInstance(applicationContext)
        val libraryRepository = LibraryRepository(applicationContext, database)
        val settingsRepository = SettingsRepository(applicationContext)

        setContent {
            val libraryViewModel: LibraryViewModel = viewModel(
                factory = remember { LibraryViewModel.factory(libraryRepository, settingsRepository) }
            )
            val editorViewModel: NoteEditorViewModel = viewModel(
                factory = remember { NoteEditorViewModel.factory(libraryRepository) }
            )

            val uiState by libraryViewModel.uiState.collectAsStateWithLifecycle()
            val settings by libraryViewModel.settingsState.collectAsStateWithLifecycle()
            val webSnapshot by libraryViewModel.webSnapshotState.collectAsStateWithLifecycle()
            val editorState by editorViewModel.uiState.collectAsStateWithLifecycle()
            val incomingUri by incomingVlmUriFlow.collectAsStateWithLifecycle()

            LaunchedEffect(settings.isAmoledDark) {
                if (settings.isAmoledDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.BLACK),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.BLACK)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT
                        )
                    )
                }
            }

            VellumAppTheme(
                darkTheme = settings.isAmoledDark,
                accentPreset = settings.accentPreset
            ) {
                VellumRootHost(
                    libraryViewModel = libraryViewModel,
                    editorViewModel = editorViewModel,
                    uiState = uiState,
                    settings = settings,
                    webSnapshot = webSnapshot,
                    editorState = editorState,
                    incomingVlmUri = incomingUri,
                    onConsumeIncomingUri = { incomingVlmUriFlow.value = null },
                    onShareFile = { file, title -> shareVlmFile(file, title) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractVlmUriFromIntent(intent)?.let { incomingVlmUriFlow.value = it }
    }

    private fun extractVlmUriFromIntent(intent: Intent?): Uri? {
        if (intent == null) return null
        if (intent.action == Intent.ACTION_VIEW) {
            return intent.data
        }
        return null
    }

    private fun shareVlmFile(file: File, chooserTitle: String) {
        if (!file.exists()) return
        val authority = "${packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(this, authority, file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}

@Composable
private fun VellumRootHost(
    libraryViewModel: LibraryViewModel,
    editorViewModel: NoteEditorViewModel,
    uiState: com.example.feature.library.model.LibraryUiState,
    settings: com.example.core.settings.VellumSettingsState,
    webSnapshot: com.example.feature.library.data.LibraryWebCacheManager.SnapshotBuildResult?,
    editorState: com.example.feature.editor.viewmodel.NoteEditorUiState,
    incomingVlmUri: Uri?,
    onConsumeIncomingUri: () -> Unit,
    onShareFile: (File, String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentRoute by remember { mutableStateOf<AppRoute>(AppRoute.Workspace) }
    var selectedRailTab by rememberSaveable { mutableStateOf(WorkspaceRailTab.KNOWLEDGE_BASE) }
    var filterMode by rememberSaveable { mutableStateOf(SidebarFilterMode.FOLDERS) }
    var isSidebarVisible by rememberSaveable { mutableStateOf(true) }
    var isUnfiledSelected by rememberSaveable { mutableStateOf(false) }
    var activeSettingsCategory by rememberSaveable { mutableStateOf(SettingsCategory.APPEARANCE) }

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<FolderUiModel?>(null) }
    var actionsDocument by remember { mutableStateOf<DocumentUiModel?>(null) }

    val openDocumentInCanvas: (String) -> Unit = { docId ->
        editorViewModel.openDocument(docId, fallbackTemplate = settings.defaultTemplate)
        currentRoute = AppRoute.Editor(docId)
    }

    val openVlmPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            libraryViewModel.importVlmUri(uri) { newId ->
                openDocumentInCanvas(newId)
            }
        }
    }

    val saveBackupDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { destUri: Uri? ->
        if (destUri != null) {
            scope.launch {
                val backupTemp = libraryViewModel.prepareShareableBackupFile()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(destUri)?.use { output ->
                        FileInputStream(backupTemp).use { input ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                }
                libraryViewModel.recordManualBackupSaved()
            }
        }
    }

    LaunchedEffect(incomingVlmUri) {
        if (incomingVlmUri != null) {
            libraryViewModel.importVlmUri(incomingVlmUri) { newId ->
                openDocumentInCanvas(newId)
            }
            onConsumeIncomingUri()
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        libraryViewModel.clearStatusMessage()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VellumTheme.palette.rootBackdrop)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth >= 600.dp && maxWidth > maxHeight

            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "vellum_route_transition"
            ) { route ->
                when (route) {
                    AppRoute.Workspace -> {
                        BackHandler(enabled = uiState.currentFolderId != null) {
                            val parentId = findParentFolderId(uiState.allFoldersFlat, uiState.currentFolderId)
                            libraryViewModel.selectFolder(parentId)
                        }

                        if (isLandscape) {
                            Landscape16x9Screen(
                                uiState = uiState,
                                settings = settings,
                                cacheManager = libraryViewModel.webCacheManager,
                                webSnapshot = webSnapshot,
                                selectedRailTab = selectedRailTab,
                                filterMode = filterMode,
                                isSidebarVisible = isSidebarVisible,
                                isUnfiledSelected = isUnfiledSelected,
                                onSelectRailTab = { selectedRailTab = it },
                                onSearchQueryChange = libraryViewModel::updateSearchQuery,
                                onFilterModeChange = { filterMode = it },
                                onSelectAllLibrary = {
                                    isUnfiledSelected = false
                                    libraryViewModel.setUnfiledSelected(false)
                                    libraryViewModel.selectFolder(null)
                                },
                                onSelectUnfiled = {
                                    isUnfiledSelected = true
                                    libraryViewModel.setUnfiledSelected(true)
                                    libraryViewModel.selectFolder(null)
                                },
                                onSelectFolder = { id ->
                                    isUnfiledSelected = false
                                    libraryViewModel.setUnfiledSelected(false)
                                    libraryViewModel.selectFolder(id)
                                },
                                onToggleExpand = libraryViewModel::toggleFolderExpanded,
                                onFolderLongClick = { editingFolder = it },
                                onSelectTag = { tag ->
                                    isUnfiledSelected = false
                                    libraryViewModel.setUnfiledSelected(false)
                                    libraryViewModel.selectTag(tag)
                                },
                                onClearTag = { libraryViewModel.selectTag(null) },
                                onAddClick = { showCreateSheet = true },
                                onToggleSidebar = { isSidebarVisible = !isSidebarVisible },
                                onToggleTheme = { libraryViewModel.setAmoledDark(!settings.isAmoledDark) },
                                onOpenSettings = {
                                    libraryViewModel.refreshStorageStats()
                                    currentRoute = AppRoute.Settings
                                },
                                onCycleSortOrder = {
                                    val entries = SortOrder.entries
                                    val next = entries[(uiState.sortOrder.ordinal + 1) % entries.size]
                                    libraryViewModel.updateSortOrder(next)
                                },
                                onSetFilesViewMode = libraryViewModel::updateViewMode,
                                onDocumentClick = { doc -> openDocumentInCanvas(doc.id) },
                                onDocumentLongClick = { doc -> actionsDocument = doc }
                            )
                        } else {
                            Portrait9x16Screen(
                                uiState = uiState,
                                settings = settings,
                                cacheManager = libraryViewModel.webCacheManager,
                                webSnapshot = webSnapshot,
                                selectedRailTab = selectedRailTab,
                                filterMode = filterMode,
                                isUnfiledSelected = isUnfiledSelected,
                                onSelectRailTab = { selectedRailTab = it },
                                onSearchQueryChange = libraryViewModel::updateSearchQuery,
                                onFilterModeChange = { filterMode = it },
                                onSelectAllLibrary = {
                                    isUnfiledSelected = false
                                    libraryViewModel.setUnfiledSelected(false)
                                    libraryViewModel.selectFolder(null)
                                },
                                onSelectUnfiled = {
                                    isUnfiledSelected = true
                                    libraryViewModel.setUnfiledSelected(true)
                                    libraryViewModel.selectFolder(null)
                                },
                                onSelectFolder = { id ->
                                    isUnfiledSelected = false
                                    libraryViewModel.setUnfiledSelected(false)
                                    libraryViewModel.selectFolder(id)
                                },
                                onToggleExpand = libraryViewModel::toggleFolderExpanded,
                                onFolderLongClick = { editingFolder = it },
                                onSelectTag = { tag ->
                                    isUnfiledSelected = false
                                    libraryViewModel.setUnfiledSelected(false)
                                    libraryViewModel.selectTag(tag)
                                },
                                onClearTag = { libraryViewModel.selectTag(null) },
                                onAddClick = { showCreateSheet = true },
                                onToggleTheme = { libraryViewModel.setAmoledDark(!settings.isAmoledDark) },
                                onOpenSettings = {
                                    libraryViewModel.refreshStorageStats()
                                    currentRoute = AppRoute.Settings
                                },
                                onCycleSortOrder = {
                                    val entries = SortOrder.entries
                                    val next = entries[(uiState.sortOrder.ordinal + 1) % entries.size]
                                    libraryViewModel.updateSortOrder(next)
                                },
                                onSetFilesViewMode = libraryViewModel::updateViewMode,
                                onDocumentClick = { doc -> openDocumentInCanvas(doc.id) },
                                onDocumentLongClick = { doc -> actionsDocument = doc }
                            )
                        }
                    }

                    is AppRoute.Editor -> {
                        NoteCanvasScreen(
                            uiState = editorState,
                            settings = settings,
                            viewModel = editorViewModel,
                            onShareVlmFile = { file ->
                                onShareFile(file, "Share ${editorState.title}.vlm")
                            },
                            onNavigateBack = {
                                libraryViewModel.refreshStorageStats()
                                currentRoute = AppRoute.Workspace
                            }
                        )
                    }

                    AppRoute.Settings -> {
                        BackHandler {
                            currentRoute = AppRoute.Workspace
                        }

                        SettingsScreen(
                            settings = settings,
                            storageBreakdown = uiState.storageBreakdown,
                            activeCategory = activeSettingsCategory,
                            isLandscape = isLandscape,
                            onBack = { currentRoute = AppRoute.Workspace },
                            onSelectCategory = { activeSettingsCategory = it },
                            onSetDarkTheme = libraryViewModel::setAmoledDark,
                            onSetAccentPreset = libraryViewModel::setAccentPreset,
                            onSetFrostedBlurEnabled = libraryViewModel::setFrostedBlurEnabled,
                            onSetFrostedIntensity = libraryViewModel::setFrostedGlassIntensity,
                            onSetPalmRejection = libraryViewModel::setPalmRejection,
                            onSetPressureCurve = libraryViewModel::setPressureCurve,
                            onSetPaperTemplate = libraryViewModel::setDefaultTemplate,
                            onSetAutoCollapseToolbar = libraryViewModel::setAutoCollapseToolbar,
                            onSetDefaultViewMode = libraryViewModel::updateViewMode,
                            onSetDefaultSortOrder = libraryViewModel::updateSortOrder,
                            onSetLiveFolderPreviews = libraryViewModel::setLiveFolderPreviews,
                            onSetAutoSyncCadence = libraryViewModel::setAutoSyncCadence,
                            onShareBackupArchive = {
                                libraryViewModel.exportBackupToTempAndRun { file ->
                                    onShareFile(file, "Export Vellum .vlm Backup")
                                }
                            },
                            onSaveBackupToDownloads = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                saveBackupDocumentLauncher.launch("Vellum_Backup_$stamp.vlm")
                            },
                            onClearThumbnailCache = libraryViewModel::clearThumbnailCache
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 84.dp)
        )
    }

    if (showCreateSheet) {
        CreateItemBottomSheet(
            activeFolderName = uiState.currentFolderName,
            defaultTemplate = settings.defaultTemplate,
            defaultAccentHex = settings.accentPreset.hex,
            onQuickScratchpad = {
                showCreateSheet = false
                libraryViewModel.createQuickScratchpad(uiState.currentFolderId) { newId ->
                    openDocumentInCanvas(newId)
                }
            },
            onImportVlmClick = {
                showCreateSheet = false
                openVlmPickerLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            },
            onCreateFolder = { name, hex ->
                libraryViewModel.createFolder(name, uiState.currentFolderId, hex)
                showCreateSheet = false
            },
            onCreateNote = { title, template ->
                showCreateSheet = false
                libraryViewModel.createNote(title, uiState.currentFolderId, template, settings.accentPreset.hex) { newId ->
                    openDocumentInCanvas(newId)
                }
            },
            onDismiss = { showCreateSheet = false }
        )
    }

    val folderToEdit = editingFolder
    if (folderToEdit != null) {
        FolderOptionsBottomSheet(
            folder = folderToEdit,
            onSave = { newName, newHex ->
                libraryViewModel.renameFolder(folderToEdit.id, newName)
                libraryViewModel.updateFolderColor(folderToEdit.id, newHex)
                editingFolder = null
            },
            onDeleteFolder = {
                libraryViewModel.deleteFolder(folderToEdit.id)
                editingFolder = null
            },
            onDismiss = { editingFolder = null }
        )
    }

    val docForActions = actionsDocument
    if (docForActions != null) {
        DocumentActionsBottomSheet(
            document = docForActions,
            allFolders = uiState.allFoldersFlat,
            onOpenInCanvas = {
                actionsDocument = null
                openDocumentInCanvas(docForActions.id)
            },
            onMoveToFolder = { targetId ->
                libraryViewModel.moveDocumentToFolder(docForActions.id, targetId)
                actionsDocument = null
            },
            onDeleteDocument = {
                libraryViewModel.deleteDocument(docForActions.id)
                actionsDocument = null
            },
            onDismiss = { actionsDocument = null }
        )
    }
}

private fun findParentFolderId(allFolders: List<FolderUiModel>, currentId: String?): String? {
    if (currentId == null) return null
    return allFolders.firstOrNull { it.id == currentId }?.parentId
}
