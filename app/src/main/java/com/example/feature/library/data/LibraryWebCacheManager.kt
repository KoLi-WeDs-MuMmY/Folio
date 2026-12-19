package com.example.feature.library.data

import android.content.Context
import com.example.core.database.DocumentEntity
import com.example.core.database.DocumentType
import com.example.core.database.FolderEntity
import com.example.core.settings.CardSizeMode
import com.example.core.settings.VellumSettingsState
import com.example.feature.library.model.DocumentUiModel
import com.example.feature.library.model.FolderUiModel
import com.example.feature.library.model.LibraryUiState
import com.example.feature.library.model.LibraryViewMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Maintains a direct-access WebView cache under filesDir/vellum_web_cache/ so the WebView
 * renders folders, peeking sheets, file cover cards, and front-page thumbnails directly over
 * https://vellum.local/cache/... without making per-item JS-bridge calls.
 *
 * Targeted invalidation rules:
 *  - A folder's cached preview descriptor is only rebuilt when its direct children, contained
 *    documents, or a contained document's front-page cover version changes.
 *  - A document's cached front-page cover & descriptor is only rebuilt when its thumbnail file
 *    timestamp or metadata changes (e.g., when a new front page is saved).
 */
class LibraryWebCacheManager(private val appContext: Context) {

    private val cacheRootDir: File
        get() = File(appContext.filesDir, "vellum_web_cache").apply { mkdirs() }

    private val foldersCacheDir: File
        get() = File(cacheRootDir, "folders").apply { mkdirs() }

    private val filesCacheDir: File
        get() = File(cacheRootDir, "files").apply { mkdirs() }

    private val coversCacheDir: File
        get() = File(cacheRootDir, "covers").apply { mkdirs() }

    private val snapshotFile: File
        get() = File(cacheRootDir, "snapshot.json")

    private val memoryFolderCache = ConcurrentHashMap<String, CachedEntry>()
    private val memoryFileCache = ConcurrentHashMap<String, CachedEntry>()

    @Volatile
    private var lastSnapshotHash: String? = null

    @Volatile
    private var lastSnapshotJson: String? = null

    private data class CachedEntry(
        val fingerprint: String,
        val json: JSONObject
    )

    data class SnapshotBuildResult(
        val jsonString: String,
        val snapshotHash: String
    )

    fun resolveCacheFile(relativePath: String): File? {
        val clean = relativePath.trimStart('/')
        if (clean.contains("..")) return null
        val target = File(cacheRootDir, clean).canonicalFile
        val rootCanonical = cacheRootDir.canonicalFile
        if (!target.path.startsWith(rootCanonical.path)) return null
        return target.takeIf { it.exists() && it.isFile }
    }

    fun getLatestSnapshotJson(): String? {
        lastSnapshotJson?.let { return it }
        return if (snapshotFile.exists()) {
            runCatching { snapshotFile.readText() }.getOrNull()?.also { lastSnapshotJson = it }
        } else {
            null
        }
    }

