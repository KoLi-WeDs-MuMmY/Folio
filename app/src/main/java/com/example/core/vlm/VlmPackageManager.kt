package com.example.core.vlm

import com.example.core.database.PageTemplate
import com.example.core.settings.NoteFont
import com.example.core.settings.TipShape
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Manages .vlm ZIP archives with strict Zip Slip protection, atomic .tmp file writes,
 * fast lazy manifest+thumbnail extraction, and isolated workspace pack/unpack operations.
 */
object VlmPackageManager {

    private const val MANIFEST_ENTRY = "manifest.json"
    private const val THUMBNAIL_ENTRY = "thumbnail.png"
    private const val PAGE_ONE_ENTRY = "pages/page_001.json"

    /**
     * Lazily extracts ONLY manifest.json and thumbnail.png from a .vlm ZIP file.
     * Never inflates PDFs, .m4a audio clips, or .glb 3D models during Library browsing.
     */
    fun readManifestAndThumbnail(
        vlmFile: File,
        thumbnailOutFile: File
    ): VlmLazyHeader? {
        if (!vlmFile.exists()) return null
        var manifest: VlmManifest? = null
        var wroteThumbnail = false

        ZipInputStream(BufferedInputStream(FileInputStream(vlmFile))).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val safeName = sanitizeEntryName(entry.name)
                    when (safeName) {
                        MANIFEST_ENTRY -> {
                            val jsonStr = zis.readBytes().toString(Charsets.UTF_8)
                            manifest = parseManifestJson(jsonStr)
                        }
                        THUMBNAIL_ENTRY -> {
                            thumbnailOutFile.parentFile?.mkdirs()
                            val tmpThumb = File(thumbnailOutFile.parentFile, "${thumbnailOutFile.name}.tmp")
                            FileOutputStream(tmpThumb).use { fos ->
                                zis.copyTo(fos)
                                fos.flush()
                            }
                            if (thumbnailOutFile.exists()) thumbnailOutFile.delete()
                            tmpThumb.renameTo(thumbnailOutFile)
                            wroteThumbnail = true
                        }
                    }
                }
                zis.closeEntry()
                if (manifest != null && wroteThumbnail) break
                entry = zis.nextEntry
            }
        }

        val parsedManifest = manifest ?: return null
        return VlmLazyHeader(
            manifest = parsedManifest,
            thumbnailFile = if (wroteThumbnail && thumbnailOutFile.exists()) thumbnailOutFile else null
        )
    }

    /**
     * Safely unpacks an entire .vlm ZIP archive into [workspaceDir] with Zip Slip validation.
     */
    fun unpackToWorkspace(vlmFile: File, workspaceDir: File): VlmManifest? {
        if (!vlmFile.exists()) return null
        if (workspaceDir.exists()) {
            workspaceDir.deleteRecursively()
        }
        workspaceDir.mkdirs()

        var parsedManifest: VlmManifest? = null
        ZipInputStream(BufferedInputStream(FileInputStream(vlmFile))).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                val safeFile = resolveZipSlipSafe(workspaceDir, entry.name)
                if (entry.isDirectory) {
                    safeFile.mkdirs()
                } else {
                    safeFile.parentFile?.mkdirs()
                    FileOutputStream(safeFile).use { fos ->
                        zis.copyTo(fos)
                        fos.flush()
                    }
                    if (sanitizeEntryName(entry.name) == MANIFEST_ENTRY) {
                        parsedManifest = parseManifestJson(safeFile.readText(Charsets.UTF_8))
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return parsedManifest
    }

    /**
     * Reads [pages/page_001.json] from an unpacked workspace directory, returning an empty page if absent.
     */
    fun readPageOneFromWorkspace(workspaceDir: File, fallbackTemplate: PageTemplate): VlmPageJson {
        return readPageFromWorkspace(workspaceDir, "page_001.json", fallbackTemplate)
    }

    /**
     * Reads any named page JSON inside `pages/` from an unpacked workspace directory.
     */
    fun readPageFromWorkspace(
        workspaceDir: File,
        pageFileName: String,
        fallbackTemplate: PageTemplate
    ): VlmPageJson {
        val safeName = sanitizeEntryName(pageFileName).substringAfterLast('/')
        val pageFile = File(File(workspaceDir, "pages"), safeName)
        if (!pageFile.exists()) {
            return VlmPageJson(template = fallbackTemplate)
        }
        return runCatching { parsePageJson(pageFile.readText(Charsets.UTF_8)) }
            .getOrElse { VlmPageJson(template = fallbackTemplate) }
    }

    /**
     * Writes any named page JSON inside `pages/` in the unpacked workspace directory.
     */
    fun writePageToWorkspace(
        workspaceDir: File,
        pageFileName: String,
        page: VlmPageJson
    ) {
        val pagesDir = File(workspaceDir, "pages").apply { mkdirs() }
        val safeName = sanitizeEntryName(pageFileName).substringAfterLast('/')
        File(pagesDir, safeName).writeText(serializePageJson(page), Charsets.UTF_8)
    }

    /**
     * Removes a deleted page file from the workspace directory.
     */
    fun deletePageFromWorkspace(workspaceDir: File, pageFileName: String) {
        val safeName = sanitizeEntryName(pageFileName).substringAfterLast('/')
        val pageFile = File(File(workspaceDir, "pages"), safeName)
        if (pageFile.exists()) pageFile.delete()
    }

    /**
     * Writes manifest.json, pages/page_001.json, real rendered thumbnail.png, and assets/
     * inside [workspaceDir] and packs everything atomically via a .tmp ZIP into [destVlmFile].
     */
    fun packFromWorkspace(
        workspaceDir: File,
        destVlmFile: File,
        manifest: VlmManifest,
        pageOneSnapshot: VlmPageJson
    ): File {
        workspaceDir.mkdirs()
        val pagesDir = File(workspaceDir, "pages").apply { mkdirs() }
        val assetsDir = File(workspaceDir, "assets").apply { mkdirs() }

        val manifestFile = File(workspaceDir, MANIFEST_ENTRY)
        manifestFile.writeText(serializeManifestJson(manifest), Charsets.UTF_8)

        val firstPageName = manifest.pageOrder.firstOrNull()?.substringAfterLast('/') ?: "page_001.json"
        val pageOneFile = File(pagesDir, firstPageName)
        pageOneFile.writeText(serializePageJson(pageOneSnapshot), Charsets.UTF_8)

        val thumbFile = File(workspaceDir, THUMBNAIL_ENTRY)
        VlmThumbnailRenderer.renderPageOneThumbnail(
            title = manifest.title,
            accentColorHex = manifest.accentColorHex,
            page = pageOneSnapshot,
            outputFile = thumbFile,
            assetsDir = assetsDir
        )

        destVlmFile.parentFile?.mkdirs()
        val tmpZip = File(destVlmFile.parentFile, "${destVlmFile.name}.tmp")
        if (tmpZip.exists()) tmpZip.delete()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(tmpZip))).use { zos ->
            addFileToZip(zos, manifestFile, MANIFEST_ENTRY)
            addFileToZip(zos, thumbFile, THUMBNAIL_ENTRY)
            pagesDir.listFiles()?.sortedBy { it.name }?.forEach { file ->
                if (file.isFile) addFileToZip(zos, file, "pages/${file.name}")
            }
            assetsDir.listFiles()?.sortedBy { it.name }?.forEach { file ->
                if (file.isFile) addFileToZip(zos, file, "assets/${file.name}")
            }
            zos.flush()
        }

        if (destVlmFile.exists()) destVlmFile.delete()
        if (!tmpZip.renameTo(destVlmFile)) {
            tmpZip.copyTo(destVlmFile, overwrite = true)
            tmpZip.delete()
        }
        return destVlmFile
    }

    /**
     * Exports all existing .vlm archives into a consolidated .vlm archival backup bundle atomically.
     */
    fun exportBackupArchive(vlmFiles: List<File>, destBackupFile: File): File {
        destBackupFile.parentFile?.mkdirs()
        val tmpFile = File(destBackupFile.parentFile, "${destBackupFile.name}.tmp")
        if (tmpFile.exists()) tmpFile.delete()

        ZipOutputStream(BufferedOutputStream(FileOutputStream(tmpFile))).use { zos ->
            val indexObj = JSONObject().apply {
                put("backupVersion", 1)
                put("exportedAt", System.currentTimeMillis())
                put("packageCount", vlmFiles.count { it.exists() })
            }
            zos.putNextEntry(ZipEntry("backup_manifest.json"))
            zos.write(indexObj.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            vlmFiles.filter { it.exists() && it.isFile }.forEach { file ->
                addFileToZip(zos, file, "packages/${file.name}")
            }
            zos.flush()
        }

        if (destBackupFile.exists()) destBackupFile.delete()
        if (!tmpFile.renameTo(destBackupFile)) {
            tmpFile.copyTo(destBackupFile, overwrite = true)
            tmpFile.delete()
        }
        return destBackupFile
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryName: String) {
        zos.putNextEntry(ZipEntry(entryName))
        FileInputStream(file).use { fis ->
            fis.copyTo(zos)
        }
        zos.closeEntry()
    }

    private fun sanitizeEntryName(name: String): String =
        name.replace('\\', '/').trimStart('/')

    private fun resolveZipSlipSafe(targetDir: File, entryName: String): File {
        val canonicalBase = targetDir.canonicalPath
        val resolved = File(targetDir, sanitizeEntryName(entryName))
        val canonicalResolved = resolved.canonicalPath
        if (canonicalResolved != canonicalBase &&
            !canonicalResolved.startsWith(canonicalBase + File.separator)
        ) {
            throw SecurityException("Blocked Zip Slip path traversal attempt: $entryName")
        }
        return resolved
    }

    fun serializeManifestJson(manifest: VlmManifest): String {
        val obj = JSONObject().apply {
            put("schemaVersion", manifest.schemaVersion)
            put("id", manifest.id)
            put("title", manifest.title)
            put("createdAt", manifest.createdAt)
            put("lastModified", manifest.lastModified)
            if (manifest.folderId != null) put("folderId", manifest.folderId) else put("folderId", JSONObject.NULL)
            put("accentColorHex", manifest.accentColorHex)
            put("tags", JSONArray(manifest.tags))
            put("pageOrder", JSONArray(manifest.pageOrder))
            if (manifest.sourcePdfAsset != null) put("sourcePdfAsset", manifest.sourcePdfAsset) else put("sourcePdfAsset", JSONObject.NULL)
        }
        return obj.toString(2)
    }

    fun parseManifestJson(jsonText: String): VlmManifest {
        val obj = JSONObject(jsonText)
        val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
        val pagesArr = obj.optJSONArray("pageOrder") ?: JSONArray()
        return VlmManifest(
            schemaVersion = obj.optInt("schemaVersion", 1),
            id = obj.getString("id"),
            title = obj.optString("title", "Untitled Note"),
            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
            lastModified = obj.optLong("lastModified", System.currentTimeMillis()),
            folderId = obj.optString("folderId").takeIf { it.isNotBlank() && it != "null" },
            accentColorHex = obj.optString("accentColorHex", "#5B7E6C"),
            tags = List(tagsArr.length()) { idx -> tagsArr.getString(idx) },
            pageOrder = List(pagesArr.length()) { idx -> pagesArr.getString(idx) }.ifEmpty { listOf("page_001.json") },
            sourcePdfAsset = obj.optString("sourcePdfAsset").takeIf { it.isNotBlank() && it != "null" }
        )
    }

    fun serializePageJson(page: VlmPageJson): String {
        val strokesArr = JSONArray().apply {
            page.strokes.forEach { stroke ->
                val ptsArr = JSONArray().apply {
                    stroke.points.forEach { pt ->
                        put(JSONObject().apply {
                            put("x", pt.x.toDouble())
                            put("y", pt.y.toDouble())
                            put("pressure", pt.pressure.toDouble())
                            if (pt.tiltX != 0f) put("tiltX", pt.tiltX.toDouble())
                            if (pt.tiltY != 0f) put("tiltY", pt.tiltY.toDouble())
                            if (pt.timeMs != 0L) put("timeMs", pt.timeMs)
                        })
                    }
                }
                put(JSONObject().apply {
                    put("id", stroke.id)
                    put("points", ptsArr)
                    put("colorHex", stroke.colorHex)
                    put("strokeWidth", stroke.strokeWidth.toDouble())
                    put("isHighlighter", stroke.isHighlighter)
                    put("penStyle", stroke.penStyle.name)
                    put("layerId", stroke.layerId)
                    put("nibAngleDeg", stroke.nibAngleDeg.toDouble())
                    if (stroke.tipShape != TipShape.ROUND) put("tipShape", stroke.tipShape.name)
                    if (stroke.opacity < 0.999f) put("opacity", stroke.opacity.toDouble())
                    if (stroke.groupId != null) put("groupId", stroke.groupId)
                    if (stroke.audioRefId != null) put("audioRefId", stroke.audioRefId)
                    if (stroke.audioOffsetMs != null) put("audioOffsetMs", stroke.audioOffsetMs)
                })
            }
        }

        val layersArr = JSONArray().apply {
            page.layers.forEach { layer ->
                put(JSONObject().apply {
                    put("id", layer.id)
                    put("name", layer.name)
                    put("visible", layer.visible)
                    put("locked", layer.locked)
                    put("opacity", layer.opacity.toDouble())
                })
            }
        }

        val textBoxesArr = JSONArray().apply {
            page.textBoxes.forEach { tb ->
                put(JSONObject().apply {
                    put("id", tb.id)
                    put("x", tb.x.toDouble())
                    put("y", tb.y.toDouble())
                    put("width", tb.width.toDouble())
                    put("text", tb.text)
                    put("colorHex", tb.colorHex)
                    put("fontSizeSp", tb.fontSizeSp.toDouble())
                    put("isBold", tb.isBold)
                    if (tb.bgTintHex != null) put("bgTintHex", tb.bgTintHex)
                    put("layerId", tb.layerId)
                    if (tb.rotationDeg != 0f) put("rotationDeg", tb.rotationDeg.toDouble())
                    put("align", tb.align)
                    if (tb.groupId != null) put("groupId", tb.groupId)
                })
            }
        }

        val tapesArr = JSONArray().apply {
            page.tapeMasks.forEach { mask ->
                put(JSONObject().apply {
                    put("id", mask.id)
                    put("x", mask.x.toDouble())
                    put("y", mask.y.toDouble())
                    put("width", mask.width.toDouble())
                    put("height", mask.height.toDouble())
                    put("label", mask.label)
                    put("isRevealed", mask.isRevealed)
                    if (mask.groupId != null) put("groupId", mask.groupId)
                })
            }
        }

        val embedsArr = JSONArray().apply {
            page.embeds.forEach { embed ->
                when (embed) {
                    is VlmEmbed.AudioWaveform -> put(JSONObject().apply {
                        put("type", "AUDIO_WAVEFORM")
                        put("id", embed.id)
                        put("assetFile", embed.assetFile)
                        put("durationMs", embed.durationMs)
                        put("waveformPeaks", JSONArray(embed.waveformPeaks.map { it.toDouble() }))
                        put("createdAt", embed.createdAt)
                        put("x", embed.x.toDouble())
                        put("y", embed.y.toDouble())
                        put("width", embed.width.toDouble())
                        put("title", embed.title)
                        if (embed.groupId != null) put("groupId", embed.groupId)
                    })
                    is VlmEmbed.Model3dGlb -> put(JSONObject().apply {
                        put("type", "MODEL_3D_GLB")
                        put("id", embed.id)
                        put("assetFile", embed.assetFile)
                        put("label", embed.label)
                        put("x", embed.x.toDouble())
                        put("y", embed.y.toDouble())
                        put("width", embed.width.toDouble())
                        put("height", embed.height.toDouble())
                        put("yaw", embed.yaw.toDouble())
                        put("pitch", embed.pitch.toDouble())
                        put("zoom", embed.zoom.toDouble())
                        if (embed.groupId != null) put("groupId", embed.groupId)
                    })
                    is VlmEmbed.ImageEmbed -> put(JSONObject().apply {
                        put("type", "IMAGE")
                        put("id", embed.id)
                        put("assetFile", embed.assetFile)
                        put("x", embed.x.toDouble())
                        put("y", embed.y.toDouble())
                        put("width", embed.width.toDouble())
                        put("height", embed.height.toDouble())
                        put("layerId", embed.layerId)
                        put("cropLeft", embed.cropLeft.toDouble())
                        put("cropTop", embed.cropTop.toDouble())
                        put("cropRight", embed.cropRight.toDouble())
                        put("cropBottom", embed.cropBottom.toDouble())
                        if (embed.rotationDeg != 0f) put("rotationDeg", embed.rotationDeg.toDouble())
                        if (embed.groupId != null) put("groupId", embed.groupId)
                    })
                    is VlmEmbed.WebClip -> put(JSONObject().apply {
                        put("type", "WEB_CLIP")
                        put("id", embed.id)
                        put("title", embed.title)
                        put("url", embed.url)
                        put("x", embed.x.toDouble())
                        put("y", embed.y.toDouble())
                        put("width", embed.width.toDouble())
                        if (embed.groupId != null) put("groupId", embed.groupId)
                    })
                    is VlmEmbed.VideoEmbed -> put(JSONObject().apply {
                        put("type", "VIDEO")
                        put("id", embed.id)
                        put("assetFile", embed.assetFile)
                        put("title", embed.title)
                        put("durationMs", embed.durationMs)
                        put("x", embed.x.toDouble())
                        put("y", embed.y.toDouble())
                        put("width", embed.width.toDouble())
                        put("height", embed.height.toDouble())
                        if (embed.groupId != null) put("groupId", embed.groupId)
                    })
                    is VlmEmbed.Unknown -> put(JSONObject(embed.rawJson))
                }
            }
        }

        return JSONObject().apply {
            put("width", page.width.toDouble())
            put("height", page.height.toDouble())
            put("template", page.template.name)
            put("templateSpacing", page.templateSpacing.toDouble())
            put("paperColorHex", page.paperColorHex)
            if (page.lineColorHex != null) put("lineColorHex", page.lineColorHex)
            put("lineOpacity", page.lineOpacity.toDouble())
            put("showMargin", page.showMargin)
            put("marginColorHex", page.marginColorHex)
            if (page.bgImageAsset != null) put("bgImageAsset", page.bgImageAsset)
            if (page.customTemplateId != null) put("customTemplateId", page.customTemplateId)
            if (page.templateConfig != null) put("templateConfig", JSONObject(serializeTemplateConfig(page.templateConfig)))
            put("background", page.background.name)
            put("layers", layersArr)
            put("strokes", strokesArr)
            put("textBoxes", textBoxesArr)
            put("tapeMasks", tapesArr)
            put("embeds", embedsArr)
            if (page.canvasMode != VlmCanvasMode.PAGED) put("canvasMode", page.canvasMode.name)
            if (page.noteFont != NoteFont.SANS) put("noteFont", page.noteFont.name)
        }.toString(2)
    }

    fun serializeTemplateConfig(cfg: VlmTemplateConfig): String = JSONObject().apply {
        put("columns", cfg.columns)
        put("rows", cfg.rows)
        put("spacingX", cfg.spacingX.toDouble())
        put("spacingY", cfg.spacingY.toDouble())
        put("strokeThicknessPx", cfg.strokeThicknessPx.toDouble())
        put("dotRadiusPx", cfg.dotRadiusPx.toDouble())
        put("marginTop", cfg.marginTop.toDouble())
        put("marginBottom", cfg.marginBottom.toDouble())
        put("marginLeft", cfg.marginLeft.toDouble())
        put("marginRight", cfg.marginRight.toDouble())
        put("headerHeight", cfg.headerHeight.toDouble())
        put("lineStyle", cfg.lineStyle.name)
        put("accentEveryN", cfg.accentEveryN)
        put("accentColorHex", cfg.accentColorHex)
        put("bgFitMode", cfg.bgFitMode.name)
        put("bgOpacity", cfg.bgOpacity.toDouble())
        put("paperGrain", cfg.paperGrain.toDouble())
    }.toString()

    fun parseTemplateConfig(json: String?): VlmTemplateConfig? {
        if (json.isNullOrBlank()) return null
        return runCatching {
            val o = JSONObject(json)
            VlmTemplateConfig(
                columns = o.optInt("columns", 0).coerceIn(0, 80),
                rows = o.optInt("rows", 0).coerceIn(0, 120),
                spacingX = o.optDouble("spacingX", 44.0).toFloat().coerceIn(8f, 160f),
                spacingY = o.optDouble("spacingY", 44.0).toFloat().coerceIn(8f, 160f),
                strokeThicknessPx = o.optDouble("strokeThicknessPx", 1.15).toFloat().coerceIn(0.4f, 6f),
                dotRadiusPx = o.optDouble("dotRadiusPx", 1.8).toFloat().coerceIn(0.6f, 8f),
                marginTop = o.optDouble("marginTop", 70.0).toFloat().coerceIn(0f, 280f),
                marginBottom = o.optDouble("marginBottom", 50.0).toFloat().coerceIn(0f, 280f),
                marginLeft = o.optDouble("marginLeft", 45.0).toFloat().coerceIn(0f, 240f),
                marginRight = o.optDouble("marginRight", 45.0).toFloat().coerceIn(0f, 240f),
                headerHeight = o.optDouble("headerHeight", 0.0).toFloat().coerceIn(0f, 260f),
                lineStyle = VlmLineStyle.entries.find { it.name == o.optString("lineStyle") } ?: VlmLineStyle.SOLID,
                accentEveryN = o.optInt("accentEveryN", 0).coerceIn(0, 20),
                accentColorHex = o.optString("accentColorHex", "#5B7E6C").ifBlank { "#5B7E6C" },
                bgFitMode = VlmBgFitMode.entries.find { it.name == o.optString("bgFitMode") } ?: VlmBgFitMode.COVER,
                bgOpacity = o.optDouble("bgOpacity", 1.0).toFloat().coerceIn(0.1f, 1f),
                paperGrain = o.optDouble("paperGrain", 0.55).toFloat().coerceIn(0f, 1f)
            )
        }.getOrNull()
    }

    fun parsePageJson(jsonText: String): VlmPageJson {
        val obj = JSONObject(jsonText)
        val template = PageTemplate.entries.find { it.name == obj.optString("template") } ?: PageTemplate.RULED
        val background = VlmBackgroundType.entries.find { it.name == obj.optString("background") } ?: VlmBackgroundType.NONE

        val strokesArr = obj.optJSONArray("strokes") ?: JSONArray()
        val strokes = List(strokesArr.length()) { sIdx ->
            val sObj = strokesArr.getJSONObject(sIdx)
            val ptsArr = sObj.optJSONArray("points") ?: JSONArray()
            val pts = List(ptsArr.length()) { pIdx ->
                val pObj = ptsArr.getJSONObject(pIdx)
                VlmStrokePoint(
                    x = pObj.optDouble("x", 0.0).toFloat(),
                    y = pObj.optDouble("y", 0.0).toFloat(),
                    pressure = pObj.optDouble("pressure", 1.0).toFloat(),
                    tiltX = pObj.optDouble("tiltX", 0.0).toFloat(),
                    tiltY = pObj.optDouble("tiltY", 0.0).toFloat(),
                    timeMs = pObj.optLong("timeMs", 0L)
                )
            }
            VlmStroke(
                id = sObj.optString("id"),
                points = pts,
                colorHex = sObj.optString("colorHex", "#1E2325"),
                strokeWidth = sObj.optDouble("strokeWidth", 4.5).toFloat(),
                isHighlighter = sObj.optBoolean("isHighlighter", false),
                penStyle = VlmPenStyle.entries.find { it.name == sObj.optString("penStyle") }
                    ?: if (sObj.optBoolean("isHighlighter", false)) VlmPenStyle.HIGHLIGHTER else VlmPenStyle.FOUNTAIN,
                layerId = sObj.optString("layerId").takeIf { it.isNotBlank() && it != "null" } ?: VlmLayer.DEFAULT_LAYER_ID,
                nibAngleDeg = sObj.optDouble("nibAngleDeg", 40.0).toFloat().coerceIn(0f, 90f),
                tipShape = TipShape.entries.find { it.name == sObj.optString("tipShape") } ?: TipShape.ROUND,
                opacity = sObj.optDouble("opacity", 1.0).toFloat().coerceIn(0.08f, 1f),
                groupId = sObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" },
                audioRefId = sObj.optString("audioRefId").takeIf { it.isNotBlank() && it != "null" },
                audioOffsetMs = if (sObj.has("audioOffsetMs") && !sObj.isNull("audioOffsetMs")) {
                    sObj.getLong("audioOffsetMs")
                } else {
                    null
                }
            )
        }

        val layersArr = obj.optJSONArray("layers")
        val layers = if (layersArr != null && layersArr.length() > 0) {
            List(layersArr.length()) { idx ->
                val lObj = layersArr.getJSONObject(idx)
                VlmLayer(
                    id = lObj.optString("id").ifBlank { "layer_$idx" },
                    name = lObj.optString("name", "Layer ${idx + 1}"),
                    visible = lObj.optBoolean("visible", true),
                    locked = lObj.optBoolean("locked", false),
                    opacity = lObj.optDouble("opacity", 1.0).toFloat().coerceIn(0.1f, 1f)
                )
            }
        } else {
            listOf(VlmLayer())
        }

        val textBoxesArr = obj.optJSONArray("textBoxes") ?: JSONArray()
        val textBoxes = List(textBoxesArr.length()) { idx ->
            val tbObj = textBoxesArr.getJSONObject(idx)
            VlmTextBox(
                id = tbObj.optString("id").ifBlank { "tb_$idx" },
                x = tbObj.optDouble("x", 120.0).toFloat(),
                y = tbObj.optDouble("y", 160.0).toFloat(),
                width = tbObj.optDouble("width", 280.0).toFloat(),
                text = tbObj.optString("text", ""),
                colorHex = tbObj.optString("colorHex", "#1E2325"),
                fontSizeSp = tbObj.optDouble("fontSizeSp", 18.0).toFloat().coerceIn(10f, 48f),
                isBold = tbObj.optBoolean("isBold", false),
                bgTintHex = tbObj.optString("bgTintHex").takeIf { it.isNotBlank() && it != "null" },
                layerId = tbObj.optString("layerId").takeIf { it.isNotBlank() && it != "null" } ?: VlmLayer.DEFAULT_LAYER_ID,
                rotationDeg = tbObj.optDouble("rotationDeg", 0.0).toFloat(),
                align = tbObj.optString("align", "LEFT").ifBlank { "LEFT" },
                groupId = tbObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }
            )
        }

        val tapesArr = obj.optJSONArray("tapeMasks") ?: JSONArray()
        val tapeMasks = List(tapesArr.length()) { idx ->
            val tObj = tapesArr.getJSONObject(idx)
            VlmTapeMask(
                id = tObj.optString("id"),
                x = tObj.optDouble("x", 0.0).toFloat(),
                y = tObj.optDouble("y", 0.0).toFloat(),
                width = tObj.optDouble("width", 180.0).toFloat(),
                height = tObj.optDouble("height", 44.0).toFloat(),
                label = tObj.optString("label", "Active Recall"),
                isRevealed = tObj.optBoolean("isRevealed", false),
                groupId = tObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }
            )
        }

        val embedsArr = obj.optJSONArray("embeds") ?: JSONArray()
        val embeds = List(embedsArr.length()) { idx ->
            val eObj = embedsArr.getJSONObject(idx)
            when (val type = eObj.optString("type")) {
                "AUDIO_WAVEFORM" -> {
                    val peaksArr = eObj.optJSONArray("waveformPeaks") ?: JSONArray()
                    VlmEmbed.AudioWaveform(
                        id = eObj.optString("id"),
                        assetFile = eObj.optString("assetFile"),
                        durationMs = eObj.optLong("durationMs", 0L),
                        waveformPeaks = List(peaksArr.length()) { pIdx -> peaksArr.optDouble(pIdx, 0.3).toFloat() },
                        createdAt = eObj.optLong("createdAt", System.currentTimeMillis()),
                        x = eObj.optDouble("x", 64.0).toFloat(),
                        y = eObj.optDouble("y", 86.0 + idx * 108.0).toFloat(),
                        width = eObj.optDouble("width", 360.0).toFloat(),
                        title = eObj.optString("title", "Voice Note").ifBlank { "Voice Note" },
                        groupId = eObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }
                    )
                }
                "MODEL_3D_GLB" -> VlmEmbed.Model3dGlb(
                    id = eObj.optString("id"),
                    assetFile = eObj.optString("assetFile"),
                    label = eObj.optString("label", "3D Model"),
                    x = eObj.optDouble("x", 180.0).toFloat(),
                    y = eObj.optDouble("y", 340.0).toFloat(),
                    width = eObj.optDouble("width", 260.0).toFloat(),
                    height = eObj.optDouble("height", 210.0).toFloat(),
                    yaw = eObj.optDouble("yaw", 25.0).toFloat(),
                    pitch = eObj.optDouble("pitch", -18.0).toFloat(),
                    zoom = eObj.optDouble("zoom", 1.0).toFloat(),
                    groupId = eObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }
                )
                "IMAGE" -> VlmEmbed.ImageEmbed(
                    id = eObj.optString("id"),
                    assetFile = eObj.optString("assetFile"),
                    x = eObj.optDouble("x", 140.0).toFloat(),
                    y = eObj.optDouble("y", 220.0).toFloat(),
                    width = eObj.optDouble("width", 300.0).toFloat(),
                    height = eObj.optDouble("height", 220.0).toFloat(),
                    layerId = eObj.optString("layerId").takeIf { it.isNotBlank() && it != "null" } ?: VlmLayer.DEFAULT_LAYER_ID,
                    cropLeft = eObj.optDouble("cropLeft", 0.0).toFloat().coerceIn(0f, 0.9f),
                    cropTop = eObj.optDouble("cropTop", 0.0).toFloat().coerceIn(0f, 0.9f),
                    cropRight = eObj.optDouble("cropRight", 1.0).toFloat().coerceIn(0.1f, 1f),
                    cropBottom = eObj.optDouble("cropBottom", 1.0).toFloat().coerceIn(0.1f, 1f),
                    rotationDeg = eObj.optDouble("rotationDeg", 0.0).toFloat(),
                    groupId = eObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }
                )
                "WEB_CLIP" -> VlmEmbed.WebClip(
                    id = eObj.optString("id"),
                    title = eObj.optString("title", "Web Clip").ifBlank { "Web Clip" },
                    url = eObj.optString("url", "https://example.com"),
                    x = eObj.optDouble("x", 120.0).toFloat(),
                    y = eObj.optDouble("y", 180.0).toFloat(),
                    width = eObj.optDouble("width", 340.0).toFloat(),
                    groupId = eObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }
                )
                "VIDEO" -> VlmEmbed.VideoEmbed(
                    id = eObj.optString("id"),
                    assetFile = eObj.optString("assetFile"),
                    title = eObj.optString("title", "Video").ifBlank { "Video" },
                    durationMs = eObj.optLong("durationMs", 0L),
                    x = eObj.optDouble("x", 120.0).toFloat(),
                    y = eObj.optDouble("y", 220.0).toFloat(),
                    width = eObj.optDouble("width", 380.0).toFloat(),
                    height = eObj.optDouble("height", 240.0).toFloat(),
                    groupId = eObj.optString("groupId").takeIf { it.isNotBlank() && it != "null" }
                )
                else -> VlmEmbed.Unknown(
                    id = eObj.optString("id", "unknown_$idx"),
                    type = type,
                    rawJson = eObj.toString()
                )
            }
        }

        val tplCfgObj = obj.optJSONObject("templateConfig")
        return VlmPageJson(
            width = obj.optDouble("width", 1000.0).toFloat(),
            height = obj.optDouble("height", 1294.0).toFloat(),
            template = template,
            templateSpacing = obj.optDouble("templateSpacing", 44.0).toFloat().coerceIn(8f, 160f),
            paperColorHex = obj.optString("paperColorHex", "#FAF8F3").ifBlank { "#FAF8F3" },
            lineColorHex = obj.optString("lineColorHex").takeIf { it.isNotBlank() && it != "null" },
            lineOpacity = obj.optDouble("lineOpacity", 0.85).toFloat().coerceIn(0.1f, 1f),
            showMargin = obj.optBoolean("showMargin", true),
            marginColorHex = obj.optString("marginColorHex", "#B06756").ifBlank { "#B06756" },
            bgImageAsset = obj.optString("bgImageAsset").takeIf { it.isNotBlank() && it != "null" },
            customTemplateId = obj.optString("customTemplateId").takeIf { it.isNotBlank() && it != "null" },
            templateConfig = tplCfgObj?.let { parseTemplateConfig(it.toString()) },
            background = background,
            layers = layers,
            strokes = strokes,
            textBoxes = textBoxes,
            tapeMasks = tapeMasks,
            embeds = embeds,
            canvasMode = VlmCanvasMode.entries.find { it.name == obj.optString("canvasMode") } ?: VlmCanvasMode.PAGED,
            noteFont = NoteFont.entries.find { it.name == obj.optString("noteFont") } ?: NoteFont.SANS
        )
    }
}
