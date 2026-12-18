package com.example.data

import com.example.model.AvatarStyle
import com.example.model.FileKind
import com.example.model.FolderNode
import com.example.model.FolderTint
import com.example.model.IntegrationBadge
import com.example.model.NoteFileItem
import com.example.model.PreviewCoverStyle

object VellumSampleData {
    val initialFolders: List<FolderNode> = listOf(
        FolderNode(
            id = "general_knowledge",
            name = "General Knowledge",
            parentId = null,
            tint = FolderTint.SAGE,
            previewDocuments = listOf(
                PreviewCoverStyle.HANDWRITTEN_SKETCH,
                PreviewCoverStyle.EDITORIAL_PDF
            ),
            badges = listOf(IntegrationBadge.NOTION, IntegrationBadge.DRIVE),
            tags = listOf("onboarding", "architecture", "handbook")
        ),
        FolderNode(
            id = "onboarding",
            name = "Onboarding",
            parentId = "general_knowledge",
            tint = FolderTint.SAGE,
            previewDocuments = listOf(
                PreviewCoverStyle.HANDWRITTEN_SKETCH,
                PreviewCoverStyle.EDITORIAL_PDF
            ),
            badges = listOf(IntegrationBadge.DRIVE, IntegrationBadge.NOTION),
            tags = listOf("onboarding", "handbook")
        ),
        FolderNode(
            id = "subfolder_1",
            name = "Subfolder 1",
            parentId = "onboarding",
            tint = FolderTint.SLATE_BLUE,
            previewDocuments = listOf(PreviewCoverStyle.HANDWRITTEN_SKETCH),
            badges = listOf(IntegrationBadge.VELLUM_INK, IntegrationBadge.NOTION),
            tags = listOf("onboarding", "research")
        ),
        FolderNode(
            id = "subfolder_2",
            name = "Subfolder 2",
            parentId = "onboarding",
            tint = FolderTint.AMBER,
            previewDocuments = listOf(PreviewCoverStyle.ROADMAP_DOC),
            badges = listOf(IntegrationBadge.DRIVE, IntegrationBadge.SLACK),
            tags = listOf("onboarding", "sync")
        ),
        FolderNode(
            id = "integrations",
            name = "Integrations",
            parentId = "general_knowledge",
            tint = FolderTint.SLATE_BLUE,
            previewDocuments = listOf(PreviewCoverStyle.FLOWCHART_DIAGRAM),
            badges = listOf(IntegrationBadge.NOTION, IntegrationBadge.SLACK, IntegrationBadge.DRIVE),
            tags = listOf("sync", "architecture")
        ),
        FolderNode(
            id = "documents",
            name = "Documents",
            parentId = "general_knowledge",
            tint = FolderTint.AMBER,
            previewDocuments = listOf(PreviewCoverStyle.LINED_NOTES),
            badges = listOf(IntegrationBadge.WORD, IntegrationBadge.SLIDES),
            tags = listOf("roadmap", "handbook")
        ),
        FolderNode(
            id = "onboarding_design",
            name = "Onboarding Design",
            parentId = null,
            tint = FolderTint.TERRACOTTA,
            previewDocuments = listOf(PreviewCoverStyle.HANDWRITTEN_SKETCH),
            badges = listOf(IntegrationBadge.VELLUM_INK, IntegrationBadge.SLIDES),
            tags = listOf("design", "onboarding")
        ),
        FolderNode(
            id = "team_interviews",
            name = "Team Interviews",
            parentId = null,
            tint = FolderTint.SLATE_BLUE,
            previewDocuments = listOf(PreviewCoverStyle.EDITORIAL_PDF),
            badges = listOf(IntegrationBadge.NOTION, IntegrationBadge.VELLUM_INK),
            tags = listOf("research", "interviews")
        )
    )

