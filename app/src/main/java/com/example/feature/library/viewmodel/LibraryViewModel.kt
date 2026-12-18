package com.example.feature.library.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.database.PageTemplate
import com.example.core.settings.AccentPreset
import com.example.core.settings.AutoSyncCadence
import com.example.core.settings.PressureCurve
import com.example.core.settings.SettingsRepository
import com.example.core.settings.StorageBreakdown
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.data.LibraryRepository
import com.example.feature.library.data.LibraryWebCacheManager
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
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
        val statusMessage: String?
    )

    private val controlStateFlow = combine(
        currentFolderIdFlow,
        expandedFolderIdsFlow,
        searchQueryFlow,
        sortOrderFlow,
        viewModeFlow,
        selectedTagFlow,
        storageBreakdownFlow,
        statusMessageFlow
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
            statusMessage = values[7] as String?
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
        isUnfiledSelectedFlow
    ) { folders, documents, state, settings, isUnfiled ->
        SnapshotInputs(folders, documents, state, settings, isUnfiled)
    }.mapLatest { inputs ->
        repository.webCacheManager.buildAndPersistSnapshot(
            uiState = inputs.state,
            settings = inputs.settings,
            isUnfiledSelected = inputs.isUnfiled,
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
        val isUnfiled: Boolean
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
    }

    fun selectTag(tag: String?) {
        selectedTagFlow.value = if (selectedTagFlow.value == tag) null else tag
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

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
            expandedFolderIdsFlow.update { it - folderId }
            refreshStorageStats()
        }
    }

    fun createNote(
        title: String,
        folderId: String?,
        template: PageTemplate,
        accentColorHex: String = settingsState.value.accentPreset.hex,
        onCreated: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val docId = repository.createNote(
                title = title,
                folderId = folderId,
                template = template,
                accentColorHex = accentColorHex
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

    fun moveDocumentToFolder(docId: String, targetFolderId: String?) {
        viewModelScope.launch {
            repository.moveDocumentToFolder(docId, targetFolderId)
            statusMessageFlow.value = "Moved document"
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            repository.deleteDocument(docId)
            refreshStorageStats()
        }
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
        folders: List<FolderEntity>,
        documents: List<DocumentEntity>,
        controls: ControlState
    ): LibraryUiState {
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
                    children = emptyList()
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
                children = childModels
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
        }

        val sortedDocs = sortAndMapDocs(filteredDocs, controls.sortOrder)
        val recentDocs = sortAndMapDocs(documents, SortOrder.MODIFIED).take(4)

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
            allDocumentsCount = documents.size,
            totalPagesCount = documents.sumOf { it.pageCount },
            tags = tagModels,
            selectedTag = controls.selectedTag,
            expandedFolderIds = controls.expandedFolderIds,
            searchQuery = controls.searchQuery,
            sortOrder = controls.sortOrder,
            viewMode = controls.viewMode,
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
                lastModifiedFormatted = formatRelativeTime(doc.lastModified)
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
