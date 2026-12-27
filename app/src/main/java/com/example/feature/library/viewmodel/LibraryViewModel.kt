package com.example.feature.library.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.DocumentEntity
import com.example.core.database.DocumentType
import com.example.core.database.FolderEntity
import com.example.core.database.PageTemplate
import com.example.core.settings.AccentPreset
import com.example.core.settings.AutoSyncCadence
import com.example.core.settings.CardSizeMode
import com.example.core.settings.PressureCurve
import com.example.core.settings.SettingsRepository
import com.example.core.settings.StorageBreakdown
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.data.LibraryRepository
import com.example.feature.library.data.LibraryWebCacheManager
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.LibraryFilterChip
import com.example.feature.library.model.LibraryUiState
import com.example.feature.library.model.LibraryViewMode
import com.example.feature.library.model.SortOrder
import com.example.feature.library.model.TagUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val currentFolderIdFlow = MutableStateFlow<String?>(null)
    private val expandedFolderIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val searchQueryFlow = MutableStateFlow("")
    private val sortOrderFlow = MutableStateFlow(SortOrder.MODIFIED)
    private val viewModeFlow = MutableStateFlow(LibraryViewMode.GRID)
    private val selectedTagFlow = MutableStateFlow<String?>(null)
    private val storageBreakdownFlow = MutableStateFlow(StorageBreakdown())
    private val statusMessageFlow = MutableStateFlow<String?>(null)
    private val isUnfiledSelectedFlow = MutableStateFlow(false)
    private val isTrashSelectedFlow = MutableStateFlow(false)
    private val activeFilterChipFlow = MutableStateFlow(LibraryFilterChip.ALL)

    val webCacheManager: LibraryWebCacheManager
        get() = repository.webCacheManager

    val settingsState: StateFlow<VellumSettingsState> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = VellumSettingsState()
        )

    private data class ControlState(
        val currentFolderId: String?,
        val expandedFolderIds: Set<String>,
        val searchQuery: String,
        val sortOrder: SortOrder,
        val viewMode: LibraryViewMode,
        val selectedTag: String?,
        val storageBreakdown: StorageBreakdown,
        val statusMessage: String?,
        val activeFilterChip: LibraryFilterChip
    )

    private val controlStateFlow = combine(
        currentFolderIdFlow,
        expandedFolderIdsFlow,
        searchQueryFlow,
        sortOrderFlow,
        viewModeFlow,
        selectedTagFlow,
        storageBreakdownFlow,
        statusMessageFlow,
        activeFilterChipFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ControlState(
            currentFolderId = values[0] as String?,
            expandedFolderIds = values[1] as Set<String>,
            searchQuery = values[2] as String,
            sortOrder = values[3] as SortOrder,
            viewMode = values[4] as LibraryViewMode,
            selectedTag = values[5] as String?,
            storageBreakdown = values[6] as StorageBreakdown,
            statusMessage = values[7] as String?,
            activeFilterChip = values[8] as LibraryFilterChip
        )
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        repository.observeFolders(),
        repository.observeDocuments(),
        controlStateFlow
    ) { folders, documents, controls ->
        buildUiState(folders, documents, controls)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LibraryUiState()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val webSnapshotState: StateFlow<LibraryWebCacheManager.SnapshotBuildResult?> = combine(
        repository.observeFolders(),
        repository.observeDocuments(),
        uiState,
        settingsState,
        combine(isUnfiledSelectedFlow, isTrashSelectedFlow) { unfiled, trash -> unfiled to trash }
    ) { folders, documents, state, settings, flags ->
        SnapshotInputs(folders, documents, state, settings, flags.first, flags.second)
    }.mapLatest { inputs ->
        repository.webCacheManager.buildAndPersistSnapshot(
            uiState = inputs.state,
            settings = inputs.settings,
            isUnfiledSelected = inputs.isUnfiled,
            isTrashSelected = inputs.isTrash,
            allFoldersRaw = inputs.folders,
            allDocsRaw = inputs.documents
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = null
    )

    private data class SnapshotInputs(
        val folders: List<FolderEntity>,
        val documents: List<DocumentEntity>,
        val state: LibraryUiState,
        val settings: VellumSettingsState,
        val isUnfiled: Boolean,
        val isTrash: Boolean
    )

    init {
        viewModelScope.launch {
            repository.seedSampleTreeIfEmpty()
            val initialSettings = settingsRepository.settingsFlow.first()
            viewModeFlow.value = initialSettings.defaultViewMode
            sortOrderFlow.value = initialSettings.defaultSortOrder
            refreshStorageStats()
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            storageBreakdownFlow.value = repository.getWorkspaceStats()
        }
    }

    fun selectFolder(folderId: String?) {
        selectedTagFlow.value = null
        currentFolderIdFlow.value = folderId
    }

    fun setUnfiledSelected(selected: Boolean) {
        isUnfiledSelectedFlow.value = selected
        if (selected) isTrashSelectedFlow.value = false
    }

    fun setTrashSelected(selected: Boolean) {
        isTrashSelectedFlow.value = selected
        if (selected) {
            isUnfiledSelectedFlow.value = false
            selectedTagFlow.value = null
            currentFolderIdFlow.value = null
        }
    }

    fun selectTag(tag: String?) {
        isTrashSelectedFlow.value = false
        selectedTagFlow.value = if (selectedTagFlow.value == tag) null else tag
    }

    fun selectFilterChip(chip: LibraryFilterChip) {
        activeFilterChipFlow.value = chip
    }

    fun toggleFolderExpanded(folderId: String) {
        expandedFolderIdsFlow.update { current ->
            if (folderId in current) current - folderId else current + folderId
        }
    }

    fun createFolder(name: String, parentId: String?, accentColorHex: String = "#5B7E6C") {
        viewModelScope.launch {
            val createdId = repository.createFolder(name, parentId, accentColorHex)
            if (createdId.isNotEmpty() && parentId != null) {
                expandedFolderIdsFlow.update { it + parentId }
            }
        }
    }

    fun renameFolder(folderId: String, newName: String) {
        viewModelScope.launch {
            repository.renameFolder(folderId, newName)
        }
    }

    fun updateFolderColor(folderId: String, hex: String) {
        viewModelScope.launch {
            repository.updateFolderColor(folderId, hex)
        }
    }

    fun moveFolder(folderId: String, targetParentId: String?) {
        viewModelScope.launch {
            val moved = repository.moveFolder(folderId, targetParentId)
            if (moved) {
                if (targetParentId != null) {
                    expandedFolderIdsFlow.update { it + targetParentId }
                }
                statusMessageFlow.value = "Moved folder"
            } else {
                statusMessageFlow.value = "Cannot move folder into itself"
            }
        }
    }

    fun copyFolder(folderId: String, targetParentId: String? = null) {
        viewModelScope.launch {
            val copiedId = repository.copyFolder(folderId, targetParentId)
            if (copiedId != null) {
                refreshStorageStats()
                statusMessageFlow.value = "Duplicated folder"
            }
        }
    }

    fun trashFolder(folderId: String) {
        viewModelScope.launch {
            repository.trashFolder(folderId)
            expandedFolderIdsFlow.update { it - folderId }
            if (currentFolderIdFlow.value == folderId) {
                currentFolderIdFlow.value = null
            }
            statusMessageFlow.value = "Moved folder to Trash"
        }
    }

    fun restoreFolder(folderId: String) {
        viewModelScope.launch {
            repository.restoreFolder(folderId)
            statusMessageFlow.value = "Restored folder"
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            expandedFolderIdsFlow.update { it - folderId }
            if (currentFolderIdFlow.value == folderId) {
                currentFolderIdFlow.value = null
            }
            refreshStorageStats()
            statusMessageFlow.value = "Deleted permanently"
        }
    }

    fun createNote(
        title: String,
        folderId: String?,
        template: PageTemplate,
        accentColorHex: String = settingsState.value.accentPreset.hex,
        canvasMode: com.example.core.vlm.VlmCanvasMode = com.example.core.vlm.VlmCanvasMode.PAGED,
        onCreated: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val docId = repository.createNote(
                title = title,
                folderId = folderId,
                template = template,
                accentColorHex = accentColorHex,
                canvasMode = canvasMode
            )
            refreshStorageStats()
            if (docId.isNotEmpty()) {
                onCreated?.invoke(docId)
            }
        }
    }

    fun createQuickScratchpad(
        folderId: String?,
        onCreated: (String) -> Unit
    ) {
        val stamp = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date())
        createNote(
            title = "Scratchpad $stamp",
            folderId = folderId,
            template = settingsState.value.defaultTemplate,
            accentColorHex = settingsState.value.accentPreset.hex,
            onCreated = onCreated
        )
    }

    fun createVoiceNote(
        title: String,
        folderId: String?,
        durationSeconds: Int,
        sourceAudioFile: File,
        onCreated: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val docId = repository.createVoiceNote(
                title = title,
                folderId = folderId,
                durationSeconds = durationSeconds,
                sourceAudioFile = sourceAudioFile
            )
            sourceAudioFile.delete()
            refreshStorageStats()
            if (docId != null) {
                statusMessageFlow.value = "Saved voice note"
                onCreated?.invoke(docId)
            } else {
                statusMessageFlow.value = "Could not save voice note"
            }
        }
    }

    fun getVoiceNoteFile(docId: String): File = repository.getVoiceNoteFile(docId)

    fun importVlmUri(uri: Uri, targetFolderId: String? = currentFolderIdFlow.value, onImported: (String) -> Unit) {
        viewModelScope.launch {
            val importedId = repository.importVlmFromUri(uri, targetFolderId)
            refreshStorageStats()
            if (importedId != null) {
                statusMessageFlow.value = "Imported Vellum package"
                onImported(importedId)
            } else {
                statusMessageFlow.value = "Could not open .vlm package"
            }
        }
    }

    fun renameDocument(docId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameDocument(docId, newTitle)
            statusMessageFlow.value = "Renamed note"
        }
    }

    fun copyDocument(docId: String, targetFolderId: String? = null) {
        viewModelScope.launch {
            val copied = repository.copyDocument(docId, targetFolderId)
            if (copied != null) {
                refreshStorageStats()
                statusMessageFlow.value = "Duplicated note"
            }
        }
    }

    fun moveDocumentToFolder(docId: String, targetFolderId: String?) {
        viewModelScope.launch {
            repository.moveDocumentToFolder(docId, targetFolderId)
            statusMessageFlow.value = "Moved document"
        }
    }

    fun trashDocument(docId: String) {
        viewModelScope.launch {
            repository.trashDocument(docId)
            statusMessageFlow.value = "Moved note to Trash"
        }
    }

    fun restoreDocument(docId: String) {
        viewModelScope.launch {
            repository.restoreDocument(docId)
            statusMessageFlow.value = "Restored note"
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            repository.deleteDocument(docId)
            refreshStorageStats()
            statusMessageFlow.value = "Deleted permanently"
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            refreshStorageStats()
            statusMessageFlow.value = "Trash emptied"
        }
    }

    fun exportDocumentToFile(docId: String, onReady: (File, String) -> Unit) {
        viewModelScope.launch {
            val doc = repository.getDocumentById(docId) ?: return@launch
            val file = repository.prepareDocumentExportFile(docId) ?: return@launch
            onReady(file, "Export ${doc.title}.vlm")
        }
    }

    fun setLaunchSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLaunchSoundEnabled(enabled) }
    }

    fun setCardSizeMode(mode: CardSizeMode) {
        viewModelScope.launch { settingsRepository.setCardSizeMode(mode) }
    }

    fun showStatusMessage(message: String) {
        statusMessageFlow.value = message
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun updateSortOrder(order: SortOrder) {
        sortOrderFlow.value = order
        viewModelScope.launch {
            settingsRepository.setDefaultSortOrder(order)
        }
    }

    fun updateViewMode(mode: LibraryViewMode) {
        viewModeFlow.value = mode
        viewModelScope.launch {
            settingsRepository.setDefaultViewMode(mode)
        }
    }

    fun toggleViewMode() {
        val next = if (viewModeFlow.value == LibraryViewMode.GRID) LibraryViewMode.LIST else LibraryViewMode.GRID
        updateViewMode(next)
    }

    fun setAmoledDark(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmoledDark(enabled) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { settingsRepository.setAccentPreset(preset) }
    }

    fun setFrostedBlurEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFrostedBlurEnabled(enabled) }
    }

    fun setFrostedGlassIntensity(intensity: Float) {
        viewModelScope.launch { settingsRepository.setFrostedGlassIntensity(intensity) }
    }

    fun setPalmRejection(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPalmRejection(enabled) }
    }

    fun saveToolSettings(map: Map<com.example.core.vlm.VlmPenStyle, com.example.core.settings.PerToolSettings>) {
        viewModelScope.launch { settingsRepository.saveToolSettings(map) }
    }

    fun saveRecentColors(colors: List<String>) {
        viewModelScope.launch { settingsRepository.saveRecentColors(colors) }
    }

    fun saveToolbarConfig(config: com.example.core.settings.ToolbarConfig) {
        viewModelScope.launch { settingsRepository.saveToolbarConfig(config) }
    }

    fun setPressureCurve(curve: PressureCurve) {
        viewModelScope.launch { settingsRepository.setPressureCurve(curve) }
    }

    fun setDefaultTemplate(template: PageTemplate) {
        viewModelScope.launch { settingsRepository.setDefaultTemplate(template) }
    }

    fun setAutoCollapseToolbar(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoCollapseToolbar(enabled) }
    }

    fun setLiveFolderPreviews(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLiveFolderPreviews(enabled) }
    }

    fun setAutoSyncCadence(cadence: AutoSyncCadence) {
        viewModelScope.launch { settingsRepository.setAutoSyncCadence(cadence) }
    }

    fun clearThumbnailCache() {
        viewModelScope.launch {
            storageBreakdownFlow.value = repository.clearThumbnailCache()
            statusMessageFlow.value = "Thumbnail cache cleared"
        }
    }

    suspend fun prepareShareableBackupFile(): File {
        val file = repository.createShareableBackupFile()
        val stamp = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date())
        settingsRepository.setLastBackupLabel("Backed up $stamp")
        refreshStorageStats()
        return file
    }

    fun exportBackupToTempAndRun(onReady: (File) -> Unit) {
        viewModelScope.launch {
            val file = prepareShareableBackupFile()
            onReady(file)
        }
    }

    fun recordManualBackupSaved() {
        viewModelScope.launch {
            val stamp = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date())
            settingsRepository.setLastBackupLabel("Saved to Downloads · $stamp")
            statusMessageFlow.value = "Backup saved as .vlm archive"
        }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = null
    }

    private fun buildUiState(
        allFoldersRaw: List<FolderEntity>,
        allDocumentsRaw: List<DocumentEntity>,
        controls: ControlState
    ): LibraryUiState {
        val folders = allFoldersRaw.filter { !it.isTrashed }
        val documents = allDocumentsRaw.filter { !it.isTrashed }
        val trashedFoldersRaw = allFoldersRaw.filter { it.isTrashed }
        val trashedFolderIds = trashedFoldersRaw.map { it.id }.toSet()
        val trashedDocsRaw = allDocumentsRaw.filter { it.isTrashed }

        // Only surface top-level trashed folders (whose parent isn't also trashed) and docs outside trashed folders
        val trashedRootFolders = trashedFoldersRaw
            .filter { it.parentId == null || it.parentId !in trashedFolderIds }
            .sortedByDescending { it.trashedAt ?: it.createdAt }
        val trashedDocsVisible = trashedDocsRaw
            .filter { it.folderId == null || it.folderId !in trashedFolderIds }
            .sortedByDescending { it.trashedAt ?: it.lastModified }

        val folderById = folders.associateBy { it.id }
        val childrenByParent = folders.groupBy { it.parentId }
        val docsByFolder = documents.groupBy { it.folderId }

        val effectiveFolderId = controls.currentFolderId?.takeIf { folderById.containsKey(it) }
        val effectiveFolderName = effectiveFolderId?.let { folderById[it]?.name } ?: "Library"

        val branchDocsMemo = mutableMapOf<String, List<DocumentEntity>>()
        fun collectBranchDocuments(folderId: String, visiting: MutableSet<String>): List<DocumentEntity> {
            branchDocsMemo[folderId]?.let { return it }
            if (!visiting.add(folderId)) return emptyList()
            val directDocs = docsByFolder[folderId].orEmpty()
            val childBranchDocs = childrenByParent[folderId].orEmpty()
                .flatMap { child -> collectBranchDocuments(child.id, visiting) }
            visiting.remove(folderId)
            val combined = directDocs + childBranchDocs
            branchDocsMemo[folderId] = combined
            return combined
        }

        val uiModelById = mutableMapOf<String, FolderUiModel>()
        fun buildFolderUiModel(entity: FolderEntity, visiting: MutableSet<String>): FolderUiModel {
            uiModelById[entity.id]?.let { return it }
            if (!visiting.add(entity.id)) {
                return FolderUiModel(
                    id = entity.id,
                    name = entity.name,
                    parentId = entity.parentId,
                    accentColorHex = entity.accentColorHex,
                    fileCount = 0,
                    previewThumbnails = emptyList(),
                    isExpanded = entity.id in controls.expandedFolderIds,
                    children = emptyList(),
                    isTrashed = false
                )
            }
            val childModels = childrenByParent[entity.id].orEmpty()
                .sortedWith(compareBy<FolderEntity> { it.sortOrder }.thenBy { it.createdAt })
                .map { child -> buildFolderUiModel(child, visiting) }

            val branchDocs = collectBranchDocuments(entity.id, mutableSetOf())
            val realFileCount = branchDocs.size
            val previewThumbnails = if (realFileCount == 0) {
                emptyList()
            } else {
                branchDocs
                    .sortedByDescending { it.lastModified }
                    .mapNotNull { it.thumbnailPath }
                    .take(3)
            }
            visiting.remove(entity.id)

            return FolderUiModel(
                id = entity.id,
                name = entity.name,
                parentId = entity.parentId,
                accentColorHex = entity.accentColorHex,
                fileCount = realFileCount,
                previewThumbnails = previewThumbnails,
                isExpanded = entity.id in controls.expandedFolderIds,
                children = childModels,
                isTrashed = false
            ).also { uiModelById[entity.id] = it }
        }

        val rootTree = childrenByParent[null].orEmpty()
            .sortedWith(compareBy<FolderEntity> { it.sortOrder }.thenBy { it.createdAt })
            .map { root -> buildFolderUiModel(root, mutableSetOf()) }

        folders.forEach { folder ->
            if (!uiModelById.containsKey(folder.id)) {
                buildFolderUiModel(folder, mutableSetOf())
            }
        }

        val allFlat = folders
            .sortedWith(compareBy<FolderEntity> { it.sortOrder }.thenBy { it.createdAt })
            .mapNotNull { uiModelById[it.id] }

        val query = controls.searchQuery.trim()
        val visibleChildFolders = if (query.isNotEmpty()) {
            folders
                .filter { it.name.contains(query, ignoreCase = true) }
                .mapNotNull { uiModelById[it.id] }
        } else if (controls.selectedTag != null) {
            emptyList()
        } else {
            childrenByParent[effectiveFolderId].orEmpty()
                .sortedWith(compareBy<FolderEntity> { it.sortOrder }.thenBy { it.createdAt })
                .mapNotNull { uiModelById[it.id] }
        }

        val filteredDocs = when {
            query.isNotEmpty() -> documents.filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.tagsCsv.contains(query, ignoreCase = true)
            }
            controls.selectedTag != null -> documents.filter { doc ->
                doc.tagsCsv.split(',').any { it.trim().equals(controls.selectedTag, ignoreCase = true) }
            }
            else -> docsByFolder[effectiveFolderId].orEmpty()
        }.let { docs ->
            when (controls.activeFilterChip) {
                LibraryFilterChip.ALL -> docs
                LibraryFilterChip.NOTES -> docs.filter { it.type == DocumentType.NOTE || it.type == DocumentType.DOCX }
                LibraryFilterChip.PDFS -> docs.filter { it.type == DocumentType.PDF }
                LibraryFilterChip.VOICE -> docs.filter { it.type == DocumentType.VOICE }
            }
        }

        val sortedDocs = sortAndMapDocs(filteredDocs, controls.sortOrder)
        val recentDocs = sortAndMapDocs(documents, SortOrder.MODIFIED).take(4)

        val trashedFolderModels = trashedRootFolders.map { entity ->
            val docsInFolder = trashedDocsRaw.filter { it.folderId == entity.id }
            FolderUiModel(
                id = entity.id,
                name = entity.name,
                parentId = entity.parentId,
                accentColorHex = entity.accentColorHex,
                fileCount = docsInFolder.size,
                previewThumbnails = docsInFolder.mapNotNull { it.thumbnailPath }.take(3),
                isExpanded = false,
                children = emptyList(),
                isTrashed = true
            )
        }
        val trashedDocModels = sortAndMapDocs(trashedDocsVisible, SortOrder.MODIFIED)

        val tagCounts = mutableMapOf<String, Int>()
        documents.forEach { doc ->
            doc.tagsCsv.split(',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { tag ->
                    tagCounts[tag] = (tagCounts[tag] ?: 0) + 1
                }
        }
        val tagModels = tagCounts.entries
            .sortedByDescending { it.value }
            .map { TagUiModel(name = it.key, count = it.value) }

        return LibraryUiState(
            folderTree = rootTree,
            allFoldersFlat = allFlat,
            currentFolderId = effectiveFolderId,
            currentFolderName = effectiveFolderName,
            childFolders = visibleChildFolders,
            documents = sortedDocs,
            recentDocuments = recentDocs,
            trashedFolders = trashedFolderModels,
            trashedDocuments = trashedDocModels,
            trashedCount = trashedFolderModels.size + trashedDocModels.size,
            allDocumentsCount = documents.size,
            unfiledDocumentsCount = docsByFolder[null].orEmpty().size,
            totalPagesCount = documents.sumOf { it.pageCount },
            tags = tagModels,
            selectedTag = controls.selectedTag,
            expandedFolderIds = controls.expandedFolderIds,
            searchQuery = controls.searchQuery,
            sortOrder = controls.sortOrder,
            viewMode = controls.viewMode,
            activeFilterChip = controls.activeFilterChip,
            storageBreakdown = controls.storageBreakdown,
            statusMessage = controls.statusMessage
        )
    }

    private fun sortAndMapDocs(docs: List<DocumentEntity>, order: SortOrder): List<DocumentUiModel> {
        return when (order) {
            SortOrder.MODIFIED -> docs.sortedByDescending { it.lastModified }
            SortOrder.NAME -> docs.sortedBy { it.title.lowercase() }
            SortOrder.PAGES -> docs.sortedByDescending { it.pageCount }
        }.map { doc ->
            DocumentUiModel(
                id = doc.id,
                folderId = doc.folderId,
                title = doc.title,
                type = doc.type,
                pageCount = doc.pageCount,
                thumbnailPath = doc.thumbnailPath,
                vlmPath = doc.vlmPath,
                tags = doc.tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                lastModifiedFormatted = formatRelativeTime(doc.lastModified),
                isTrashed = doc.isTrashed
            )
        }
    }

    private fun formatRelativeTime(timestampMs: Long): String {
        val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        val days = diffMs / 86_400_000L
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            else -> "${days}d ago"
        }
    }

    companion object {
        fun factory(
            repository: LibraryRepository,
            settingsRepository: SettingsRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
                        return LibraryViewModel(repository, settingsRepository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