    val initialFiles: List<NoteFileItem> = listOf(
        NoteFileItem(
            id = "file_onboarding_guide",
            folderId = "general_knowledge",
            name = "Onboarding-Guide.pdf",
            kind = FileKind.PDF,
            coverStyle = PreviewCoverStyle.EDITORIAL_PDF,
            addedByName = "Kevin Park",
            addedByEmail = "kevin@mail.com",
            avatarInitials = "KP",
            avatarStyle = AvatarStyle.PORTRAIT_PHOTO,
            modifiedRelative = "2h ago",
            modifiedOrder = 1,
            pageCount = 14,
            tags = listOf("onboarding", "handbook"),
            previewHeading = "Workspace Onboarding Guide",
            previewSummary = "Annotated first-week orientation notebook covering canvas gestures, layered folder taxonomy, and shared workspace etiquette.",
            previewSections = listOf(
                "01 · Workspace Topology — Organizing notebooks into General Knowledge, Integrations, and Design folios.",
                "02 · Pen & Paper Precision — Switching seamlessly between ink sketches, typed outlines, and PDF margin callouts.",
                "03 · Sync & Review Cadence — Exporting clean archival packets for cross-functional team reviews."
            )
        ),
        NoteFileItem(
            id = "file_product_roadmap",
            folderId = "general_knowledge",
            name = "Product-Roadmap.docx",
            kind = FileKind.DOCX,
            coverStyle = PreviewCoverStyle.ROADMAP_DOC,
            addedByName = "Anton Weber",
            addedByEmail = "antonwe@gmail.com",
            avatarInitials = "A",
            avatarStyle = AvatarStyle.SAGE_INITIAL,
            modifiedRelative = "Yesterday",
            modifiedOrder = 3,
            pageCount = 8,
            tags = listOf("roadmap", "architecture"),
            previewHeading = "Vellum Q3–Q4 Product Roadmap",
            previewSummary = "Phase-by-phase blueprint outlining spatial folder ergonomics, AMOLED studio surface hierarchy, and multi-device ink synchronization.",
            previewSections = listOf(
                "Phase 1 · Tactile Library UI — Pure #000000 AMOLED islands, fixed sidebar ergonomics, and synced recursive folder hierarchy.",
                "Phase 2 · Infinite Note Canvas — Vector ink engine, pressure curves, and real-time collaborative PDF markup.",
                "Phase 3 · Contextual Indexing — Instant tag clustering and cross-notebook citation backlinks."
            )
        ),
        NoteFileItem(
            id = "file_architecture_sketch",
            folderId = "general_knowledge",
            name = "Spatial-Canvas-Notes.vellum",
            kind = FileKind.NOTE,
            coverStyle = PreviewCoverStyle.HANDWRITTEN_SKETCH,
            addedByName = "Clara Jensen",
            addedByEmail = "clara@vellum.io",
            avatarInitials = "C",
            avatarStyle = AvatarStyle.OCHRE_INITIAL,
            modifiedRelative = "5h ago",
            modifiedOrder = 2,
            pageCount = 6,
            tags = listOf("design", "architecture"),
            previewHeading = "Spatial Canvas & Frosted Pocket Sketches",
            previewSummary = "Handwritten architectural notebook exploring frosted pocket folders, ink pressure curves, and cover grid density.",
            previewSections = listOf(
                "• Frosted front flap softly blurs lower 40% of peeking sheets while keeping top headers razor sharp.",
                "• Tall cover thumbnails make PDFs and handwritten notes effortless to recognize at a glance."
            )
        ),
        NoteFileItem(
            id = "file_system_flows",
            folderId = "general_knowledge",
            name = "Sync-Pipeline-Diagram.vellum",
            kind = FileKind.NOTE,
            coverStyle = PreviewCoverStyle.FLOWCHART_DIAGRAM,
            addedByName = "Marcus Lin",
            addedByEmail = "marcus@vellum.io",
            avatarInitials = "M",
            avatarStyle = AvatarStyle.SLATE_INITIAL,
            modifiedRelative = "1d ago",
            modifiedOrder = 4,
            pageCount = 5,
            tags = listOf("sync", "architecture"),
            previewHeading = "Sync Pipeline & State Flow",
            previewSummary = "Visual node diagram tracing local ink edits to encrypted cloud snapshots.",
            previewSections = listOf(
                "Node 01 · Local Vector Stroke Buffer → Instant 120Hz canvas render.",
                "Node 02 · Diff Engine → Merges metadata, tags, and thumbnail previews."
            )
        ),
        NoteFileItem(
            id = "file_welcome_rituals",
            folderId = "onboarding",
            name = "First-Week-Checklist.vellum",
            kind = FileKind.NOTE,
            coverStyle = PreviewCoverStyle.LINED_NOTES,
            addedByName = "Kevin Park",
            addedByEmail = "kevin@mail.com",
            avatarInitials = "KP",
            avatarStyle = AvatarStyle.PORTRAIT_PHOTO,
            modifiedRelative = "4h ago",
            modifiedOrder = 2,
            pageCount = 4,
            tags = listOf("onboarding", "handbook"),
            previewHeading = "First-Week Rituals & Setup",
            previewSummary = "Handwritten-style orientation checklist for new workspace collaborators.",
            previewSections = listOf(
                "• Configure your personal notebook margins and grid spacing.",
                "• Connect Drive and Notion reference folders for read-only syncing.",
                "• Review Subfolder 1 research briefs before Friday critique."
            )
        ),
        NoteFileItem(
            id = "file_glossary",
            folderId = "onboarding",
            name = "Workspace-Glossary.pdf",
            kind = FileKind.PDF,
            coverStyle = PreviewCoverStyle.EDITORIAL_PDF,
            addedByName = "Clara Jensen",
            addedByEmail = "clara@vellum.io",
            avatarInitials = "C",
            avatarStyle = AvatarStyle.OCHRE_INITIAL,
            modifiedRelative = "3d ago",
            modifiedOrder = 6,
            pageCount = 6,
            tags = listOf("onboarding", "research"),
            previewHeading = "Archival Terminology & Tags",
            previewSummary = "Shared conventions for naming folders, tagging handwritten pages, and archiving deliverables.",
            previewSections = listOf(
                "Folio: A top-level thematic container with peeking source attachments.",
                "Leaf Note: An active handwritten or structured document stored inside a folio."
            )
        ),
        NoteFileItem(
            id = "file_sub1_notes",
            folderId = "subfolder_1",
            name = "Typography-Studies.vellum",
            kind = FileKind.NOTE,
            coverStyle = PreviewCoverStyle.HANDWRITTEN_SKETCH,
            addedByName = "Anton Weber",
            addedByEmail = "antonwe@gmail.com",
            avatarInitials = "A",
            avatarStyle = AvatarStyle.SAGE_INITIAL,
            modifiedRelative = "1d ago",
            modifiedOrder = 4,
            pageCount = 5,
            tags = listOf("design", "research"),
            previewHeading = "Editorial Font Pairing Notes",
            previewSummary = "Comparing serif display headers with clean geometric sans and monospace metadata pills.",
            previewSections = listOf(
                "Display Serif: Playfair Display brings archival warmth to page headings.",
                "Technical Mono: JetBrains Mono anchors counts, dates, and file extensions."
            )
        ),
        NoteFileItem(
            id = "file_sub2_notes",
            folderId = "subfolder_2",
            name = "Mentor-Session-Log.docx",
            kind = FileKind.DOCX,
            coverStyle = PreviewCoverStyle.ROADMAP_DOC,
            addedByName = "Kevin Park",
            addedByEmail = "kevin@mail.com",
            avatarInitials = "KP",
            avatarStyle = AvatarStyle.PORTRAIT_PHOTO,
            modifiedRelative = "5d ago",
            modifiedOrder = 7,
            pageCount = 9,
            tags = listOf("onboarding", "interviews"),
            previewHeading = "Mentor Pairing & Check-in Notes",
            previewSummary = "Structured feedback notes from bi-weekly onboarding check-ins.",
            previewSections = listOf(
                "Week 1: Environment walkthrough and folder conventions.",
                "Week 2: Independent deep-dive notes on user research transcripts."
            )
        ),
        NoteFileItem(
            id = "file_sync_webhooks",
            folderId = "integrations",
            name = "Notion-Drive-Bridge.pdf",
            kind = FileKind.PDF,
            coverStyle = PreviewCoverStyle.FLOWCHART_DIAGRAM,
            addedByName = "Marcus Lin",
            addedByEmail = "marcus@vellum.io",
            avatarInitials = "M",
            avatarStyle = AvatarStyle.SLATE_INITIAL,
            modifiedRelative = "6h ago",
            modifiedOrder = 3,
            pageCount = 11,
            tags = listOf("sync", "architecture"),
            previewHeading = "Cloud Bridge & Badge Mapping",
            previewSummary = "Specification for rendering source badges on folder cards across Drive, Notion, and Slack.",
            previewSections = listOf(
                "Badge Priority: Up to three active source emblems appear cleanly along the bottom-left folder spine.",
                "Conflict Resolution: Preserves local ink strokes alongside remote PDF updates."
            )
        ),
        NoteFileItem(
            id = "file_doc_specs",
            folderId = "documents",
            name = "Annual-Brief-2026.docx",
            kind = FileKind.DOCX,
            coverStyle = PreviewCoverStyle.LINED_NOTES,
            addedByName = "Anton Weber",
            addedByEmail = "antonwe@gmail.com",
            avatarInitials = "A",
            avatarStyle = AvatarStyle.SAGE_INITIAL,
            modifiedRelative = "2d ago",
            modifiedOrder = 5,
            pageCount = 18,
            tags = listOf("roadmap", "handbook"),
            previewHeading = "2026 Studio Architecture Brief",
            previewSummary = "Executive reference packet consolidating quarterly milestones and design principles.",
            previewSections = listOf(
                "Principle 1: Calm surface hierarchy over loud neon contrast.",
                "Principle 2: Tactile depth that mirrors physical stationery."
            )
        ),
        NoteFileItem(
            id = "file_design_critique",
            folderId = "onboarding_design",
            name = "Folder-Silhouette-Study.vellum",
            kind = FileKind.NOTE,
            coverStyle = PreviewCoverStyle.HANDWRITTEN_SKETCH,
            addedByName = "Clara Jensen",
            addedByEmail = "clara@vellum.io",
            avatarInitials = "C",
            avatarStyle = AvatarStyle.OCHRE_INITIAL,
            modifiedRelative = "3h ago",
            modifiedOrder = 2,
            pageCount = 7,
            tags = listOf("design", "onboarding"),
            previewHeading = "Folder Card Elevation & Peeking Pages",
            previewSummary = "Visual explorations of stacked paper corners, crisp borders, and folder hover lift.",
            previewSections = listOf(
                "Layer 1: Precision specular bevels framing AMOLED floating islands.",
                "Layer 2: Tilted ivory PDF and note sheets tucked behind the frosted front flap."
            )
        ),
        NoteFileItem(
            id = "file_interviews_synthesis",
            folderId = "team_interviews",
            name = "Research-Synthesis-04.pdf",
            kind = FileKind.PDF,
            coverStyle = PreviewCoverStyle.EDITORIAL_PDF,
            addedByName = "Marcus Lin",
            addedByEmail = "marcus@vellum.io",
            avatarInitials = "M",
            avatarStyle = AvatarStyle.SLATE_INITIAL,
            modifiedRelative = "1d ago",
            modifiedOrder = 4,
            pageCount = 12,
            tags = listOf("research", "interviews"),
            previewHeading = "Customer Interview Takeaways",
            previewSummary = "Key patterns observed from 14 tablet and phone note-takers switching from flat folders.",
            previewSections = listOf(
                "Finding A: Users locate notebooks 2x faster when peeking page corners signal PDF vs. handwritten notes.",
                "Finding B: Collapsible folder trees keep focus uninterrupted during long reading sessions."
            )
        )
    )
}
