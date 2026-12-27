package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.database.DocumentType
import com.example.core.database.VellumDatabase
import com.example.core.settings.SettingsRepository
import com.example.feature.editor.ui.NoteCanvasScreen
import com.example.feature.editor.viewmodel.NoteEditorViewModel
import com.example.feature.library.data.LibraryRepository
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.SidebarFilterMode
import com.example.feature.library.model.SortOrder
import com.example.feature.library.viewmodel.LibraryViewModel
import com.example.ui.components.CreateItemBottomSheet
import com.example.ui.components.FloatingDocumentOptionsContent
import com.example.ui.components.FloatingFolderOptionsContent
import com.example.ui.components.FloatingItemOptionsPopover
import com.example.ui.components.TrashConfirmBottomSheet
import com.example.ui.components.VellumLaunchOverlay
import com.example.ui.components.VoicePlayerBottomSheet
import com.example.ui.components.VoiceRecorderBottomSheet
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

private data class AnchoredFolderOptions(
    val folder: FolderUiModel,
    val anchorRect: Rect?
)

private data class AnchoredDocOptions(
    val document: DocumentUiModel,
    val anchorRect: Rect?
)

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
        val mimeType = if (file.extension.equals("m4a", ignoreCase = true)) {
            "audio/mp4"
        } else {
            "application/zip"
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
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
    var filterMode by rememberSaveable { mutableStateOf(SidebarFilterMode.FOLDERS) }
    var isSidebarVisible by rememberSaveable { mutableStateOf(true) }
    var isUnfiledSelected by rememberSaveable { mutableStateOf(false) }
    var isTrashSelected by rememberSaveable { mutableStateOf(false) }

    // Cross-boundary drag-and-drop hit testing map for sidebar directory rows
    val sidebarRowBounds = remember { mutableStateMapOf<String, Rect>() }
    var hoveredDropTargetKey by remember { mutableStateOf<String?>(null) }

    // Launch animation gating
    var isWebReady by remember { mutableStateOf(false) }
    var showLaunchOverlay by rememberSaveable { mutableStateOf(true) }

    // Sheets & side-anchored floating options popovers
    var showCreateSheet by remember { mutableStateOf(false) }
    var createInitialModeFolder by remember { mutableStateOf(false) }
    var createParentFolderOverride by remember { mutableStateOf<String?>(null) }
    var createParentFolderNameOverride by remember { mutableStateOf<String?>(null) }
    var editingFolderOptions by remember { mutableStateOf<AnchoredFolderOptions?>(null) }
    var actionsDocOptions by remember { mutableStateOf<AnchoredDocOptions?>(null) }
    var showEmptyTrashSheet by remember { mutableStateOf(false) }
    var showVoiceRecorderSheet by remember { mutableStateOf(false) }
    var playingVoiceDoc by remember { mutableStateOf<DocumentUiModel?>(null) }

    val micPermissionDeniedMsg = context.getString(R.string.msg_mic_permission_denied)
    val askAiComingSoonMsg = context.getString(R.string.msg_ask_ai_coming_soon)

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            showVoiceRecorderSheet = true
        } else {
            libraryViewModel.showStatusMessage(micPermissionDeniedMsg)
        }
    }

    val openVoiceRecorderWithPermission: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            showVoiceRecorderSheet = true
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val openDocumentInCanvas: (String) -> Unit = { docId ->
        editorViewModel.openDocument(docId, fallbackTemplate = settings.defaultTemplate)
        currentRoute = AppRoute.Editor(docId)
    }

    val openDocumentSmart: (DocumentUiModel) -> Unit = { doc ->
        if (doc.type == DocumentType.VOICE) {
            playingVoiceDoc = doc
        } else {
            openDocumentInCanvas(doc.id)
        }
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

    val launchImportPicker: () -> Unit = {
        openVlmPickerLauncher.launch(
            arrayOf("application/pdf", "application/zip", "application/octet-stream", "*/*")
        )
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

    val handleSelectAllLibrary: () -> Unit = {
        isUnfiledSelected = false
        isTrashSelected = false
        libraryViewModel.setTrashSelected(false)
        libraryViewModel.setUnfiledSelected(false)
        libraryViewModel.selectFolder(null)
    }

    val handleSelectUnfiled: () -> Unit = {
        isTrashSelected = false
        isUnfiledSelected = true
        libraryViewModel.setTrashSelected(false)
        libraryViewModel.setUnfiledSelected(true)
        libraryViewModel.selectFolder(null)
    }

    val handleSelectTrash: () -> Unit = {
        isUnfiledSelected = false
        isTrashSelected = true
        libraryViewModel.setUnfiledSelected(false)
        libraryViewModel.setTrashSelected(true)
        libraryViewModel.selectFolder(null)
    }

    val handleSelectFolder: (String?) -> Unit = { id ->
        isUnfiledSelected = false
        isTrashSelected = false
        libraryViewModel.setTrashSelected(false)
        libraryViewModel.setUnfiledSelected(false)
        libraryViewModel.selectFolder(id)
    }

    val handleSelectTag: (String) -> Unit = { tag ->
        isUnfiledSelected = false
        isTrashSelected = false
        libraryViewModel.setTrashSelected(false)
        libraryViewModel.setUnfiledSelected(false)
        libraryViewModel.selectTag(tag)
    }

    val handleDropItemOnFolder: (String, String, String) -> Unit = { itemType, itemId, targetFolderId ->
        if (itemType == "folder") {
            libraryViewModel.moveFolder(itemId, targetFolderId)
        } else {
            libraryViewModel.moveDocumentToFolder(itemId, targetFolderId)
        }
    }

    val handleExternalDragMove: (String, String, androidx.compose.ui.geometry.Offset) -> Unit = { itemType, itemId, rootPos ->
        val hit = sidebarRowBounds.entries.firstOrNull { (key, bounds) ->
            bounds.contains(rootPos) && !(itemType == "folder" && key == itemId)
        }?.key
        hoveredDropTargetKey = hit
    }

    val handleExternalDragEnd: (String, String, androidx.compose.ui.geometry.Offset) -> Unit = { itemType, itemId, rootPos ->
        val hit = sidebarRowBounds.entries.firstOrNull { (key, bounds) ->
            bounds.contains(rootPos) && !(itemType == "folder" && key == itemId)
        }?.key
        hoveredDropTargetKey = null
        when (hit) {
            null -> Unit
            "trash" -> {
                if (itemType == "folder") libraryViewModel.trashFolder(itemId)
                else libraryViewModel.trashDocument(itemId)
            }
            "unfiled" -> {
                if (itemType == "folder") libraryViewModel.moveFolder(itemId, null)
                else libraryViewModel.moveDocumentToFolder(itemId, null)
            }
            else -> {
                if (itemType == "folder") libraryViewModel.moveFolder(itemId, hit)
                else libraryViewModel.moveDocumentToFolder(itemId, hit)
            }
        }
    }

    val handleCycleSortOrder: () -> Unit = {
        val entries = SortOrder.entries
        val next = entries[(uiState.sortOrder.ordinal + 1) % entries.size]
        libraryViewModel.updateSortOrder(next)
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
                        BackHandler(enabled = uiState.currentFolderId != null || isTrashSelected) {
                            if (isTrashSelected) {
                                handleSelectAllLibrary()
                            } else {
                                val parentId = findParentFolderId(uiState.allFoldersFlat, uiState.currentFolderId)
                                libraryViewModel.selectFolder(parentId)
                            }
                        }

                        if (isLandscape) {
                            Landscape16x9Screen(
                                uiState = uiState,
                                settings = settings,
                                cacheManager = libraryViewModel.webCacheManager,
                                webSnapshot = webSnapshot,
                                filterMode = filterMode,
                                isSidebarVisible = isSidebarVisible,
                                isUnfiledSelected = isUnfiledSelected,
                                isTrashSelected = isTrashSelected,
                                highlightedDropKey = hoveredDropTargetKey,
                                onSidebarRowBoundsChanged = { key, bounds -> sidebarRowBounds[key] = bounds },
                                onSearchQueryChange = libraryViewModel::updateSearchQuery,
                                onFilterModeChange = { filterMode = it },
                                onSelectAllLibrary = handleSelectAllLibrary,
                                onSelectUnfiled = handleSelectUnfiled,
                                onSelectTrash = handleSelectTrash,
                                onTrashLongClick = { if (uiState.trashedCount > 0) showEmptyTrashSheet = true },
                                onEmptyTrash = { if (uiState.trashedCount > 0) showEmptyTrashSheet = true },
                                onSelectFolder = handleSelectFolder,
                                onToggleExpand = libraryViewModel::toggleFolderExpanded,
                                onFolderLongClick = { folder, rect ->
                                    actionsDocOptions = null
                                    editingFolderOptions = AnchoredFolderOptions(folder, rect)
                                },
                                onSelectTag = handleSelectTag,
                                onClearTag = { libraryViewModel.selectTag(null) },
                                onAddClick = {
                                    createInitialModeFolder = false
                                    createParentFolderOverride = null
                                    createParentFolderNameOverride = null
                                    showCreateSheet = true
                                },
                                onToggleSidebar = { isSidebarVisible = !isSidebarVisible },
                                onToggleTheme = { dark -> libraryViewModel.setAmoledDark(dark) },
                                onOpenSettings = {
                                    libraryViewModel.refreshStorageStats()
                                    currentRoute = AppRoute.Settings
                                },
                                onCycleSortOrder = handleCycleSortOrder,
                                onSetFilesViewMode = libraryViewModel::updateViewMode,
                                onDocumentClick = openDocumentSmart,
                                onDocumentLongClick = { doc, rect ->
                                    editingFolderOptions = null
                                    actionsDocOptions = AnchoredDocOptions(doc, rect)
                                },
                                onDropItemOnFolder = handleDropItemOnFolder,
                                onExternalDragMove = handleExternalDragMove,
                                onExternalDragEnd = handleExternalDragEnd,
                                onExternalDragCancel = { hoveredDropTargetKey = null },
                                onWebReady = { isWebReady = true },
                                onQuickNoteClick = {
                                    val targetId = if (isTrashSelected) null else uiState.currentFolderId
                                    libraryViewModel.createQuickScratchpad(targetId) { newId ->
                                        openDocumentInCanvas(newId)
                                    }
                                },
                                onVoiceNoteClick = openVoiceRecorderWithPermission,
                                onImportClick = launchImportPicker,
                                onAskAiClick = { libraryViewModel.showStatusMessage(askAiComingSoonMsg) },
                                onSelectFilterChip = libraryViewModel::selectFilterChip
                            )
                        } else {
                            Portrait9x16Screen(
                                uiState = uiState,
                                settings = settings,
                                cacheManager = libraryViewModel.webCacheManager,
                                webSnapshot = webSnapshot,
                                filterMode = filterMode,
                                isUnfiledSelected = isUnfiledSelected,
                                isTrashSelected = isTrashSelected,
                                onSearchQueryChange = libraryViewModel::updateSearchQuery,
                                onFilterModeChange = { filterMode = it },
                                onSelectAllLibrary = handleSelectAllLibrary,
                                onSelectUnfiled = handleSelectUnfiled,
                                onSelectTrash = handleSelectTrash,
                                onTrashLongClick = { if (uiState.trashedCount > 0) showEmptyTrashSheet = true },
                                onEmptyTrash = { if (uiState.trashedCount > 0) showEmptyTrashSheet = true },
                                onSelectFolder = handleSelectFolder,
                                onToggleExpand = libraryViewModel::toggleFolderExpanded,
                                onFolderLongClick = { folder, rect ->
                                    actionsDocOptions = null
                                    editingFolderOptions = AnchoredFolderOptions(folder, rect)
                                },
                                onSelectTag = handleSelectTag,
                                onClearTag = { libraryViewModel.selectTag(null) },
                                onAddClick = {
                                    createInitialModeFolder = false
                                    createParentFolderOverride = null
                                    createParentFolderNameOverride = null
                                    showCreateSheet = true
                                },
                                onToggleTheme = { dark -> libraryViewModel.setAmoledDark(dark) },
                                onOpenSettings = {
                                    libraryViewModel.refreshStorageStats()
                                    currentRoute = AppRoute.Settings
                                },
                                onCycleSortOrder = handleCycleSortOrder,
                                onSetFilesViewMode = libraryViewModel::updateViewMode,
                                onDocumentClick = openDocumentSmart,
                                onDocumentLongClick = { doc, rect ->
                                    editingFolderOptions = null
                                    actionsDocOptions = AnchoredDocOptions(doc, rect)
                                },
                                onDropItemOnFolder = handleDropItemOnFolder,
                                onExternalDragMove = handleExternalDragMove,
                                onExternalDragEnd = handleExternalDragEnd,
                                onExternalDragCancel = { hoveredDropTargetKey = null },
                                onWebReady = { isWebReady = true },
                                onQuickNoteClick = {
                                    val targetId = if (isTrashSelected) null else uiState.currentFolderId
                                    libraryViewModel.createQuickScratchpad(targetId) { newId ->
                                        openDocumentInCanvas(newId)
                                    }
                                },
                                onVoiceNoteClick = openVoiceRecorderWithPermission,
                                onImportClick = launchImportPicker,
                                onAskAiClick = { libraryViewModel.showStatusMessage(askAiComingSoonMsg) },
                                onSelectFilterChip = libraryViewModel::selectFilterChip
                            )
                        }
                    }

                    is AppRoute.Editor -> {
                        NoteCanvasScreen(
                            uiState = editorState,
                            settings = settings,
                            viewModel = editorViewModel,
                            onSetPalmRejection = libraryViewModel::setPalmRejection,
                            onSaveToolSettings = libraryViewModel::saveToolSettings,
                            onSaveRecentColors = libraryViewModel::saveRecentColors,
                            onSaveToolbarConfig = libraryViewModel::saveToolbarConfig,
                            availableNotes = (uiState.recentDocuments + uiState.documents)
                                .distinctBy { it.id }
                                .filter { it.id != editorState.documentId }
                                .map { it.id to it.title },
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
                        SettingsScreen(
                            settings = settings,
                            storageBreakdown = uiState.storageBreakdown,
                            onBack = { currentRoute = AppRoute.Workspace },
                            onSetDarkTheme = libraryViewModel::setAmoledDark,
                            onSetAccentPreset = libraryViewModel::setAccentPreset,
                            onSetLaunchSoundEnabled = libraryViewModel::setLaunchSoundEnabled,
                            onSetPalmRejection = libraryViewModel::setPalmRejection,
                            onSetPressureCurve = libraryViewModel::setPressureCurve,
                            onSetPaperTemplate = libraryViewModel::setDefaultTemplate,
                            onSetAutoCollapseToolbar = libraryViewModel::setAutoCollapseToolbar,
                            onSetDefaultViewMode = libraryViewModel::updateViewMode,
                            onSetDefaultSortOrder = libraryViewModel::updateSortOrder,
                            onSetCardSizeMode = libraryViewModel::setCardSizeMode,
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

        // Side-anchored floating options window for long-pressed folder
        val folderPopover = editingFolderOptions
        if (folderPopover != null && currentRoute == AppRoute.Workspace) {
            val folderToEdit = folderPopover.folder
            FloatingItemOptionsPopover(
                anchorRect = folderPopover.anchorRect,
                onDismiss = { editingFolderOptions = null },
                testTag = "floating_folder_options_popover"
            ) {
                FloatingFolderOptionsContent(
                    folder = folderToEdit,
                    allFolders = uiState.allFoldersFlat,
                    onSave = { newName, newHex ->
                        libraryViewModel.renameFolder(folderToEdit.id, newName)
                        libraryViewModel.updateFolderColor(folderToEdit.id, newHex)
                        editingFolderOptions = null
                    },
                    onNewSubfolder = {
                        editingFolderOptions = null
                        createInitialModeFolder = true
                        createParentFolderOverride = folderToEdit.id
                        createParentFolderNameOverride = folderToEdit.name
                        showCreateSheet = true
                    },
                    onCopyFolder = {
                        libraryViewModel.copyFolder(folderToEdit.id)
                        editingFolderOptions = null
                    },
                    onMoveFolder = { targetParentId ->
                        libraryViewModel.moveFolder(folderToEdit.id, targetParentId)
                        editingFolderOptions = null
                    },
                    onTrashFolder = {
                        libraryViewModel.trashFolder(folderToEdit.id)
                        editingFolderOptions = null
                    },
                    onRestoreFolder = {
                        libraryViewModel.restoreFolder(folderToEdit.id)
                        editingFolderOptions = null
                    },
                    onDeleteForever = {
                        libraryViewModel.deleteFolder(folderToEdit.id)
                        editingFolderOptions = null
                    },
                    onDismiss = { editingFolderOptions = null }
                )
            }
        }

        // Side-anchored floating options window for long-pressed document
        val docPopover = actionsDocOptions
        if (docPopover != null && currentRoute == AppRoute.Workspace) {
            val docForActions = docPopover.document
            FloatingItemOptionsPopover(
                anchorRect = docPopover.anchorRect,
                onDismiss = { actionsDocOptions = null },
                testTag = "floating_document_options_popover"
            ) {
                FloatingDocumentOptionsContent(
                    document = docForActions,
                    allFolders = uiState.allFoldersFlat,
                    onOpenInCanvas = {
                        actionsDocOptions = null
                        openDocumentSmart(docForActions)
                    },
                    onRenameDocument = { newTitle ->
                        libraryViewModel.renameDocument(docForActions.id, newTitle)
                        actionsDocOptions = null
                    },
                    onCopyDocument = {
                        libraryViewModel.copyDocument(docForActions.id)
                        actionsDocOptions = null
                    },
                    onExportDocument = {
                        val title = docForActions.title
                        val isVoice = docForActions.type == DocumentType.VOICE
                        actionsDocOptions = null
                        libraryViewModel.exportDocumentToFile(docForActions.id) { file, shareTitle ->
                            val ext = if (isVoice) "m4a" else "vlm"
                            onShareFile(file, "Export $title.$ext ($shareTitle)")
                        }
                    },
                    onMoveToFolder = { targetId ->
                        libraryViewModel.moveDocumentToFolder(docForActions.id, targetId)
                        actionsDocOptions = null
                    },
                    onTrashDocument = {
                        libraryViewModel.trashDocument(docForActions.id)
                        actionsDocOptions = null
                    },
                    onRestoreDocument = {
                        libraryViewModel.restoreDocument(docForActions.id)
                        actionsDocOptions = null
                    },
                    onDeleteForever = {
                        libraryViewModel.deleteDocument(docForActions.id)
                        actionsDocOptions = null
                    },
                    onDismiss = { actionsDocOptions = null }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        )

        // Borderless Freenotes-inspired launch animation masking WebView cold start
        VellumLaunchOverlay(
            isVisible = showLaunchOverlay,
            isWebReady = isWebReady,
            soundEnabled = settings.launchSoundEnabled,
            onFinished = { showLaunchOverlay = false }
        )
    }

    if (showCreateSheet) {
        val targetParentId = createParentFolderOverride ?: if (isTrashSelected) null else uiState.currentFolderId
        val targetFolderName = createParentFolderNameOverride ?: if (isTrashSelected) "Library" else uiState.currentFolderName
        CreateItemBottomSheet(
            activeFolderName = targetFolderName,
            defaultTemplate = settings.defaultTemplate,
            defaultAccentHex = settings.accentPreset.hex,
            initialModeFolder = createInitialModeFolder,
            onQuickScratchpad = {
                showCreateSheet = false
                libraryViewModel.createQuickScratchpad(targetParentId) { newId ->
                    openDocumentInCanvas(newId)
                }
            },
            onImportVlmClick = {
                showCreateSheet = false
                openVlmPickerLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            },
            onCreateFolder = { name, hex ->
                libraryViewModel.createFolder(name, targetParentId, hex)
                showCreateSheet = false
            },
            onCreateNote = { title, template, canvasMode ->
                showCreateSheet = false
                libraryViewModel.createNote(
                    title = title,
                    folderId = targetParentId,
                    template = template,
                    accentColorHex = settings.accentPreset.hex,
                    canvasMode = canvasMode
                ) { newId ->
                    openDocumentInCanvas(newId)
                }
            },
            onDismiss = { showCreateSheet = false }
        )
    }

    if (showEmptyTrashSheet) {
        TrashConfirmBottomSheet(
            trashedCount = uiState.trashedCount,
            onConfirmEmpty = {
                libraryViewModel.emptyTrash()
                showEmptyTrashSheet = false
            },
            onDismiss = { showEmptyTrashSheet = false }
        )
    }

    if (showVoiceRecorderSheet) {
        val targetParentId = if (isTrashSelected) null else uiState.currentFolderId
        val targetFolderName = if (isTrashSelected) "Library" else uiState.currentFolderName
        VoiceRecorderBottomSheet(
            targetFolderName = targetFolderName,
            onDismiss = { showVoiceRecorderSheet = false },
            onSaveRecording = { title, durationSeconds, tempFile ->
                showVoiceRecorderSheet = false
                libraryViewModel.createVoiceNote(
                    title = title,
                    folderId = targetParentId,
                    durationSeconds = durationSeconds,
                    sourceAudioFile = tempFile
                )
            }
        )
    }

    val voiceDoc = playingVoiceDoc
    if (voiceDoc != null) {
        val audioFile = remember(voiceDoc.id) {
            libraryViewModel.getVoiceNoteFile(voiceDoc.id)
        }
        VoicePlayerBottomSheet(
            document = voiceDoc,
            audioFile = audioFile,
            onDismiss = { playingVoiceDoc = null },
            onMoveToTrash = {
                libraryViewModel.trashDocument(voiceDoc.id)
                playingVoiceDoc = null
            },
            onRename = { newTitle ->
                libraryViewModel.renameDocument(voiceDoc.id, newTitle)
                playingVoiceDoc = voiceDoc.copy(title = newTitle)
            }
        )
    }
}

private fun findParentFolderId(allFolders: List<FolderUiModel>, currentId: String?): String? {
    if (currentId == null) return null
    return allFolders.firstOrNull { it.id == currentId }?.parentId
}
