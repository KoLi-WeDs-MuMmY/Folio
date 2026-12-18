package com.example.model

enum class WorkspaceRailTab {
    HOME,
    KNOWLEDGE_BASE,
    SYNC,
    INSIGHTS
}

enum class SidebarFilterMode {
    FOLDERS,
    TAGS
}

enum class FilesViewMode {
    GRID,
    LIST
}

enum class FolderTint {
    SAGE,
    SLATE_BLUE,
    AMBER,
    TERRACOTTA
}

enum class PreviewCoverStyle {
    HANDWRITTEN_SKETCH,
    FLOWCHART_DIAGRAM,
    LINED_NOTES,
    EDITORIAL_PDF,
    ROADMAP_DOC
}

enum class IntegrationBadge {
    DRIVE,
    NOTION,
    SLACK,
    WORD,
    SLIDES,
    VELLUM_INK
}

enum class FileKind {
    PDF,
    DOCX,
    NOTE
}

enum class AvatarStyle {
    PORTRAIT_PHOTO,
    SAGE_INITIAL,
    OCHRE_INITIAL,
    SLATE_INITIAL
}

data class FolderNode(
    val id: String,
    val name: String,
    val parentId: String?,
    val tint: FolderTint = FolderTint.SAGE,
    val peekStyle: PreviewCoverStyle = PreviewCoverStyle.HANDWRITTEN_SKETCH,
    val badges: List<IntegrationBadge>,
    val hasPeekingPages: Boolean = true,
    val tags: List<String> = emptyList()
)

data class NoteFileItem(
    val id: String,
    val folderId: String,
    val name: String,
    val kind: FileKind,
    val coverStyle: PreviewCoverStyle = PreviewCoverStyle.EDITORIAL_PDF,
    val addedByName: String,
    val addedByEmail: String,
    val avatarInitials: String,
    val avatarStyle: AvatarStyle,
    val modifiedRelative: String,
    val pageCount: Int,
    val tags: List<String>,
    val previewHeading: String,
    val previewSummary: String,
    val previewSections: List<String>
)

data class WorkspaceTag(
    val name: String,
    val count: Int
)

data class WorkspaceUiState(
    val isDarkTheme: Boolean = true,
    val selectedRailTab: WorkspaceRailTab = WorkspaceRailTab.KNOWLEDGE_BASE,
    val filterMode: SidebarFilterMode = SidebarFilterMode.FOLDERS,
    val filesViewMode: FilesViewMode = FilesViewMode.GRID,
    val searchQuery: String = "",
    val selectedTag: String? = null,
    val activeFolderId: String = "general_knowledge",
    val expandedFolderIds: Set<String> = setOf("general_knowledge", "onboarding"),
    val folders: List<FolderNode> = emptyList(),
    val files: List<NoteFileItem> = emptyList(),
    val folderCounts: Map<String, Int> = emptyMap(),
    val isSidebarVisible: Boolean = true,
    val isPortraitDrawerOpen: Boolean = false,
    val previewFile: NoteFileItem? = null,
    val isCreateSheetOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val statusMessage: String? = null
)
