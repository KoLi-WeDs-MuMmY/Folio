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

    private val packagesDir: File
        get() = File(appContext.filesDir, "vlm_packages").apply { mkdirs() }

    private val workspacesRootDir: File
        get() = File(appContext.filesDir, "workspaces").apply { mkdirs() }

    private val thumbnailsCacheDir: File
        get() = File(appContext.cacheDir, "thumbnails").apply { mkdirs() }

    private val backupsDir: File
        get() = File(appContext.cacheDir, "backups").apply { mkdirs() }

    val webCacheManager: LibraryWebCacheManager = LibraryWebCacheManager(appContext)

    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAllFolders()

    fun observeDocuments(): Flow<List<DocumentEntity>> = documentDao.observeAllDocuments()

    fun observePagesForDocument(documentId: String): Flow<List<PageEntity>> =
        pageDao.observePagesForDocument(documentId)

    fun getVlmFile(docId: String): File = File(packagesDir, "$docId.vlm")

    fun getWorkspaceDir(docId: String): File = File(workspacesRootDir, docId)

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
        deletedDocIds.forEach { cleanupDocumentFiles(it) }
    }

    suspend fun createNote(
        title: String,
        folderId: String?,
        template: PageTemplate,
        accentColorHex: String = "#5B7E6C",
        tags: List<String> = listOf("note")
    ): String = withContext(Dispatchers.IO) {
        val trimmed = title.trim().ifEmpty { "Quick Scratchpad" }
        val docId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val page = VlmPageJson(template = template)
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
    }

    suspend fun getWorkspaceStats(): StorageBreakdown = withContext(Dispatchers.IO) {
        StorageBreakdown(
            vlmPackagesBytes = directorySizeBytes(packagesDir),
            workspacesBytes = directorySizeBytes(workspacesRootDir),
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