    suspend fun buildAndPersistSnapshot(
        uiState: LibraryUiState,
        settings: VellumSettingsState,
        isUnfiledSelected: Boolean,
        isTrashSelected: Boolean,
        allFoldersRaw: List<FolderEntity>,
        allDocsRaw: List<DocumentEntity>
    ): SnapshotBuildResult = withContext(Dispatchers.IO) {
        val activeFoldersRaw = allFoldersRaw.filter { !it.isTrashed }
        val activeDocsRaw = allDocsRaw.filter { !it.isTrashed }
        val docsByFolder = activeDocsRaw.groupBy { it.folderId }
        val childrenByParent = activeFoldersRaw.groupBy { it.parentId }

        val visibleFolders = when {
            isTrashSelected -> uiState.trashedFolders
            isUnfiledSelected && uiState.currentFolderId == null && uiState.searchQuery.isBlank() -> emptyList()
            else -> uiState.childFolders
        }

        val visibleDocs = if (isTrashSelected) uiState.trashedDocuments else uiState.documents

        val activeFolder = if (isTrashSelected) {
            null
        } else {
            uiState.currentFolderId?.let { id ->
                uiState.allFoldersFlat.firstOrNull { it.id == id }
            }
        }

        val foldersArray = JSONArray()
        visibleFolders.forEach { folder ->
            val docsForPreview = if (isTrashSelected) {
                allDocsRaw.filter { it.folderId == folder.id }
            } else {
                collectBranchDocuments(folder.id, childrenByParent, docsByFolder)
            }
            val cachedFolderJson = getOrBuildFolderEntry(
                folder = folder,
                docsInBranch = docsForPreview,
                childFolders = if (isTrashSelected) emptyList() else childrenByParent[folder.id].orEmpty(),
                showLivePreviews = settings.liveFolderPreviews
            )
            foldersArray.put(cachedFolderJson)
        }

        val filesArray = JSONArray()
        visibleDocs.forEachIndexed { index, doc ->
            val cachedDocJson = getOrBuildDocumentEntry(doc, index)
            filesArray.put(cachedDocJson)
        }

        val themeMode = if (settings.isAmoledDark) "amoled" else "light"
        val viewMode = if (uiState.viewMode == LibraryViewMode.LIST) "list" else "grid"
        val cardSizeMode = if (settings.cardSizeMode == CardSizeMode.COMPACT) "compact" else "large"
        val frostedIntensity = if (settings.frostedBlurEnabled) settings.frostedGlassIntensity else 0.25f

        val root = JSONObject().apply {
            put("themeMode", themeMode)
            put("cardSizeMode", cardSizeMode)
            put("activeFilter", uiState.activeFilterChip.name)
            put("frostedBlurEnabled", settings.frostedBlurEnabled)
            put("frostedGlassIntensity", frostedIntensity.toDouble())
            put("currentFolderId", if (isTrashSelected) JSONObject.NULL else (uiState.currentFolderId ?: JSONObject.NULL))
            put("currentFolderName", when {
                isTrashSelected -> "Trash"
                isUnfiledSelected && uiState.currentFolderId == null -> "Unfiled"
                else -> uiState.currentFolderName
            })
            put("isUnfiledSelected", !isTrashSelected && isUnfiledSelected && uiState.currentFolderId == null)
            put("isTrashSelected", isTrashSelected)
            put("trashedCount", uiState.trashedCount)
            put("selectedTag", if (isTrashSelected) JSONObject.NULL else (uiState.selectedTag ?: JSONObject.NULL))
            put("searchQuery", uiState.searchQuery)
            put("sortOrderLabel", uiState.sortOrder.label)
            put("viewMode", viewMode)
            put("showActiveFolderBanner", !isTrashSelected && activeFolder != null && visibleFolders.isEmpty())
            if (activeFolder != null) {
                put("activeFolder", JSONObject().apply {
                    put("id", activeFolder.id)
                    put("name", activeFolder.name)
                    put("parentId", activeFolder.parentId ?: JSONObject.NULL)
                    put("fileCount", activeFolder.fileCount)
                })
            } else {
                put("activeFolder", JSONObject.NULL)
            }
            put("folders", foldersArray)
            put("files", filesArray)
        }

        val rawPreHash = sha256(root.toString())
        root.put("snapshotHash", rawPreHash)
        val jsonString = root.toString()
        if (rawPreHash != lastSnapshotHash || !snapshotFile.exists()) {
            atomicWriteText(snapshotFile, jsonString)
            lastSnapshotHash = rawPreHash
            lastSnapshotJson = jsonString
        }
        SnapshotBuildResult(jsonString = jsonString, snapshotHash = rawPreHash)
    }

    fun removeCachedDocument(docId: String) {
        val safeDoc = sanitizeFileName(docId)
        memoryFileCache.remove(docId)
        File(filesCacheDir, "$safeDoc.json").delete()
        coversCacheDir.listFiles()?.forEach { existing ->
            if (existing.name.startsWith("${safeDoc}_v")) existing.delete()
        }
        lastSnapshotHash = null
    }

    fun clearCoverCache() {
        memoryFolderCache.clear()
        memoryFileCache.clear()
        lastSnapshotHash = null
        lastSnapshotJson = null
        coversCacheDir.listFiles()?.forEach { it.delete() }
        foldersCacheDir.listFiles()?.forEach { it.delete() }
        filesCacheDir.listFiles()?.forEach { it.delete() }
        snapshotFile.delete()
    }

