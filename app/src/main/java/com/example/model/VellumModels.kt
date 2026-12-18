package com.example.model

enum class AppRoute {
    WORKSPACE,
    SETTINGS
}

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

enum class LibrarySortOrder {
    MODIFIED,
    NAME,
    PAGES
}

enum class AccentPreset(val label: String) {
    SAGE("Sage"),
    SLATE_BLUE("Slate Blue"),
    WARM_OCHRE("Warm Ochre"),
    TERRACOTTA("Terracotta")
}

enum class PressureCurve(val label: String) {
    SOFT("Soft"),
    BALANCED("Balanced"),
    FIRM("Firm")
}

enum class PaperTemplate(val label: String) {
    BLANK("Blank"),
    RULED("Ruled"),
    GRID("Grid"),
    DOTTED("Dotted")
}

enum class SettingsCategory(val label: String) {
    APPEARANCE("Appearance"),
    CANVAS_STYLUS("Canvas & Stylus"),
    LIBRARY_FOLDERS("Library & Folders"),
    SYNC_BACKUP("Sync & Backup"),
    STORAGE_ABOUT("Storage & About")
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
    val previewDocuments: List<PreviewCoverStyle> = emptyList(),
    val badges: List<IntegrationBadge> = emptyList(),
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
    val modifiedOrder: Int,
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

data class WorkspaceSettingsState(
    val isAmoledDark: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.SAGE,
    val frostedGlassIntensity: Float = 0.72f,
    val palmRejection: Boolean = true,
    val pressureCurve: PressureCurve = PressureCurve.BALANCED,
    val defaultPaperTemplate: PaperTemplate = PaperTemplate.RULED,
    val autoCollapseToolbar: Boolean = false,
    val defaultSortOrder: LibrarySortOrder = LibrarySortOrder.MODIFIED,
    val liveFolderPreviews: Boolean = true,
    val autoSyncEnabled: Boolean = true,
    val cloudProviderLabel: String = "Vellum Cloud · Connected",
    val lastSyncedLabel: String = "Synced 2m ago",
    val thumbnailCacheMb: Float = 38.4f,
    val notesStorageMb: Float = 214.0f,
    val pdfStorageMb: Float = 492.5f
)

data class WorkspaceUiState(
    val currentRoute: AppRoute = AppRoute.WORKSPACE,
    val activeSettingsCategory: SettingsCategory = SettingsCategory.APPEARANCE,
    val settings: WorkspaceSettingsState = WorkspaceSettingsState(),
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
    val editingFolder: FolderNode? = null,
    val statusMessage: String? = null
)
