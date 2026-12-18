package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.VellumSampleData
import com.example.model.AccentPreset
import com.example.model.AppRoute
import com.example.model.AvatarStyle
import com.example.model.FileKind
import com.example.model.FilesViewMode
import com.example.model.FolderNode
import com.example.model.FolderTint
import com.example.model.IntegrationBadge
import com.example.model.LibrarySortOrder
import com.example.model.NoteFileItem
import com.example.model.PaperTemplate
import com.example.model.PressureCurve
import com.example.model.PreviewCoverStyle
import com.example.model.SettingsCategory
import com.example.model.SidebarFilterMode
import com.example.model.WorkspaceRailTab
import com.example.model.WorkspaceTag
import com.example.model.WorkspaceUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class VellumViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    private fun createInitialState(): WorkspaceUiState {
        val folders = VellumSampleData.initialFolders
        val files = VellumSampleData.initialFiles
        return WorkspaceUiState(
            folders = folders,
            files = files,
            folderCounts = computeRecursiveFolderCounts(folders, files)
        )
    }

    // Navigation & Full-Screen Settings
    fun openSettings() {
        _uiState.update { it.copy(currentRoute = AppRoute.SETTINGS, isPortraitDrawerOpen = false) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(currentRoute = AppRoute.WORKSPACE) }
    }

    fun selectSettingsCategory(category: SettingsCategory) {
        _uiState.update { it.copy(activeSettingsCategory = category) }
    }

    // Settings Controls (Apply Live Across Workspace)
    fun setDarkTheme(isDark: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(isAmoledDark = isDark)) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        _uiState.update { it.copy(settings = it.settings.copy(accentPreset = preset)) }
    }

    fun setFrostedGlassIntensity(intensity: Float) {
        _uiState.update { it.copy(settings = it.settings.copy(frostedGlassIntensity = intensity.coerceIn(0.25f, 1f))) }
    }

    fun setPalmRejection(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(palmRejection = enabled)) }
    }

    fun setPressureCurve(curve: PressureCurve) {
        _uiState.update { it.copy(settings = it.settings.copy(pressureCurve = curve)) }
    }

    fun setDefaultPaperTemplate(template: PaperTemplate) {
        _uiState.update { it.copy(settings = it.settings.copy(defaultPaperTemplate = template)) }
    }

    fun setAutoCollapseToolbar(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(autoCollapseToolbar = enabled)) }
    }

    fun setDefaultFilesViewMode(mode: FilesViewMode) {
        _uiState.update { it.copy(filesViewMode = mode) }
    }

    fun setDefaultSortOrder(order: LibrarySortOrder) {
        _uiState.update { it.copy(settings = it.settings.copy(defaultSortOrder = order)) }
    }

    fun setLiveFolderPreviews(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(liveFolderPreviews = enabled)) }
    }

    fun setAutoSync(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(autoSyncEnabled = enabled)) }
    }

    fun triggerManualBackup() {
        _uiState.update {
            it.copy(
                settings = it.settings.copy(lastSyncedLabel = "Backed up just now"),
                statusMessage = "Exported archival backup (${it.files.size} files)"
            )
        }
    }

    fun clearThumbnailCache() {
        _uiState.update {
            it.copy(
                settings = it.settings.copy(thumbnailCacheMb = 0.0f),
                statusMessage = "Cleared thumbnail cache"
            )
        }
    }

    // Workspace Controls
    fun selectRailTab(tab: WorkspaceRailTab) {
        _uiState.update { it.copy(selectedRailTab = tab) }
    }

    fun setFilterMode(mode: SidebarFilterMode) {
        _uiState.update { state ->
            state.copy(
                filterMode = mode,
                selectedTag = if (mode == SidebarFilterMode.FOLDERS) null else state.selectedTag
            )
        }
    }

    fun toggleFilesViewMode() {
        _uiState.update { state ->
            val next = if (state.filesViewMode == FilesViewMode.GRID) FilesViewMode.LIST else FilesViewMode.GRID
            state.copy(filesViewMode = next)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectTag(tag: String?) {
        _uiState.update { state ->
            val nextTag = if (state.selectedTag == tag) null else tag
            state.copy(selectedTag = nextTag)
        }
    }

    fun selectFolder(folderId: String) {
        _uiState.update { state ->
            state.copy(
                activeFolderId = folderId,
                selectedRailTab = WorkspaceRailTab.KNOWLEDGE_BASE,
                selectedTag = null,
                isPortraitDrawerOpen = false
            )
        }
    }

    fun toggleFolderExpanded(folderId: String) {
        _uiState.update { state ->
            val nextExpanded = state.expandedFolderIds.toMutableSet()
            if (!nextExpanded.add(folderId)) {
                nextExpanded.remove(folderId)
            }
            state.copy(expandedFolderIds = nextExpanded)
        }
    }

    fun toggleSidebar() {
        _uiState.update { it.copy(isSidebarVisible = !it.isSidebarVisible) }
    }

    fun setPortraitDrawerOpen(open: Boolean) {
        _uiState.update { it.copy(isPortraitDrawerOpen = open) }
    }

    fun openFilePreview(file: NoteFileItem) {
        _uiState.update { it.copy(previewFile = file) }
    }

    fun closeFilePreview() {
        _uiState.update { it.copy(previewFile = null) }
    }

    fun openCreateSheet() {
        _uiState.update { it.copy(isCreateSheetOpen = true) }
    }

    fun closeCreateSheet() {
        _uiState.update { it.copy(isCreateSheetOpen = false) }
    }

    fun openFolderOptions(folder: FolderNode) {
        _uiState.update { it.copy(editingFolder = folder) }
    }

    fun closeFolderOptions() {
        _uiState.update { it.copy(editingFolder = null) }
    }

    fun updateFolder(folderId: String, newName: String, newTint: FolderTint) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val updatedFolders = state.folders.map { folder ->
                if (folder.id == folderId) folder.copy(name = trimmed, tint = newTint) else folder
            }
            state.copy(
                folders = updatedFolders,
                editingFolder = null,
                statusMessage = "Updated folder \"$trimmed\""
            )
        }
    }

    /**
     * Creates a new empty folder (0 files, empty previewDocuments so ZERO peeking sheets render).
     */
    fun createFolder(name: String, tint: FolderTint = FolderTint.SAGE) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val newId = "folder_${UUID.randomUUID().toString().take(6)}"
            val newFolder = FolderNode(
                id = newId,
                name = trimmed,
                parentId = state.activeFolderId,
                tint = tint,
                previewDocuments = emptyList(), // 0 files => zero peeking documents
                badges = listOf(IntegrationBadge.VELLUM_INK),
                tags = listOf("notes")
            )
            val updatedFolders = state.folders + newFolder
            state.copy(
                folders = updatedFolders,
                folderCounts = computeRecursiveFolderCounts(updatedFolders, state.files),
                expandedFolderIds = state.expandedFolderIds + state.activeFolderId,
                isCreateSheetOpen = false,
                statusMessage = "Created folder \"$trimmed\""
            )
        }
    }

    /**
     * Creates a new note and updates ONLY the target folder's (and its ancestors') saved preview snapshot.
     */
    fun createNote(title: String, summary: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val normalizedName = if (trimmed.contains(".")) trimmed else "$trimmed.vellum"
        val coverStyle = when (uiState.value.settings.defaultPaperTemplate) {
            PaperTemplate.RULED -> PreviewCoverStyle.LINED_NOTES
            PaperTemplate.GRID, PaperTemplate.DOTTED -> PreviewCoverStyle.FLOWCHART_DIAGRAM
            PaperTemplate.BLANK -> PreviewCoverStyle.HANDWRITTEN_SKETCH
        }
        _uiState.update { state ->
            val newFile = NoteFileItem(
                id = "note_${UUID.randomUUID().toString().take(6)}",
                folderId = state.activeFolderId,
                name = normalizedName,
                kind = FileKind.NOTE,
                coverStyle = coverStyle,
                addedByName = "You",
                addedByEmail = "studio@vellum.io",
                avatarInitials = "V",
                avatarStyle = AvatarStyle.SAGE_INITIAL,
                modifiedRelative = "Just now",
                modifiedOrder = 0,
                pageCount = 1,
                tags = listOf("notes", "draft"),
                previewHeading = trimmed,
                previewSummary = summary.ifBlank { "Fresh blank archival sheet ready for handwriting, diagrams, and structured highlights." },
                previewSections = listOf(
                    "01 · Initial Capture — Added inside ${state.folders.find { it.id == state.activeFolderId }?.name ?: "Library"}.",
                    "02 · Template — Created with ${state.settings.defaultPaperTemplate.label} paper preset."
                )
            )
            val updatedFiles = listOf(newFile) + state.files
            val ancestorIds = collectAncestorIds(state.activeFolderId, state.folders)
            val updatedFolders = state.folders.map { folder ->
                if (folder.id in ancestorIds) {
                    val nextDocs = (listOf(coverStyle) + folder.previewDocuments).distinct().take(2)
                    folder.copy(previewDocuments = nextDocs)
                } else {
                    folder
                }
            }
            state.copy(
                folders = updatedFolders,
                files = updatedFiles,
                folderCounts = computeRecursiveFolderCounts(updatedFolders, updatedFiles),
                isCreateSheetOpen = false,
                previewFile = newFile,
                statusMessage = "Added \"$normalizedName\""
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun computeTags(state: WorkspaceUiState): List<WorkspaceTag> {
        val counts = mutableMapOf<String, Int>()
        state.files.forEach { file ->
            file.tags.forEach { tag ->
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        return counts.entries
            .sortedByDescending { it.value }
            .map { WorkspaceTag(name = it.key, count = it.value) }
    }

    fun visibleChildFolders(state: WorkspaceUiState): List<FolderNode> {
        val query = state.searchQuery.trim()
        val base = if (query.isNotEmpty()) {
            state.folders.filter {
                it.id != state.activeFolderId &&
                    it.name.contains(query, ignoreCase = true)
            }
        } else {
            state.folders.filter { it.parentId == state.activeFolderId }
        }
        return if (state.selectedTag != null) {
            base.filter { state.selectedTag in it.tags }
        } else {
            base
        }
    }

    fun visibleFiles(state: WorkspaceUiState): List<NoteFileItem> {
        val query = state.searchQuery.trim()
        val tag = state.selectedTag
        val filtered = state.files.filter { file ->
            val matchesQuery = query.isEmpty() ||
                file.name.contains(query, ignoreCase = true) ||
                file.previewHeading.contains(query, ignoreCase = true)
            val matchesTag = tag == null || tag in file.tags
            val matchesFolder = if (query.isNotEmpty() || tag != null) {
                true
            } else {
                file.folderId == state.activeFolderId
            }
            matchesQuery && matchesTag && matchesFolder
        }
        return when (state.settings.defaultSortOrder) {
            LibrarySortOrder.MODIFIED -> filtered.sortedBy { it.modifiedOrder }
            LibrarySortOrder.NAME -> filtered.sortedBy { it.previewHeading.lowercase() }
            LibrarySortOrder.PAGES -> filtered.sortedByDescending { it.pageCount }
        }
    }

    companion object {
        private fun collectAncestorIds(startFolderId: String, folders: List<FolderNode>): Set<String> {
            val map = folders.associateBy { it.id }
            val result = mutableSetOf<String>()
            var current: FolderNode? = map[startFolderId]
            while (current != null && result.add(current.id)) {
                current = current.parentId?.let { map[it] }
            }
            return result
        }

        fun computeRecursiveFolderCounts(
            folders: List<FolderNode>,
            files: List<NoteFileItem>
        ): Map<String, Int> {
            val directFileCounts = files.groupingBy { it.folderId }.eachCount()
            val childrenByParent = folders.groupBy { it.parentId }
            val memo = mutableMapOf<String, Int>()

            fun countFor(folderId: String, visiting: MutableSet<String>): Int {
                memo[folderId]?.let { return it }
                if (!visiting.add(folderId)) return 0
                val direct = directFileCounts[folderId] ?: 0
                val childrenSum = childrenByParent[folderId].orEmpty()
                    .sumOf { child -> countFor(child.id, visiting) }
                visiting.remove(folderId)
                val total = direct + childrenSum
                memo[folderId] = total
                return total
            }

            folders.forEach { folder ->
                countFor(folder.id, mutableSetOf())
            }
            return memo
        }
    }
}