    private fun getOrBuildFolderEntry(
        folder: FolderUiModel,
        docsInBranch: List<DocumentEntity>,
        childFolders: List<FolderEntity>,
        showLivePreviews: Boolean
    ): JSONObject {
        val sortedDocs = docsInBranch.sortedByDescending { it.lastModified }
        val sortedChildren = childFolders.sortedBy { it.sortOrder }

        val fingerprintBuilder = StringBuilder()
            .append(folder.id).append('|')
            .append(folder.name).append('|')
            .append(folder.accentColorHex).append('|')
            .append(folder.fileCount).append('|')
            .append(showLivePreviews).append('|')

        sortedChildren.forEach { child ->
            fingerprintBuilder.append(child.id).append(':').append(child.name).append(':').append(child.accentColorHex).append(';')
        }
        sortedDocs.take(4).forEach { doc ->
            val coverVer = resolveCoverVersion(doc.thumbnailPath, doc.lastModified)
            fingerprintBuilder.append(doc.id).append(':').append(doc.title).append(':').append(doc.type.name).append(':').append(coverVer).append(';')
        }
        val fingerprint = sha256(fingerprintBuilder.toString())

        memoryFolderCache[folder.id]?.let { cached ->
            if (cached.fingerprint == fingerprint) return cached.json
        }

        val diskFile = File(foldersCacheDir, "${sanitizeFileName(folder.id)}.json")
        if (diskFile.exists()) {
            runCatching {
                val diskJson = JSONObject(diskFile.readText())
                if (diskJson.optString("fingerprint") == fingerprint) {
                    memoryFolderCache[folder.id] = CachedEntry(fingerprint, diskJson)
                    return diskJson
                }
            }
        }

        val variant = mapFolderColorVariant(folder.accentColorHex)
        val peekingSheets = JSONArray()
        if (folder.fileCount > 0) {
            sortedDocs.take(4).forEachIndexed { idx, doc ->
                val coverVer = resolveCoverVersion(doc.thumbnailPath, doc.lastModified)
                val coverUrl = if (showLivePreviews) {
                    ensureCachedCoverUrl(doc.id, doc.thumbnailPath, coverVer)
                } else {
                    null
                }
                peekingSheets.put(
                    JSONObject().apply {
                        put("id", doc.id)
                        put("title", doc.title)
                        put("typePill", doc.type.name)
                        put("coverUrl", coverUrl ?: JSONObject.NULL)
                        put("presetIndex", idx)
                    }
                )
            }
        }

        val built = JSONObject().apply {
            put("fingerprint", fingerprint)
            put("id", folder.id)
            put("name", folder.name)
            put("fileCount", folder.fileCount)
            put("accentColorHex", folder.accentColorHex)
            put("variant", variant)
            put("peekingSheets", peekingSheets)
        }

        atomicWriteText(diskFile, built.toString())
        memoryFolderCache[folder.id] = CachedEntry(fingerprint, built)
        return built
    }

    private fun getOrBuildDocumentEntry(doc: DocumentUiModel, index: Int): JSONObject {
        val coverVer = resolveCoverVersion(doc.thumbnailPath, doc.lastModifiedFormatted.hashCode().toLong())
        val fingerprint = sha256(
            "${doc.id}|${doc.title}|${doc.type.name}|${doc.pageCount}|${doc.lastModifiedFormatted}|$coverVer"
        )

        memoryFileCache[doc.id]?.let { cached ->
            if (cached.fingerprint == fingerprint) return cached.json
        }

        val diskFile = File(filesCacheDir, "${sanitizeFileName(doc.id)}.json")
        if (diskFile.exists()) {
            runCatching {
                val diskJson = JSONObject(diskFile.readText())
                if (diskJson.optString("fingerprint") == fingerprint) {
                    memoryFileCache[doc.id] = CachedEntry(fingerprint, diskJson)
                    return diskJson
                }
            }
        }

        val coverUrl = ensureCachedCoverUrl(doc.id, doc.thumbnailPath, coverVer)
        val thickness = when {
            doc.pageCount >= 10 -> "thick"
            doc.pageCount >= 2 -> "thin"
            else -> "zero"
        }
        val accent = when (doc.type) {
            DocumentType.PDF -> "pdf"
            DocumentType.DOCX -> "docx"
            DocumentType.VOICE -> "voice"
            DocumentType.NOTE -> if (doc.pageCount <= 1 && doc.title.contains("Scratchpad", ignoreCase = true)) "neutral" else "note"
        }
        val durationSec = doc.tags
            .firstOrNull { it.startsWith("dur:") }
            ?.removePrefix("dur:")
            ?.toIntOrNull()
        val durationLabel = durationSec?.let { sec ->
            val m = sec / 60
            val s = sec % 60
            "%d:%02d".format(m, s)
        }
        val restRotations = arrayOf("-1deg", "0.8deg", "-0.6deg", "1.2deg")
        val restRot = restRotations[abs(doc.id.hashCode()) % restRotations.size]
        val subtitle = when {
            doc.type == DocumentType.VOICE -> "Audio recording"
            coverUrl != null -> "Cached cover"
            doc.pageCount <= 1 -> "Single sheet"
            else -> doc.lastModifiedFormatted
        }
        val doodleKind = when {
            doc.type == DocumentType.VOICE -> "waveform"
            doc.type == DocumentType.PDF -> "ruled_bars"
            doc.type == DocumentType.DOCX -> "ruled_dots"
            doc.pageCount <= 1 -> "flower"
            else -> "flow"
        }
        val pageLabel = if (doc.type == DocumentType.VOICE) "audio" else "p. 1"
        val pagesBadge = when {
            doc.type == DocumentType.VOICE -> durationLabel ?: "m4a"
            doc.pageCount == 1 -> "1 pg"
            else -> "${doc.pageCount} pgs"
        }

        val built = JSONObject().apply {
            put("fingerprint", fingerprint)
            put("id", doc.id)
            put("title", doc.title)
            put("typePill", doc.type.name)
            put("accent", accent)
            put("thickness", thickness)
            put("pageCount", doc.pageCount)
            put("pageLabel", pageLabel)
            put("pagesBadge", pagesBadge)
            put("subtitle", subtitle)
            put("modifiedLabel", doc.lastModifiedFormatted)
            put("restRot", restRot)
            put("coverUrl", coverUrl ?: JSONObject.NULL)
            put("doodleKind", doodleKind)
            put("orderIndex", index)
        }

        atomicWriteText(diskFile, built.toString())
        memoryFileCache[doc.id] = CachedEntry(fingerprint, built)
        return built
    }

