package com.example.feature.library.model

import com.example.core.database.DocumentType
import com.example.core.settings.StorageBreakdown

enum class SortOrder(val label: String) {
    MODIFIED("Modified"),
    NAME("Name"),
    PAGES("Pages")
}

enum class LibraryViewMode {
    GRID,
    LIST
}

enum class SidebarFilterMode {
    FOLDERS,
    TAGS
}

enum class WorkspaceRailTab {
    HOME,
    KNOWLEDGE_BASE,
    SYNC,
    INSIGHTS
}

enum class LibraryFilterChip(val label: String) {
    ALL("All"),
    NOTES("Notes"),
    PDFS("PDFs"),
    VOICE("Voice")
}

data class FolderUiModel(
    val id: String,
    val name: String,
    val parentId: String?,
    val accentColorHex: String,
    val fileCount: Int,
    val previewThumbnails: List<String>,
    val isExpanded: Boolean,
    val children: List<FolderUiModel>,
    val isTrashed: Boolean = false
)

data class DocumentUiModel(
    val id: String,
    val folderId: String?,
    val title: String,
    val type: DocumentType,
    val pageCount: Int,
    val thumbnailPath: String?,
    val vlmPath: String?,
    val tags: List<String>,
    val lastModifiedFormatted: String,
    val isTrashed: Boolean = false
)

data class TagUiModel(
    val name: String,
    val count: Int
)

data class LibraryUiState(
    val folderTree: List<FolderUiModel> = emptyList(),
    val allFoldersFlat: List<FolderUiModel> = emptyList(),
    val currentFolderId: String? = null,
    val currentFolderName: String = "Library",
    val childFolders: List<FolderUiModel> = emptyList(),
    val documents: List<DocumentUiModel> = emptyList(),
    val recentDocuments: List<DocumentUiModel> = emptyList(),
    val trashedFolders: List<FolderUiModel> = emptyList(),
    val trashedDocuments: List<DocumentUiModel> = emptyList(),
    val trashedCount: Int = 0,
    val allDocumentsCount: Int = 0,
    val unfiledDocumentsCount: Int = 0,
    val totalPagesCount: Int = 0,
    val tags: List<TagUiModel> = emptyList(),
    val selectedTag: String? = null,
    val expandedFolderIds: Set<String> = emptySet(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.MODIFIED,
    val viewMode: LibraryViewMode = LibraryViewMode.GRID,
    val activeFilterChip: LibraryFilterChip = LibraryFilterChip.ALL,
    val storageBreakdown: StorageBreakdown = StorageBreakdown(),
    val statusMessage: String? = null
)
