package com.example.feature.library.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.core.database.DocumentEntity
import com.example.core.database.DocumentType
import com.example.core.database.FolderEntity
import com.example.core.database.PageEntity
import com.example.core.database.PageTemplate
import com.example.core.database.VellumDatabase
import com.example.core.settings.StorageBreakdown
import com.example.core.vlm.BundledGlbPreset
import com.example.core.vlm.GlbMeshLoader
import com.example.core.vlm.VlmEmbed
import com.example.core.vlm.VlmManifest
import com.example.core.vlm.VlmPackageManager
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmStrokePoint
import com.example.core.vlm.VlmTapeMask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class LibraryRepository(
    private val appContext: Context,
    private val database: VellumDatabase
) {
    private val folderDao = database.folderDao()
    private val documentDao = database.documentDao()
    private val pageDao = database.pageDao()
    private val customTemplateDao = database.customTemplateDao()

    private val packagesDir: File
        get() = File(appContext.filesDir, "vlm_packages").apply { mkdirs() }

    private val workspacesRootDir: File
        get() = File(appContext.filesDir, "workspaces").apply { mkdirs() }

    private val voiceNotesDir: File
        get() = File(appContext.filesDir, "voice_notes").apply { mkdirs() }

    private val customTemplatesDir: File
        get() = File(appContext.filesDir, "custom_templates").apply { mkdirs() }

    private val thumbnailsCacheDir: File
        get() = File(appContext.cacheDir, "thumbnails").apply { mkdirs() }

    private val backupsDir: File
        get() = File(appContext.cacheDir, "backups").apply { mkdirs() }

    val webCacheManager: LibraryWebCacheManager = LibraryWebCacheManager(appContext)

    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAllFolders()

    fun observeDocuments(): Flow<List<DocumentEntity>> = documentDao.observeAllDocuments()

    fun observeCustomTemplates(): Flow<List<com.example.core.database.CustomTemplateEntity>> =
        customTemplateDao.observeAllTemplates()

    suspend fun saveCustomTemplate(template: com.example.core.database.CustomTemplateEntity) =
        withContext(Dispatchers.IO) {
            customTemplateDao.upsertTemplate(template)
        }

    suspend fun deleteCustomTemplate(id: String) = withContext(Dispatchers.IO) {
        val existing = customTemplateDao.getTemplateById(id)
        existing?.backgroundImagePath?.let { path ->
            runCatching { File(path).delete() }
        }
        customTemplateDao.deleteTemplateById(id)
    }

    suspend fun copyTemplateBackgroundImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(customTemplatesDir, "tpl_${UUID.randomUUID()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            file.absolutePath
        }.getOrNull()
    }

    fun observePagesForDocument(documentId: String): Flow<List<PageEntity>> =
        pageDao.observePagesForDocument(documentId)

    fun getVlmFile(docId: String): File = File(packagesDir, "$docId.vlm")

    fun getWorkspaceDir(docId: String): File = File(workspacesRootDir, docId)

    fun getVoiceNoteFile(docId: String): File = File(voiceNotesDir, "$docId.m4a")

    fun getThumbnailCacheFile(docId: String): File = File(thumbnailsCacheDir, "$docId.png")

    suspend fun getDocumentById(docId: String): DocumentEntity? = withContext(Dispatchers.IO) {
        documentDao.getDocumentById(docId)
    }

    /**
     * Seeds a clean starter tree once when the database is empty:
     * - "General Notes" containing 2 rich .vlm NOTE packages with real rendered Page-1 PNG thumbnails
     * - "Archive" containing 0 documents (verifies 0-file folders render zero peeking sheets)
     */
    suspend fun seedSampleTreeIfEmpty() = withContext(Dispatchers.IO) {
        val shouldSeed = folderDao.countFolders() == 0 && documentDao.countDocuments() == 0
        if (!shouldSeed) return@withContext

        val now = System.currentTimeMillis()
        val generalId = UUID.randomUUID().toString()
        val archiveId = UUID.randomUUID().toString()

        val doc1Id = UUID.randomUUID().toString()
        val doc2Id = UUID.randomUUID().toString()

        // Pack 2 starter .vlm archives with real Page-1 thumbnails & starter ink
        val doc1Page = VlmPageJson(
            template = PageTemplate.RULED,
            strokes = listOf(
                VlmStroke(
                    id = "seed_s1",
                    colorHex = "#5B7E6C",
                    strokeWidth = 5f,
                    points = listOf(
                        VlmStrokePoint(120f, 250f),
                        VlmStrokePoint(280f, 225f),
                        VlmStrokePoint(460f, 260f),
                        VlmStrokePoint(690f, 235f)
                    )
                ),
                VlmStroke(
                    id = "seed_s2",
                    colorHex = "#1E2325",
                    strokeWidth = 4f,
                    points = listOf(
                        VlmStrokePoint(130f, 340f),
                        VlmStrokePoint(340f, 345f),
                        VlmStrokePoint(590f, 338f)
                    )
                )
            ),
            tapeMasks = listOf(
                VlmTapeMask(
                    id = "seed_tape_1",
                    x = 120f,
                    y = 430f,
                    width = 340f,
                    height = 56f,
                    label = "Tap to reveal key takeaway"
                )
            )
        )
        val doc1Vlm = packStarterPackage(
            docId = doc1Id,
            title = "Project Kickoff Notes",
            folderId = generalId,
            accentColorHex = "#5B7E6C",
            tags = listOf("onboarding", "roadmap"),
            page = doc1Page,
            createdAt = now - 7_200_000L,
            lastModified = now - 3_600_000L
        )

        val doc2Workspace = getWorkspaceDir(doc2Id).apply { mkdirs() }
        val assetsDir = File(doc2Workspace, "assets").apply { mkdirs() }
        val presetName = BundledGlbPreset.POLYHEDRON.fileName
        GlbMeshLoader.writeBundledGlb(BundledGlbPreset.POLYHEDRON, File(assetsDir, presetName))

        val doc2Page = VlmPageJson(
            template = PageTemplate.GRID,
            strokes = listOf(
                VlmStroke(
                    id = "seed_g1",
                    colorHex = "#4C6478",
                    strokeWidth = 4.5f,
                    points = listOf(
                        VlmStrokePoint(140f, 220f),
                        VlmStrokePoint(340f, 220f),
                        VlmStrokePoint(340f, 340f),
                        VlmStrokePoint(140f, 340f),
                        VlmStrokePoint(140f, 220f)
                    )
                ),
                VlmStroke(
                    id = "seed_g2",
                    colorHex = "#B06756",
                    strokeWidth = 4.5f,
                    points = listOf(
                        VlmStrokePoint(360f, 280f),
                        VlmStrokePoint(540f, 280f),
                        VlmStrokePoint(680f, 240f)
                    )
                )
            ),
            embeds = listOf(
                VlmEmbed.Model3dGlb(
                    id = "seed_glb_1",
                    assetFile = presetName,
                    label = BundledGlbPreset.POLYHEDRON.displayLabel,
                    x = 180f,
                    y = 420f,
                    width = 380f,
                    height = 300f,
                    yaw = 28f,
                    pitch = -18f,
                    zoom = 1f
                )
            )
        )
        val doc2Vlm = packStarterPackage(
            docId = doc2Id,
            title = "System Architecture Sketch",
            folderId = generalId,
            accentColorHex = "#4C6478",
            tags = listOf("architecture", "3d-study"),
            page = doc2Page,
            createdAt = now - 5_400_000L,
            lastModified = now - 1_200_000L
        )

        database.withTransaction {
            if (folderDao.countFolders() > 0 || documentDao.countDocuments() > 0) return@withTransaction

            folderDao.insertFolders(
                listOf(
                    FolderEntity(
                        id = generalId,
                        name = "General Notes",
                        parentId = null,
                        accentColorHex = "#5B7E6C",
                        sortOrder = 0,
                        createdAt = now - 86_400_000L
                    ),
                    FolderEntity(
                        id = archiveId,
                        name = "Archive",
                        parentId = null,
                        accentColorHex = "#4C6478",
                        sortOrder = 1,
                        createdAt = now - 43_200_000L
                    )
                )
            )

            documentDao.insertDocuments(
                listOf(
                    DocumentEntity(
                        id = doc1Id,
                        folderId = generalId,
                        title = "Project Kickoff Notes",
                        type = DocumentType.NOTE,
                        pageCount = 1,
                        thumbnailPath = doc1Vlm.second.absolutePath,
                        vlmPath = doc1Vlm.first.absolutePath,
                        tagsCsv = "onboarding,roadmap",
                        lastModified = now - 3_600_000L,
                        createdAt = now - 7_200_000L
                    ),
                    DocumentEntity(
                        id = doc2Id,
                        folderId = generalId,
                        title = "System Architecture Sketch",
                        type = DocumentType.NOTE,
                        pageCount = 1,
                        thumbnailPath = doc2Vlm.second.absolutePath,
                        vlmPath = doc2Vlm.first.absolutePath,
                        tagsCsv = "architecture,3d-study",
                        lastModified = now - 1_200_000L,
                        createdAt = now - 5_400_000L
                    )
                )
            )

            pageDao.insertPages(
                listOf(
                    PageEntity(
                        id = UUID.randomUUID().toString(),
                        documentId = doc1Id,
                        pageIndex = 0,
                        template = PageTemplate.RULED,
                        thumbnailPath = doc1Vlm.second.absolutePath,
                        strokesPath = "pages/page_001.json"
                    ),
                    PageEntity(
                        id = UUID.randomUUID().toString(),
                        documentId = doc2Id,
                        pageIndex = 0,
                        template = PageTemplate.GRID,
                        thumbnailPath = doc2Vlm.second.absolutePath,
                        strokesPath = "pages/page_001.json"
                    )
                )
            )
        }
    }

    private fun packStarterPackage(
        docId: String,
        title: String,
        folderId: String?,
        accentColorHex: String,
        tags: List<String>,
        page: VlmPageJson,
        createdAt: Long,
        lastModified: Long
    ): Pair<File, File> {
        val workspaceDir = getWorkspaceDir(docId)
        val vlmFile = getVlmFile(docId)
        val manifest = VlmManifest(
            id = docId,
            title = title,
            createdAt = createdAt,
            lastModified = lastModified,
            folderId = folderId,
            accentColorHex = accentColorHex,
            tags = tags
        )
        VlmPackageManager.packFromWorkspace(
            workspaceDir = workspaceDir,
            destVlmFile = vlmFile,
            manifest = manifest,
            pageOneSnapshot = page
        )
        val thumbCache = getThumbnailCacheFile(docId)
        val workspaceThumb = File(workspaceDir, "thumbnail.png")
        if (workspaceThumb.exists()) {
            workspaceThumb.copyTo(thumbCache, overwrite = true)
        }
        return vlmFile to thumbCache
    }

    suspend fun createFolder(
        name: String,
        parentId: String?,
        accentColorHex: String = "#5B7E6C"
    ): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return ""
        val id = UUID.randomUUID().toString()
        val sortOrder = folderDao.nextSortOrder(parentId)
        folderDao.insertFolder(
            FolderEntity(
                id = id,
                name = trimmed,
                parentId = parentId,
                accentColorHex = accentColorHex.ifBlank { "#5B7E6C" },
                sortOrder = sortOrder,
                createdAt = System.currentTimeMillis()
            )
        )
        return id
    }

    suspend fun renameFolder(folderId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        folderDao.updateFolderName(folderId, trimmed)
    }

    suspend fun updateFolderColor(folderId: String, hex: String) {
        val trimmed = hex.trim()
        if (trimmed.isEmpty()) return
        folderDao.updateFolderColor(folderId, trimmed)
    }

    suspend fun moveFolder(folderId: String, newParentId: String?): Boolean = withContext(Dispatchers.IO) {
        if (folderId == newParentId) return@withContext false
        val allFolders = folderDao.getAllFolders()
        if (newParentId != null) {
            val branchIds = collectSubtreeFolderIds(folderId, allFolders).toSet()
            if (newParentId in branchIds) return@withContext false
            val target = allFolders.firstOrNull { it.id == newParentId } ?: return@withContext false
            if (target.isTrashed) return@withContext false
        }
        val nextOrder = folderDao.nextSortOrder(newParentId)
        folderDao.updateFolderParent(folderId, newParentId, nextOrder)
        true
    }

    suspend fun copyFolder(folderId: String, targetParentId: String?): String? = withContext(Dispatchers.IO) {
        val allFolders = folderDao.getAllFolders()
        val allDocs = documentDao.getAllDocuments()
        val sourceRoot = allFolders.firstOrNull { it.id == folderId } ?: return@withContext null

        val childrenByParent = allFolders.filter { !it.isTrashed }.groupBy { it.parentId }
        val docsByFolder = allDocs.filter { !it.isTrashed }.groupBy { it.folderId }
        val safeTargetParent = targetParentId?.takeIf { candidate ->
            allFolders.any { it.id == candidate && !it.isTrashed }
        } ?: sourceRoot.parentId

        val folderIdMap = mutableMapOf<String, String>()
        val now = System.currentTimeMillis()
        val foldersToInsert = mutableListOf<FolderEntity>()
        val docsToClone = mutableListOf<Pair<DocumentEntity, String>>()

        fun collectClone(source: FolderEntity, mappedParentId: String?, isRootCopy: Boolean) {
            val newId = UUID.randomUUID().toString()
            folderIdMap[source.id] = newId
            val clonedName = if (isRootCopy) "${source.name} Copy" else source.name
            foldersToInsert += source.copy(
                id = newId,
                name = clonedName,
                parentId = mappedParentId,
                sortOrder = if (isRootCopy) source.sortOrder + 1 else source.sortOrder,
                createdAt = now,
                isTrashed = false,
                trashedAt = null
            )
            docsByFolder[source.id].orEmpty().forEach { doc ->
                docsToClone += doc to newId
            }
            childrenByParent[source.id].orEmpty().forEach { child ->
                collectClone(child, newId, false)
            }
        }

        collectClone(sourceRoot, safeTargetParent, true)

        database.withTransaction {
            folderDao.insertFolders(foldersToInsert)
        }
        docsToClone.forEach { (doc, newFolderId) ->
            duplicateDocumentInternal(doc, newFolderId, suffixCopy = false)
        }
        folderIdMap[sourceRoot.id]
    }

    suspend fun trashFolder(folderId: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val allFolders = folderDao.getAllFolders()
            val branchIds = collectSubtreeFolderIds(folderId, allFolders)
            if (branchIds.isNotEmpty()) {
                documentDao.setDocumentsTrashedInFolders(branchIds, now)
                folderDao.setFoldersTrashed(branchIds, now)
            }
        }
    }

    suspend fun restoreFolder(folderId: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val allFolders = folderDao.getAllFolders()
            val root = allFolders.firstOrNull { it.id == folderId } ?: return@withTransaction
            val parentIsActive = root.parentId?.let { pid ->
                allFolders.any { it.id == pid && !it.isTrashed }
            } ?: false
            val targetParentId = if (parentIsActive) root.parentId else null
            val branchIds = collectSubtreeFolderIds(folderId, allFolders)
            if (branchIds.isNotEmpty()) {
                folderDao.restoreFoldersByIds(branchIds)
                folderDao.restoreFolderToParent(folderId, targetParentId)
                documentDao.restoreDocumentsInFolders(branchIds)
            }
        }
    }

    /**
     * Cascade-deletes the folder, all recursive subfolders, all contained documents, their pages,
     * and cleans up associated .vlm archives, workspaces, and thumbnails.
     */
    suspend fun deleteFolder(folderId: String) = withContext(Dispatchers.IO) {
        val deletedDocIds = mutableListOf<String>()
        database.withTransaction {
            val allFolders = folderDao.getAllFolders()
            val branchIds = collectSubtreeFolderIds(folderId, allFolders)
            if (branchIds.isNotEmpty()) {
                val branchSet = branchIds.toSet()
                deletedDocIds += documentDao.getAllDocuments()
                    .filter { it.folderId in branchSet }
                    .map { it.id }
                documentDao.deleteDocumentsInFolders(branchIds)
                folderDao.deleteFoldersByIds(branchIds)
            }
        }
        deletedDocIds.forEach {
            cleanupDocumentFiles(it)
            webCacheManager.removeCachedDocument(it)
        }
    }

    suspend fun createNote(
        title: String,
        folderId: String?,
        template: PageTemplate,
        accentColorHex: String = "#5B7E6C",
        tags: List<String> = listOf("note"),
        canvasMode: com.example.core.vlm.VlmCanvasMode = com.example.core.vlm.VlmCanvasMode.PAGED
    ): String = withContext(Dispatchers.IO) {
        val trimmed = title.trim().ifEmpty { "Quick Scratchpad" }
        val docId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val page = VlmPageJson(template = template, canvasMode = canvasMode)
        val (vlmFile, thumbCache) = packStarterPackage(
            docId = docId,
            title = trimmed,
            folderId = folderId,
            accentColorHex = accentColorHex,
            tags = tags,
            page = page,
            createdAt = now,
            lastModified = now
        )
        database.withTransaction {
            documentDao.insertDocument(
                DocumentEntity(
                    id = docId,
                    folderId = folderId,
                    title = trimmed,
                    type = DocumentType.NOTE,
                    pageCount = 1,
                    thumbnailPath = thumbCache.absolutePath,
                    vlmPath = vlmFile.absolutePath,
                    tagsCsv = tags.joinToString(","),
                    lastModified = now,
                    createdAt = now
                )
            )
            pageDao.insertPage(
                PageEntity(
                    id = UUID.randomUUID().toString(),
                    documentId = docId,
                    pageIndex = 0,
                    template = template,
                    thumbnailPath = thumbCache.absolutePath,
                    strokesPath = "pages/page_001.json"
                )
            )
        }
        docId
    }

    suspend fun createVoiceNote(
        title: String,
        folderId: String?,
        durationSeconds: Int,
        sourceAudioFile: File
    ): String? = withContext(Dispatchers.IO) {
        if (!sourceAudioFile.exists() || sourceAudioFile.length() == 0L) return@withContext null
        val trimmed = title.trim().ifEmpty { "Voice Note" }
        val docId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val destFile = getVoiceNoteFile(docId)
        val copied = runCatching {
            sourceAudioFile.copyTo(destFile, overwrite = true)
            true
        }.getOrDefault(false)
        if (!copied) return@withContext null

        val safeDur = durationSeconds.coerceAtLeast(1)
        database.withTransaction {
            documentDao.insertDocument(
                DocumentEntity(
                    id = docId,
                    folderId = folderId,
                    title = trimmed,
                    type = DocumentType.VOICE,
                    pageCount = 1,
                    thumbnailPath = null,
                    vlmPath = destFile.absolutePath,
                    tagsCsv = "voice,dur:$safeDur",
                    lastModified = now,
                    createdAt = now
                )
            )
        }
        docId
    }

    suspend fun updateDocumentAfterSave(
        docId: String,
        title: String,
        pageCount: Int,
        thumbnailPath: String?,
        vlmPath: String?,
        lastModified: Long
    ) = withContext(Dispatchers.IO) {
        documentDao.updateDocumentAfterSave(
            docId = docId,
            title = title,
            pageCount = pageCount,
            thumbnailPath = thumbnailPath,
            vlmPath = vlmPath,
            lastModified = lastModified
        )
    }

    suspend fun importVlmFromUri(uri: Uri, targetFolderId: String? = null): String? = withContext(Dispatchers.IO) {
        val tempFile = File(appContext.cacheDir, "import_${UUID.randomUUID()}.vlm")
        runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            } ?: return@withContext null

            val docId = UUID.randomUUID().toString()
            val thumbFile = getThumbnailCacheFile(docId)
            val lazyHeader = VlmPackageManager.readManifestAndThumbnail(tempFile, thumbFile)
                ?: return@withContext null

            val destVlm = getVlmFile(docId)
            tempFile.copyTo(destVlm, overwrite = true)

            val now = System.currentTimeMillis()
            val manifest = lazyHeader.manifest
            database.withTransaction {
                documentDao.insertDocument(
                    DocumentEntity(
                        id = docId,
                        folderId = targetFolderId ?: manifest.folderId?.takeIf { folderDao.getAllFolders().any { f -> f.id == it } },
                        title = manifest.title.ifBlank { "Imported Vellum Note" },
                        type = DocumentType.NOTE,
                        pageCount = manifest.pageOrder.size.coerceAtLeast(1),
                        thumbnailPath = lazyHeader.thumbnailFile?.absolutePath,
                        vlmPath = destVlm.absolutePath,
                        tagsCsv = manifest.tags.joinToString(","),
                        lastModified = now,
                        createdAt = manifest.createdAt
                    )
                )
                pageDao.insertPage(
                    PageEntity(
                        id = UUID.randomUUID().toString(),
                        documentId = docId,
                        pageIndex = 0,
                        template = PageTemplate.RULED,
                        thumbnailPath = lazyHeader.thumbnailFile?.absolutePath,
                        strokesPath = "pages/page_001.json"
                    )
                )
            }
            docId
        }.also {
            tempFile.delete()
        }.getOrNull()
    }

    suspend fun renameDocument(docId: String, newTitle: String) = withContext(Dispatchers.IO) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return@withContext
        documentDao.updateDocumentTitle(docId, trimmed, System.currentTimeMillis())
    }

    suspend fun copyDocument(docId: String, targetFolderId: String? = null): String? = withContext(Dispatchers.IO) {
        val source = documentDao.getDocumentById(docId) ?: return@withContext null
        val destFolder = targetFolderId ?: source.folderId
        duplicateDocumentInternal(source, destFolder, suffixCopy = true)
    }

    private suspend fun duplicateDocumentInternal(
        source: DocumentEntity,
        destFolderId: String?,
        suffixCopy: Boolean
    ): String {
        val newDocId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val newTitle = if (suffixCopy) "${source.title} Copy" else source.title

        val newVlmPath = if (source.type == DocumentType.VOICE) {
            val srcAudio = source.vlmPath?.let { File(it) } ?: getVoiceNoteFile(source.id)
            val destAudio = getVoiceNoteFile(newDocId)
            if (srcAudio.exists()) {
                srcAudio.copyTo(destAudio, overwrite = true)
                destAudio.absolutePath
            } else {
                null
            }
        } else {
            val srcVlm = source.vlmPath?.let { File(it) } ?: getVlmFile(source.id)
            val destVlm = getVlmFile(newDocId)
            if (srcVlm.exists()) {
                srcVlm.copyTo(destVlm, overwrite = true)
                destVlm.absolutePath
            } else {
                null
            }
        }

        val srcWorkspace = getWorkspaceDir(source.id)
        val destWorkspace = getWorkspaceDir(newDocId)
        if (srcWorkspace.exists()) {
            srcWorkspace.copyRecursively(destWorkspace, overwrite = true)
        }

        val srcThumb = source.thumbnailPath?.let { File(it) } ?: getThumbnailCacheFile(source.id)
        val destThumb = getThumbnailCacheFile(newDocId)
        val newThumbPath = if (srcThumb.exists()) {
            srcThumb.copyTo(destThumb, overwrite = true)
            destThumb.absolutePath
        } else {
            null
        }

        val sourcePages = pageDao.getPagesForDocument(source.id)
        val clonedPages = sourcePages.map { page ->
            page.copy(
                id = UUID.randomUUID().toString(),
                documentId = newDocId,
                thumbnailPath = if (page.pageIndex == 0) newThumbPath else page.thumbnailPath
            )
        }

        database.withTransaction {
            documentDao.insertDocument(
                source.copy(
                    id = newDocId,
                    folderId = destFolderId,
                    title = newTitle,
                    thumbnailPath = newThumbPath,
                    vlmPath = newVlmPath,
                    lastModified = now,
                    createdAt = now,
                    isTrashed = false,
                    trashedAt = null
                )
            )
            if (clonedPages.isNotEmpty()) {
                pageDao.insertPages(clonedPages)
            }
        }
        return newDocId
    }

    suspend fun trashDocument(docId: String) = withContext(Dispatchers.IO) {
        documentDao.setDocumentTrashed(docId, System.currentTimeMillis())
    }

    suspend fun restoreDocument(docId: String) = withContext(Dispatchers.IO) {
        database.withTransaction {
            val doc = documentDao.getDocumentById(docId) ?: return@withTransaction
            val allFolders = folderDao.getAllFolders()
            val folderIsActive = doc.folderId?.let { fid ->
                allFolders.any { it.id == fid && !it.isTrashed }
            } ?: false
            val targetFolderId = if (folderIsActive) doc.folderId else null
            documentDao.restoreDocumentToFolder(docId, targetFolderId, System.currentTimeMillis())
        }
    }

    suspend fun moveDocumentToFolder(docId: String, targetFolderId: String?) {
        documentDao.moveDocumentToFolder(
            docId = docId,
            targetFolderId = targetFolderId,
            modifiedAt = System.currentTimeMillis()
        )
    }

    suspend fun deleteDocument(docId: String) = withContext(Dispatchers.IO) {
        documentDao.deleteDocumentById(docId)
        cleanupDocumentFiles(docId)
        webCacheManager.removeCachedDocument(docId)
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        val trashedDocIds = mutableListOf<String>()
        database.withTransaction {
            trashedDocIds += documentDao.getTrashedDocuments().map { it.id }
            val trashedFolderIds = folderDao.getTrashedFolders().map { it.id }
            if (trashedFolderIds.isNotEmpty()) {
                trashedDocIds += documentDao.getAllDocuments()
                    .filter { it.folderId in trashedFolderIds }
                    .map { it.id }
                documentDao.deleteDocumentsInFolders(trashedFolderIds)
                folderDao.deleteAllTrashedFolders()
            }
            documentDao.deleteAllTrashedDocuments()
        }
        trashedDocIds.distinct().forEach {
            cleanupDocumentFiles(it)
            webCacheManager.removeCachedDocument(it)
        }
    }

    suspend fun prepareDocumentExportFile(docId: String): File? = withContext(Dispatchers.IO) {
        val doc = documentDao.getDocumentById(docId) ?: return@withContext null
        val safeName = doc.title.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifEmpty { "vellum_note" }
        if (doc.type == DocumentType.VOICE) {
            val srcAudio = doc.vlmPath?.let { File(it) }?.takeIf { it.exists() }
                ?: getVoiceNoteFile(docId).takeIf { it.exists() }
                ?: return@withContext null
            val exportFile = File(backupsDir, "$safeName.m4a")
            srcAudio.copyTo(exportFile, overwrite = true)
            return@withContext exportFile
        }
        val existingVlm = doc.vlmPath?.let { File(it) }?.takeIf { it.exists() } ?: getVlmFile(docId).takeIf { it.exists() }
        val exportFile = File(backupsDir, "$safeName.vlm")
        if (existingVlm != null) {
            existingVlm.copyTo(exportFile, overwrite = true)
            exportFile
        } else {
            val workspaceDir = getWorkspaceDir(docId).apply { mkdirs() }
            val manifest = VlmManifest(
                id = doc.id,
                title = doc.title,
                createdAt = doc.createdAt,
                lastModified = doc.lastModified,
                folderId = doc.folderId,
                accentColorHex = "#5B7E6C",
                tags = doc.tagsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            )
            VlmPackageManager.packFromWorkspace(workspaceDir, exportFile, manifest, VlmPageJson())
            exportFile
        }
    }

    suspend fun getWorkspaceStats(): StorageBreakdown = withContext(Dispatchers.IO) {
        StorageBreakdown(
            vlmPackagesBytes = directorySizeBytes(packagesDir),
            workspacesBytes = directorySizeBytes(workspacesRootDir) + directorySizeBytes(voiceNotesDir),
            thumbnailCacheBytes = directorySizeBytes(thumbnailsCacheDir)
        )
    }

    suspend fun clearThumbnailCache(): StorageBreakdown = withContext(Dispatchers.IO) {
        thumbnailsCacheDir.listFiles()?.forEach { it.deleteRecursively() }
        webCacheManager.clearCoverCache()
        getWorkspaceStats()
    }

    suspend fun exportAllVlmBackup(destFile: File): File = withContext(Dispatchers.IO) {
        val vlmFiles = packagesDir.listFiles()?.filter { it.isFile && it.extension.equals("vlm", ignoreCase = true) }.orEmpty()
        VlmPackageManager.exportBackupArchive(vlmFiles, destFile)
    }

    suspend fun createShareableBackupFile(): File = withContext(Dispatchers.IO) {
        val destFile = File(backupsDir, "vellum_backup_${System.currentTimeMillis()}.vlm")
        exportAllVlmBackup(destFile)
    }

    private fun cleanupDocumentFiles(docId: String) {
        getVlmFile(docId).delete()
        getWorkspaceDir(docId).deleteRecursively()
        getVoiceNoteFile(docId).delete()
        getThumbnailCacheFile(docId).delete()
    }

    private fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun collectSubtreeFolderIds(rootId: String, allFolders: List<FolderEntity>): List<String> {
        val childrenByParent = allFolders.groupBy { it.parentId }
        val result = mutableListOf<String>()
        val queue = ArrayDeque<String>()
        val visited = mutableSetOf<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visited.add(current)) continue
            result.add(current)
            childrenByParent[current].orEmpty().forEach { child ->
                queue.add(child.id)
            }
        }
        return result
    }
}
