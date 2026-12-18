package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.VellumSampleData
import com.example.model.AvatarStyle
import com.example.model.FileKind
import com.example.model.FolderNode
import com.example.model.IntegrationBadge
import com.example.model.NoteFileItem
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

    private val _uiState = MutableStateFlow(
        createInitialState()
    )
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    private fun createInitialState(): WorkspaceUiState {
        val folders = VellumSampleData.initialFolders
        val files = VellumSampleData.initialFiles
        return WorkspaceUiState(
            isDarkTheme = true,
            folders = folders,
            files = files,
            folderCounts = computeRecursiveFolderCounts(folders, files)
        )
    }

    fun setDarkTheme(isDark: Boolean) {
        _uiState.update { it.copy(isDarkTheme = isDark) }
    }

    fun openSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun closeSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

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
            val next = if (state.filesViewMode == com.example.model.FilesViewMode.GRID) {
                com.example.model.FilesViewMode.LIST
            } else {
                com.example.model.FilesViewMode.GRID
            }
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

    fun togglePortraitDrawer() {
        _uiState.update { it.copy(isPortraitDrawerOpen = !it.isPortraitDrawerOpen) }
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

    fun createFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val newId = "folder_${UUID.randomUUID().toString().take(6)}"
            val tints = com.example.model.FolderTint.entries
            val tint = tints[state.folders.size % tints.size]
            val newFolder = FolderNode(
                id = newId,
                name = trimmed,
                parentId = state.activeFolderId,
                tint = tint,
                peekStyle = com.example.model.PreviewCoverStyle.LINED_NOTES,
                badges = listOf(IntegrationBadge.VELLUM_INK),
                hasPeekingPages = true,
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

    fun createNote(title: String, summary: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val normalizedName = if (trimmed.contains(".")) trimmed else "$trimmed.vellum"
        _uiState.update { state ->
            val newFile = NoteFileItem(
                id = "note_${UUID.randomUUID().toString().take(6)}",
                folderId = state.activeFolderId,
                name = normalizedName,
                kind = FileKind.NOTE,
                coverStyle = com.example.model.PreviewCoverStyle.HANDWRITTEN_SKETCH,
                addedByName = "You",
                addedByEmail = "studio@vellum.io",
                avatarInitials = "V",
                avatarStyle = AvatarStyle.SAGE_INITIAL,
                modifiedRelative = "Just now",
                pageCount = 1,
                tags = listOf("notes", "draft"),
                previewHeading = trimmed,
                previewSummary = summary.ifBlank { "Fresh blank archival sheet ready for handwriting, diagrams, and structured highlights." },
                previewSections = listOf(
                    "01 · Initial Capture — Added inside ${state.folders.find { it.id == state.activeFolderId }?.name ?: "Library"}.",
                    "02 · Next Step — Tap to expand ink tools and margin annotations in Phase 2."
                )
            )
            val updatedFiles = listOf(newFile) + state.files
            state.copy(
                files = updatedFiles,
                folderCounts = computeRecursiveFolderCounts(state.folders, updatedFiles),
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
        return state.files.filter { file ->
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
    }

    companion object {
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