    private fun ensureCachedCoverUrl(docId: String, thumbnailPath: String?, coverVer: Long): String? {
        if (thumbnailPath.isNullOrBlank()) return null
        val source = File(thumbnailPath)
        if (!source.exists() || !source.isFile || source.length() == 0L) return null

        val safeDoc = sanitizeFileName(docId)
        val cachedCoverName = "${safeDoc}_v${coverVer}.png"
        val destFile = File(coversCacheDir, cachedCoverName)
        if (!destFile.exists() || destFile.length() == 0L) {
            // Remove older versions for this docId so cache doesn't accumulate stale cover PNGs
            coversCacheDir.listFiles()?.forEach { existing ->
                if (existing.name.startsWith("${safeDoc}_v") && existing.name != cachedCoverName) {
                    existing.delete()
                }
            }
            runCatching {
                val tmp = File(coversCacheDir, "$cachedCoverName.tmp")
                source.copyTo(tmp, overwrite = true)
                if (destFile.exists()) destFile.delete()
                tmp.renameTo(destFile)
            }.onFailure {
                return null
            }
        }
        return "https://vellum.local/cache/covers/$cachedCoverName"
    }

    private fun resolveCoverVersion(thumbnailPath: String?, fallbackMod: Long): Long {
        if (thumbnailPath.isNullOrBlank()) return 0L
        val file = File(thumbnailPath)
        return if (file.exists() && file.isFile) {
            val mod = file.lastModified().takeIf { it > 0L } ?: fallbackMod
            (mod * 31L) xor file.length()
        } else {
            0L
        }
    }

    private fun collectBranchDocuments(
        folderId: String,
        childrenByParent: Map<String?, List<FolderEntity>>,
        docsByFolder: Map<String?, List<DocumentEntity>>
    ): List<DocumentEntity> {
        val result = mutableListOf<DocumentEntity>()
        val queue = ArrayDeque<String>()
        val visited = mutableSetOf<String>()
        queue.add(folderId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visited.add(current)) continue
            result += docsByFolder[current].orEmpty()
            childrenByParent[current].orEmpty().forEach { child -> queue.add(child.id) }
        }
        return result
    }

    private fun mapFolderColorVariant(hex: String): String {
        val clean = hex.trim().uppercase()
        return when (clean) {
            "#5B7E6C", "#7EB396", "#2C4D3E" -> "onboarding"
            "#4A6B8A", "#4C6478", "#7BA6D4", "#213447" -> "integrations"
            "#8C6B43", "#A68449", "#D99B52", "#45301C" -> "documents"
            "#B06756", "#C87B69", "#2D1E1A" -> "terracotta"
            else -> "xyz"
        }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun atomicWriteText(target: File, content: String) {
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    }
}
