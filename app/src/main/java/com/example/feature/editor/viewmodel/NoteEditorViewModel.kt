package com.example.feature.editor.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.CustomTemplateEntity
import com.example.core.database.PageTemplate
import com.example.core.settings.LassoMode
import com.example.core.settings.LassoTypeFilters
import com.example.core.settings.PerToolSettings
import com.example.core.settings.PressureCurve
import com.example.core.settings.TipShape
import com.example.core.vlm.BundledGlbPreset
import com.example.core.vlm.GlbMeshData
import com.example.core.vlm.GlbMeshLoader
import com.example.core.vlm.VlmBackgroundType
import com.example.core.vlm.VlmCanvasMode
import com.example.core.vlm.VlmEmbed
import com.example.core.vlm.VlmLayer
import com.example.core.vlm.VlmManifest
import com.example.core.vlm.VlmPackageManager
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmStrokePoint
import com.example.core.vlm.VlmTapeMask
import com.example.core.vlm.VlmTemplateConfig
import com.example.core.vlm.VlmTextBox
import com.example.feature.editor.engine.AdaptiveStrokeFilter
import com.example.feature.editor.engine.LiveInkController
import com.example.feature.editor.engine.MagicStrokeAnim
import com.example.feature.editor.engine.RulerState
import com.example.feature.editor.engine.buildPresetShapePoints
import com.example.feature.editor.engine.isPointInPolygon
import com.example.feature.editor.engine.recognizeShapePoints
import com.example.feature.editor.engine.snapLineEndpointWithAngleHint
import com.example.feature.editor.engine.strokeMatchesBox
import com.example.feature.editor.engine.strokeMatchesLasso
import com.example.feature.editor.ui.BrowserPresentationMode
import com.example.feature.library.data.LibraryRepository
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

enum class CanvasTool(val label: String) {
    PEN("Pen"),
    HIGHLIGHTER("Highlight"),
    ERASER("Eraser"),
    TAPE("Smart Tape"),
    LASSO("Lasso"),
    SHAPE("Shape"),
    TEXT("Text")
}

enum class PageNavMode(val label: String) {
    PDF_VERTICAL("PDF Scroll"),
    HORIZONTAL_SWIPE("Slide Pages"),
    SINGLE_PAGE("Single Page")
}

data class OpenNoteTab(
    val documentId: String,
    val title: String
)

data class NoteEditorUiState(
    val documentId: String = "",
    val title: String = "Untitled Note",
    val folderId: String? = null,
    val accentColorHex: String = "#5B7E6C",
    val manifest: VlmManifest? = null,
    val openTabs: List<OpenNoteTab> = emptyList(),
    val pages: List<VlmPageJson> = listOf(VlmPageJson()),
    val currentPageIndex: Int = 0,
    val pageNavMode: PageNavMode = PageNavMode.PDF_VERTICAL,
    val activeLayerId: String = VlmLayer.DEFAULT_LAYER_ID,
    val activeTool: CanvasTool = CanvasTool.PEN,
    val activeShapeKind: String = "RECT",
    val penColorHex: String = "#1E2325",
    val penStyle: VlmPenStyle = VlmPenStyle.FOUNTAIN,
    val nibAngleDeg: Float = 42f,
    val strokeWidth: Float = 5.2f,
    val strokeOpacity: Float = 1f,
    val toolSettings: Map<VlmPenStyle, PerToolSettings> = PerToolSettings.defaultMap(),
    val lassoMode: LassoMode = LassoMode.FREEDOM,
    val lassoFilters: LassoTypeFilters = LassoTypeFilters(),
    val hasClipboard: Boolean = false,
    val hasActiveMagic: Boolean = false,
    val activeDraftPoints: List<VlmStrokePoint> = emptyList(),
    val isLineHoldMode: Boolean = false,
    val magicStrokes: List<MagicStrokeAnim> = emptyList(),
    val tapeDraftRect: VlmTapeMask? = null,
    val lassoPolygon: List<VlmStrokePoint> = emptyList(),
    val selectedStrokeIds: Set<String> = emptySet(),
    val selectedEmbedIds: Set<String> = emptySet(),
    val selectedTextBoxIds: Set<String> = emptySet(),
    val selectedTapeIds: Set<String> = emptySet(),
    val ruler: RulerState = RulerState(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isRecording: Boolean = false,
    val recordingEmbedId: String? = null,
    val recordingElapsedMs: Long = 0L,
    val liveAmplitude: Float = 0.08f,
    val liveWaveformPeaks: List<Float> = List(36) { 0.08f },
    val playingAudioId: String? = null,
    val playbackPositionMs: Long = 0L,
    val loadedGlbMeshes: Map<String, GlbMeshData> = emptyMap(),
    val loadedBitmaps: Map<String, Bitmap> = emptyMap(),
    val selectedGlbEmbed: VlmEmbed.Model3dGlb? = null,
    val cropTargetImageId: String? = null,
    val browserMode: BrowserPresentationMode = BrowserPresentationMode.HIDDEN,
    val browserUrl: String = "https://en.wikipedia.org",
    val browserSplitRatio: Float = 0.56f,
    val isSplitSwapped: Boolean = false,
    val secondaryNoteId: String? = null,
    val secondaryNoteTitle: String = "",
    val secondaryNotePages: List<VlmPageJson> = emptyList(),
    val secondaryNoteBitmaps: Map<String, Bitmap> = emptyMap(),
    val editingTextBox: VlmTextBox? = null,
    val activeInlineTextBoxId: String? = null,
    val showNewTextBoxSheet: Boolean = false,
    val customTemplates: List<CustomTemplateEntity> = emptyList(),
    val isSaving: Boolean = false,
    val statusMessage: String? = null
) {
    val page: VlmPageJson
        get() = pages.getOrNull(currentPageIndex) ?: pages.firstOrNull() ?: VlmPageJson()

    val hasSelection: Boolean
        get() = selectedStrokeIds.isNotEmpty() || selectedEmbedIds.isNotEmpty() ||
            selectedTextBoxIds.isNotEmpty() || selectedTapeIds.isNotEmpty()

    val selectionCount: Int
        get() = selectedStrokeIds.size + selectedEmbedIds.size + selectedTextBoxIds.size + selectedTapeIds.size

    val isSelectionGrouped: Boolean
        get() {
            val pg = page
            return pg.strokes.any { it.id in selectedStrokeIds && it.groupId != null } ||
                pg.textBoxes.any { it.id in selectedTextBoxIds && it.groupId != null } ||
                pg.tapeMasks.any { it.id in selectedTapeIds && it.groupId != null } ||
                pg.embeds.any { e -> e.id in selectedEmbedIds && e.groupIdOrNull() != null }
        }
}

private fun VlmEmbed.groupIdOrNull(): String? = when (this) {
    is VlmEmbed.AudioWaveform -> groupId
    is VlmEmbed.ImageEmbed -> groupId
    is VlmEmbed.Model3dGlb -> groupId
    is VlmEmbed.WebClip -> groupId
    is VlmEmbed.VideoEmbed -> groupId
    is VlmEmbed.Unknown -> null
}

class NoteEditorViewModel(
    private val repository: LibraryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private var workspaceDir: File? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingTickerJob: Job? = null
    private var recordingStartMs: Long = 0L

    private var mediaPlayer: MediaPlayer? = null
    private var playbackTickerJob: Job? = null

    val liveInk = LiveInkController()

    private data class ClipboardPayload(
        val strokes: List<VlmStroke> = emptyList(),
        val textBoxes: List<VlmTextBox> = emptyList(),
        val tapeMasks: List<VlmTapeMask> = emptyList(),
        val embeds: List<VlmEmbed> = emptyList()
    ) {
        val isNotEmpty: Boolean get() = strokes.isNotEmpty() || textBoxes.isNotEmpty() || tapeMasks.isNotEmpty() || embeds.isNotEmpty()
    }
    private var clipboard: ClipboardPayload? = null

    private var tapeDragOrigin: Pair<Float, Float>? = null
    private var shapeDragOrigin: Pair<Float, Float>? = null
    private val strokeFilter = AdaptiveStrokeFilter()
    private var lineHoldAnchor: VlmStrokePoint? = null
    private var pendingRecordingPos: Pair<Float, Float>? = null

    private val undoStacks = mutableMapOf<Int, ArrayDeque<VlmPageJson>>()
    private val redoStacks = mutableMapOf<Int, ArrayDeque<VlmPageJson>>()

    init {
        viewModelScope.launch {
            repository.observeCustomTemplates().collect { list ->
                _uiState.update { it.copy(customTemplates = list) }
            }
        }
    }

    fun openDocument(docId: String, fallbackTemplate: PageTemplate = PageTemplate.DOTTED) {
        stopRecordingInternal(commitEmbed = false)
        stopPlaybackInternal()
        undoStacks.clear()
        redoStacks.clear()

        viewModelScope.launch {
            val docEntity = repository.getDocumentById(docId)
            val wsDir = repository.getWorkspaceDir(docId)
            val vlmFile = docEntity?.vlmPath?.let { File(it) } ?: repository.getVlmFile(docId)

            val loaded = withContext(Dispatchers.IO) {
                val unpacked = if (vlmFile.exists()) {
                    VlmPackageManager.unpackToWorkspace(vlmFile, wsDir)
                } else {
                    null
                }
                val manifest = unpacked ?: VlmManifest(
                    id = docId,
                    title = docEntity?.title ?: "Untitled Note",
                    createdAt = docEntity?.createdAt ?: System.currentTimeMillis(),
                    lastModified = docEntity?.lastModified ?: System.currentTimeMillis(),
                    folderId = docEntity?.folderId,
                    accentColorHex = "#5B7E6C",
                    tags = docEntity?.tagsCsv?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                )

                val pageOrder = manifest.pageOrder.ifEmpty { listOf("page_001.json") }
                val loadedPages = pageOrder.map { name ->
                    VlmPackageManager.readPageFromWorkspace(wsDir, name, fallbackTemplate)
                }.ifEmpty { listOf(VlmPageJson(template = fallbackTemplate)) }

                val meshes = mutableMapOf<String, GlbMeshData>()
                val bitmaps = mutableMapOf<String, Bitmap>()
                loadedPages.forEach { pg ->
                    meshes.putAll(loadMeshesForPage(wsDir, pg))
                    bitmaps.putAll(loadBitmapsForPage(wsDir, pg))
                }
                Triple(manifest, loadedPages, meshes to bitmaps)
            }

            workspaceDir = wsDir
            val finalTitle = docEntity?.title ?: loaded.first.title
            val existingTabs = _uiState.value.openTabs
            val updatedTabs = if (existingTabs.any { it.documentId == docId }) {
                existingTabs.map { if (it.documentId == docId) it.copy(title = finalTitle) else it }
            } else {
                (existingTabs + OpenNoteTab(docId, finalTitle)).takeLast(6)
            }

            val firstLayer = loaded.second.first().layers.firstOrNull()?.id ?: VlmLayer.DEFAULT_LAYER_ID
            _uiState.update { state ->
                state.copy(
                    documentId = docId,
                    title = finalTitle,
                    folderId = docEntity?.folderId ?: loaded.first.folderId,
                    accentColorHex = loaded.first.accentColorHex,
                    manifest = loaded.first,
                    openTabs = updatedTabs,
                    pages = loaded.second,
                    currentPageIndex = 0,
                    activeLayerId = firstLayer,
                    activeDraftPoints = emptyList(),
                    tapeDraftRect = null,
                    lassoPolygon = emptyList(),
                    selectedStrokeIds = emptySet(),
                    canUndo = false,
                    canRedo = false,
                    loadedGlbMeshes = loaded.third.first,
                    loadedBitmaps = loaded.third.second
                )
            }
        }
    }

    fun switchTab(docId: String) {
        if (docId == _uiState.value.documentId) return
        saveNote {
            openDocument(docId)
        }
    }

    fun closeTab(docId: String, onAllClosed: () -> Unit) {
        val currentTabs = _uiState.value.openTabs
        val remaining = currentTabs.filterNot { it.documentId == docId }
        if (remaining.isEmpty()) {
            saveNote(onSaved = onAllClosed)
            return
        }
        _uiState.update { it.copy(openTabs = remaining) }
        if (docId == _uiState.value.documentId) {
            saveNote {
                openDocument(remaining.last().documentId)
            }
        }
    }

    private fun loadMeshesForPage(wsDir: File, page: VlmPageJson): Map<String, GlbMeshData> {
        val result = mutableMapOf<String, GlbMeshData>()
        page.embeds.filterIsInstance<VlmEmbed.Model3dGlb>().forEach { embed ->
            val glbFile = File(File(wsDir, "assets"), embed.assetFile)
            result[embed.id] = GlbMeshLoader.loadMesh(glbFile)
        }
        return result
    }

    private fun loadBitmapsForPage(wsDir: File, page: VlmPageJson): Map<String, Bitmap> {
        val result = mutableMapOf<String, Bitmap>()
        val assetsDir = File(wsDir, "assets")
        page.bgImageAsset?.let { name ->
            val file = File(assetsDir, name)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.let { result[name] = it }
            }
        }
        page.embeds.filterIsInstance<VlmEmbed.ImageEmbed>().forEach { embed ->
            val file = File(assetsDir, embed.assetFile)
            if (file.exists()) {
                BitmapFactory.decodeFile(file.absolutePath)?.let { result[embed.assetFile] = it }
            }
        }
        return result
    }

    // ---- Undo / Redo ----
    private fun pushUndoSnapshot(pageIndex: Int = _uiState.value.currentPageIndex) {
        val snap = _uiState.value.pages.getOrNull(pageIndex) ?: return
        val stack = undoStacks.getOrPut(pageIndex) { ArrayDeque() }
        stack.addLast(snap)
        if (stack.size > 30) stack.removeFirst()
        redoStacks[pageIndex]?.clear()
        syncUndoFlags(pageIndex)
    }

    private fun syncUndoFlags(pageIndex: Int = _uiState.value.currentPageIndex) {
        _uiState.update {
            it.copy(
                canUndo = (undoStacks[pageIndex]?.isNotEmpty() == true),
                canRedo = (redoStacks[pageIndex]?.isNotEmpty() == true)
            )
        }
    }

    private fun updateCurrentPage(recordUndo: Boolean = false, transform: (VlmPageJson) -> VlmPageJson) {
        val idx = _uiState.value.currentPageIndex
        if (recordUndo) pushUndoSnapshot(idx)
        _uiState.update { state ->
            val list = state.pages.toMutableList()
            if (idx in list.indices) {
                list[idx] = transform(list[idx])
            }
            state.copy(pages = list)
        }
    }

    fun undo() {
        val idx = _uiState.value.currentPageIndex
        val undoStack = undoStacks[idx] ?: return
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeLast()
        val current = _uiState.value.page
        redoStacks.getOrPut(idx) { ArrayDeque() }.addLast(current)
        _uiState.update { state ->
            val list = state.pages.toMutableList()
            if (idx in list.indices) list[idx] = previous
            state.copy(pages = list, selectedStrokeIds = emptySet())
        }
        syncUndoFlags(idx)
    }

    fun redo() {
        val idx = _uiState.value.currentPageIndex
        val redoStack = redoStacks[idx] ?: return
        if (redoStack.isEmpty()) return
        val next = redoStack.removeLast()
        val current = _uiState.value.page
        undoStacks.getOrPut(idx) { ArrayDeque() }.addLast(current)
        _uiState.update { state ->
            val list = state.pages.toMutableList()
            if (idx in list.indices) list[idx] = next
            state.copy(pages = list, selectedStrokeIds = emptySet())
        }
        syncUndoFlags(idx)
    }

    // ---- Multi-Page Management ----
    fun switchPage(index: Int) {
        val clamped = index.coerceIn(0, (_uiState.value.pages.size - 1).coerceAtLeast(0))
        _uiState.update { state ->
            val pg = state.pages[clamped]
            state.copy(
                currentPageIndex = clamped,
                activeLayerId = pg.layers.firstOrNull()?.id ?: VlmLayer.DEFAULT_LAYER_ID,
                selectedStrokeIds = emptySet(),
                selectedEmbedIds = emptySet(),
                selectedTextBoxIds = emptySet(),
                selectedTapeIds = emptySet(),
                lassoPolygon = emptyList(),
                activeDraftPoints = emptyList(),
                isLineHoldMode = false
            )
        }
        syncUndoFlags(clamped)
    }

    /** Switches active target page cleanly during continuous PDF scroll without wiping selection unnecessarily. */
    fun setActivePageForGesture(index: Int) {
        val clamped = index.coerceIn(0, (_uiState.value.pages.size - 1).coerceAtLeast(0))
        if (clamped == _uiState.value.currentPageIndex) return
        _uiState.update { state ->
            val pg = state.pages[clamped]
            state.copy(
                currentPageIndex = clamped,
                activeLayerId = pg.layers.firstOrNull()?.id ?: VlmLayer.DEFAULT_LAYER_ID
            )
        }
        syncUndoFlags(clamped)
    }

    fun setPageNavMode(mode: PageNavMode) {
        _uiState.update { it.copy(pageNavMode = mode) }
    }

    fun addPage() {
        val cur = _uiState.value.page
        val fresh = VlmPageJson(
            width = cur.width,
            height = cur.height,
            template = cur.template,
            templateSpacing = cur.templateSpacing,
            paperColorHex = cur.paperColorHex,
            lineColorHex = cur.lineColorHex,
            lineOpacity = cur.lineOpacity,
            showMargin = cur.showMargin,
            marginColorHex = cur.marginColorHex,
            bgImageAsset = cur.bgImageAsset,
            customTemplateId = cur.customTemplateId,
            templateConfig = cur.templateConfig
        )
        _uiState.update { state ->
            val newPages = state.pages + fresh
            val newIndex = newPages.lastIndex
            state.copy(
                pages = newPages,
                currentPageIndex = newIndex,
                activeLayerId = VlmLayer.DEFAULT_LAYER_ID,
                selectedStrokeIds = emptySet(),
                selectedEmbedIds = emptySet(),
                selectedTextBoxIds = emptySet(),
                selectedTapeIds = emptySet(),
                statusMessage = "Page ${newPages.size} added"
            )
        }
        syncUndoFlags()
        saveNote()
    }

    fun duplicatePage(index: Int) {
        val src = _uiState.value.pages.getOrNull(index) ?: return
        val copy = src.copy(
            strokes = src.strokes.map { it.copy(id = UUID.randomUUID().toString()) },
            textBoxes = src.textBoxes.map { it.copy(id = UUID.randomUUID().toString()) }
        )
        _uiState.update { state ->
            val list = state.pages.toMutableList()
            val insertAt = (index + 1).coerceAtMost(list.size)
            list.add(insertAt, copy)
            state.copy(pages = list, currentPageIndex = insertAt, statusMessage = "Page duplicated")
        }
        saveNote()
    }

    fun deletePage(index: Int) {
        if (_uiState.value.pages.size <= 1) return
        _uiState.update { state ->
            val list = state.pages.toMutableList()
            if (index !in list.indices) return@update state
            list.removeAt(index)
            val nextIdx = index.coerceIn(0, list.lastIndex)
            state.copy(pages = list, currentPageIndex = nextIdx, selectedStrokeIds = emptySet())
        }
        saveNote()
    }

    // ---- Tools & Pen Settings ----
    fun selectTool(tool: CanvasTool) {
        _uiState.update {
            val clear = tool != CanvasTool.LASSO
            it.copy(
                activeTool = tool,
                selectedStrokeIds = if (clear) emptySet() else it.selectedStrokeIds,
                selectedEmbedIds = if (clear) emptySet() else it.selectedEmbedIds,
                selectedTextBoxIds = if (clear) emptySet() else it.selectedTextBoxIds,
                selectedTapeIds = if (clear) emptySet() else it.selectedTapeIds,
                lassoPolygon = emptyList()
            )
        }
    }

    fun syncToolSettingsFromPrefs(map: Map<VlmPenStyle, PerToolSettings>) {
        _uiState.update { state ->
            val cur = map[state.penStyle] ?: PerToolSettings.defaultFor(state.penStyle)
            state.copy(
                toolSettings = map,
                strokeWidth = cur.size,
                strokeOpacity = cur.opacity,
                nibAngleDeg = cur.nibAngleDeg,
                penColorHex = cur.colorHex
            )
        }
    }

    fun selectPenStyleAndActivate(style: VlmPenStyle) {
        _uiState.update { state ->
            val tool = if (style == VlmPenStyle.HIGHLIGHTER) CanvasTool.HIGHLIGHTER else CanvasTool.PEN
            val ts = state.toolSettings[style] ?: PerToolSettings.defaultFor(style)
            state.copy(
                penStyle = style,
                activeTool = tool,
                strokeWidth = ts.size,
                strokeOpacity = ts.opacity,
                nibAngleDeg = ts.nibAngleDeg,
                penColorHex = ts.colorHex,
                selectedStrokeIds = emptySet(),
                selectedEmbedIds = emptySet(),
                selectedTextBoxIds = emptySet(),
                selectedTapeIds = emptySet()
            )
        }
    }

    fun setPenStyle(style: VlmPenStyle) = selectPenStyleAndActivate(style)

    fun updateActiveToolSettings(style: VlmPenStyle, updated: PerToolSettings): Map<VlmPenStyle, PerToolSettings> {
        val nextMap = _uiState.value.toolSettings + (style to updated)
        _uiState.update { state ->
            if (state.penStyle == style) {
                state.copy(
                    toolSettings = nextMap,
                    strokeWidth = updated.size,
                    strokeOpacity = updated.opacity,
                    nibAngleDeg = updated.nibAngleDeg,
                    penColorHex = updated.colorHex
                )
            } else {
                state.copy(toolSettings = nextMap)
            }
        }
        return nextMap
    }

    fun setLassoMode(mode: LassoMode) {
        liveInk.lassoMode = mode
        _uiState.update { it.copy(lassoMode = mode) }
    }

    fun setLassoFilters(filters: LassoTypeFilters) {
        _uiState.update { it.copy(lassoFilters = filters) }
    }

    fun setNibAngleDeg(angleDeg: Float) {
        val clamped = angleDeg.coerceIn(0f, 90f)
        val style = _uiState.value.penStyle
        val cur = _uiState.value.toolSettings[style] ?: PerToolSettings.defaultFor(style)
        _uiState.update {
            it.copy(
                nibAngleDeg = clamped,
                toolSettings = it.toolSettings + (style to cur.copy(nibAngleDeg = clamped))
            )
        }
    }

    fun selectPenColor(hex: String) {
        _uiState.update { state ->
            val nextTool = when (state.activeTool) {
                CanvasTool.ERASER, CanvasTool.TAPE -> CanvasTool.PEN
                else -> state.activeTool
            }
            val style = state.penStyle
            val cur = state.toolSettings[style] ?: PerToolSettings.defaultFor(style)
            state.copy(
                penColorHex = hex,
                activeTool = nextTool,
                toolSettings = state.toolSettings + (style to cur.copy(colorHex = hex))
            )
        }
    }

    fun setStrokeWidth(width: Float) {
        val clamped = width.coerceIn(1.5f, 28f)
        val style = _uiState.value.penStyle
        val cur = _uiState.value.toolSettings[style] ?: PerToolSettings.defaultFor(style)
        _uiState.update {
            it.copy(
                strokeWidth = clamped,
                toolSettings = it.toolSettings + (style to cur.copy(size = clamped))
            )
        }
    }

    fun setShapeKind(kind: String) {
        _uiState.update { it.copy(activeShapeKind = kind, activeTool = CanvasTool.SHAPE) }
    }

    fun pruneExpiredMagicStrokes(nowMs: Long) {
        val changed = liveInk.pruneExpiredMagic(nowMs)
        if (changed) {
            liveInk.notifyDraw()
            _uiState.update { it.copy(hasActiveMagic = liveInk.hasActiveMagic) }
        }
    }

    // ---- Ruler ----
    fun toggleRuler() {
        val pg = _uiState.value.page
        _uiState.update { state ->
            val next = if (state.ruler.visible) {
                state.ruler.copy(visible = false)
            } else {
                state.ruler.copy(
                    visible = true,
                    centerX = pg.width / 2f,
                    centerY = pg.height * 0.48f,
                    length = (pg.width * 0.68f).coerceIn(360f, 760f)
                )
            }
            state.copy(ruler = next)
        }
    }

    fun moveRuler(dxPage: Float, dyPage: Float) {
        val pg = _uiState.value.page
        _uiState.update { state ->
            state.copy(
                ruler = state.ruler.copy(
                    centerX = (state.ruler.centerX + dxPage).coerceIn(40f, pg.width - 40f),
                    centerY = (state.ruler.centerY + dyPage).coerceIn(40f, pg.height - 40f)
                )
            )
        }
    }

    fun rotateRuler(angleDeg: Float) {
        _uiState.update { state ->
            state.copy(ruler = state.ruler.copy(angleDeg = angleDeg))
        }
    }

    // ---- Title & Custom Templates ----
    fun updateTitle(newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                title = trimmed,
                manifest = state.manifest?.copy(title = trimmed),
                openTabs = state.openTabs.map {
                    if (it.documentId == state.documentId) it.copy(title = trimmed) else it
                }
            )
        }
    }

    fun applyTemplateStyle(
        template: PageTemplate,
        spacing: Float,
        paperHex: String,
        lineHex: String,
        lineOpacity: Float,
        showMargin: Boolean,
        templateConfig: VlmTemplateConfig? = null
    ) {
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(
                template = template,
                templateSpacing = spacing.coerceIn(12f, 120f),
                paperColorHex = paperHex,
                lineColorHex = lineHex,
                lineOpacity = lineOpacity.coerceIn(0.1f, 1f),
                showMargin = showMargin,
                templateConfig = templateConfig ?: pg.templateConfig?.copy(
                    spacingX = spacing.coerceIn(12f, 120f),
                    spacingY = spacing.coerceIn(12f, 120f)
                )
            )
        }
        saveNote()
    }

    fun applyCustomTemplate(tpl: CustomTemplateEntity) {
        viewModelScope.launch {
            val wsDir = workspaceDir
            var bgAsset: String? = null
            var loadedBmp: Bitmap? = null
            if (!tpl.backgroundImagePath.isNullOrBlank() && wsDir != null) {
                val src = File(tpl.backgroundImagePath)
                if (src.exists()) {
                    withContext(Dispatchers.IO) {
                        val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                        val destName = "tpl_bg_${tpl.id}.jpg"
                        val dest = File(assetsDir, destName)
                        src.copyTo(dest, overwrite = true)
                        bgAsset = destName
                        loadedBmp = BitmapFactory.decodeFile(dest.absolutePath)
                    }
                }
            }
            val parsedCfg = VlmPackageManager.parseTemplateConfig(tpl.advancedConfigJson)
            updateCurrentPage(recordUndo = true) { pg ->
                pg.copy(
                    template = tpl.baseTemplate,
                    templateSpacing = tpl.spacing,
                    paperColorHex = tpl.paperColorHex,
                    lineColorHex = tpl.lineColorHex,
                    lineOpacity = tpl.lineOpacity,
                    showMargin = tpl.showMargin,
                    marginColorHex = tpl.marginColorHex,
                    bgImageAsset = bgAsset,
                    customTemplateId = tpl.id,
                    templateConfig = parsedCfg,
                    background = if (bgAsset != null) VlmBackgroundType.IMAGE else VlmBackgroundType.NONE
                )
            }
            if (bgAsset != null && loadedBmp != null) {
                _uiState.update { it.copy(loadedBitmaps = it.loadedBitmaps + (bgAsset!! to loadedBmp!!)) }
            }
            saveNote()
        }
    }

    fun saveCustomTemplate(entity: CustomTemplateEntity) {
        viewModelScope.launch {
            val wsDir = workspaceDir
            val bgAsset = _uiState.value.page.bgImageAsset
            val persistedBgPath = if (entity.backgroundImagePath == null && wsDir != null && bgAsset != null) {
                val src = File(File(wsDir, "assets"), bgAsset)
                if (src.exists()) repository.copyTemplateBackgroundImage(Uri.fromFile(src)) else null
            } else {
                entity.backgroundImagePath
            }
            val finalEntity = entity.copy(backgroundImagePath = persistedBgPath)
            repository.saveCustomTemplate(finalEntity)
            _uiState.update { it.copy(statusMessage = "Saved template '${finalEntity.name}'") }
        }
    }

    fun deleteCustomTemplate(id: String) {
        viewModelScope.launch {
            repository.deleteCustomTemplate(id)
        }
    }

    fun importBackgroundImage(context: Context, uri: Uri) {
        val wsDir = workspaceDir ?: return
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                val fileName = "bg_${UUID.randomUUID()}.jpg"
                val dest = File(assetsDir, fileName)
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    } ?: return@withContext null
                    val bmp = BitmapFactory.decodeFile(dest.absolutePath) ?: return@withContext null
                    fileName to bmp
                }.getOrNull()
            }
            if (copied != null) {
                updateCurrentPage(recordUndo = true) {
                    it.copy(bgImageAsset = copied.first, background = VlmBackgroundType.IMAGE)
                }
                _uiState.update {
                    it.copy(
                        loadedBitmaps = it.loadedBitmaps + copied,
                        statusMessage = "Background image applied"
                    )
                }
                saveNote()
            }
        }
    }

    fun clearBackgroundImage() {
        updateCurrentPage(recordUndo = true) {
            it.copy(bgImageAsset = null, background = VlmBackgroundType.NONE)
        }
        saveNote()
    }

    /** Imports any size image as the page template beneath ink, matching the page size to the image's natural pixels! */
    fun importTemplateImageExactSize(context: Context, uri: Uri) {
        val wsDir = workspaceDir ?: return
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                val fileName = "tpl_img_${UUID.randomUUID()}.jpg"
                val dest = File(assetsDir, fileName)
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    } ?: return@withContext null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(dest.absolutePath, bounds)
                    val natW = bounds.outWidth.coerceAtLeast(320)
                    val natH = bounds.outHeight.coerceAtLeast(320)
                    // Keep rendered bitmap crisp while safely avoiding OOM on huge photos
                    val maxDim = 2200
                    var sample = 1
                    while (natW / sample > maxDim || natH / sample > maxDim) sample *= 2
                    val bmp = BitmapFactory.decodeFile(
                        dest.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    ) ?: return@withContext null
                    Triple(fileName, bmp, natW.toFloat() to natH.toFloat())
                }.getOrNull()
            }
            if (loaded != null) {
                val (fileName, bmp, dims) = loaded
                val targetW = dims.first.coerceIn(320f, 3200f)
                val targetH = dims.second.coerceIn(320f, 4096f)
                updateCurrentPage(recordUndo = true) { pg ->
                    pg.copy(
                        width = targetW,
                        height = targetH,
                        bgImageAsset = fileName,
                        background = VlmBackgroundType.IMAGE,
                        templateConfig = (pg.templateConfig ?: VlmTemplateConfig()).copy(
                            bgFitMode = com.example.core.vlm.VlmBgFitMode.STRETCH,
                            bgOpacity = 1f
                        )
                    )
                }
                _uiState.update {
                    it.copy(
                        loadedBitmaps = it.loadedBitmaps + (fileName to bmp),
                        statusMessage = "Template set (${targetW.toInt()} × ${targetH.toInt()} px)"
                    )
                }
                saveNote()
            }
        }
    }

    fun applyPageDimensions(widthPx: Float, heightPx: Float) {
        val w = widthPx.coerceIn(320f, 3200f)
        val h = heightPx.coerceIn(320f, 4096f)
        updateCurrentPage(recordUndo = true) { it.copy(width = w, height = h) }
        _uiState.update { it.copy(statusMessage = "Page size: ${w.toInt()} × ${h.toInt()} px") }
        saveNote()
    }

    fun togglePageOrientation() {
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(width = pg.height, height = pg.width)
        }
        val p = _uiState.value.page
        _uiState.update {
            it.copy(statusMessage = if (p.width > p.height) "Switched to Landscape" else "Switched to Portrait")
        }
        saveNote()
    }

    // ---- Layers Management ----
    fun selectLayer(layerId: String) {
        _uiState.update { it.copy(activeLayerId = layerId) }
    }

    fun addLayer() {
        val count = _uiState.value.page.layers.size + 1
        val newLayer = VlmLayer(id = "layer_${UUID.randomUUID().toString().take(8)}", name = "Layer $count")
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(layers = pg.layers + newLayer)
        }
        _uiState.update { it.copy(activeLayerId = newLayer.id) }
    }

    fun toggleLayerVisibility(layerId: String) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(layers = pg.layers.map { if (it.id == layerId) it.copy(visible = !it.visible) else it })
        }
    }

    fun toggleLayerLock(layerId: String) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(layers = pg.layers.map { if (it.id == layerId) it.copy(locked = !it.locked) else it })
        }
    }

    fun setLayerOpacity(layerId: String, opacity: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(layers = pg.layers.map { if (it.id == layerId) it.copy(opacity = opacity.coerceIn(0.1f, 1f)) else it })
        }
    }

    fun moveLayer(layerId: String, delta: Int) {
        updateCurrentPage(recordUndo = false) { pg ->
            val list = pg.layers.toMutableList()
            val idx = list.indexOfFirst { it.id == layerId }
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx in list.indices && target != idx) {
                val item = list.removeAt(idx)
                list.add(target, item)
            }
            pg.copy(layers = list)
        }
    }

    fun deleteLayer(layerId: String) {
        if (_uiState.value.page.layers.size <= 1) return
        updateCurrentPage(recordUndo = true) { pg ->
            val remaining = pg.layers.filterNot { it.id == layerId }
            pg.copy(
                layers = remaining,
                strokes = pg.strokes.filterNot { it.layerId == layerId },
                textBoxes = pg.textBoxes.filterNot { it.layerId == layerId }
            )
        }
        if (_uiState.value.activeLayerId == layerId) {
            _uiState.update { it.copy(activeLayerId = it.page.layers.first().id) }
        }
    }

    // ---- Drawing, Shapes, Tape, Eraser & Lasso ----
    private fun isActiveLayerWritable(): Boolean {
        val pg = _uiState.value.page
        val layer = pg.layers.firstOrNull { it.id == _uiState.value.activeLayerId } ?: return true
        return layer.visible && !layer.locked
    }

    fun cancelActiveStroke() {
        tapeDragOrigin = null
        shapeDragOrigin = null
        lineHoldAnchor = null
        strokeFilter.reset()
        liveInk.clearDraft()
    }

    fun beginStrokeOrAction(
        pageX: Float,
        pageY: Float,
        pressure: Float,
        pressureCurve: PressureCurve,
        isStylus: Boolean = false,
        tiltX: Float = 0f,
        tiltY: Float = 0f,
        timeMs: Long = System.currentTimeMillis()
    ) {
        val state = _uiState.value
        val pg = state.page
        val cx = pageX.coerceIn(0f, pg.width)
        val cy = pageY.coerceIn(0f, pg.height)
        lineHoldAnchor = null
        liveInk.activePageIndex = state.currentPageIndex
        liveInk.lassoMode = state.lassoMode

        val toolSet = state.toolSettings[state.penStyle] ?: PerToolSettings.defaultFor(state.penStyle)

        when (state.activeTool) {
            CanvasTool.PEN, CanvasTool.HIGHLIGHTER -> {
                if (!isActiveLayerWritable()) {
                    _uiState.update { it.copy(statusMessage = "Active layer is locked or hidden") }
                    return
                }
                strokeFilter.reset()
                val mappedP = mapPressure(pressure, pressureCurve)
                val pt = strokeFilter.filter(
                    x = cx,
                    y = cy,
                    rawPressure = mappedP,
                    isStylus = isStylus,
                    tiltX = tiltX,
                    tiltY = tiltY,
                    timeMs = timeMs,
                    stabilization = toolSet.stabilization,
                    pressureSensitivity = toolSet.pressureSensitivity
                )
                val isHL = state.activeTool == CanvasTool.HIGHLIGHTER || state.penStyle == VlmPenStyle.HIGHLIGHTER
                liveInk.draftStyle = if (isHL) VlmPenStyle.HIGHLIGHTER else state.penStyle
                liveInk.draftColorHex = state.penColorHex
                liveInk.draftWidth = state.strokeWidth
                liveInk.draftOpacity = state.strokeOpacity
                liveInk.draftNibAngleDeg = state.nibAngleDeg
                liveInk.draftTipShape = toolSet.tipShape
                liveInk.draftIsHighlighter = isHL
                liveInk.isLineHoldMode = false
                liveInk.predictedTip = null
                liveInk.draftPoints.clear()
                liveInk.draftPoints.add(pt)
                // ZERO ViewModel setState during pointerdown!
                liveInk.notifyDraw()
            }
            CanvasTool.SHAPE -> {
                if (!isActiveLayerWritable()) return
                shapeDragOrigin = cx to cy
                liveInk.draftStyle = VlmPenStyle.BALLPOINT
                liveInk.draftColorHex = state.penColorHex
                liveInk.draftWidth = state.strokeWidth
                liveInk.draftOpacity = state.strokeOpacity
                liveInk.draftTipShape = TipShape.ROUND
                liveInk.draftIsHighlighter = false
                liveInk.isLineHoldMode = false
                liveInk.predictedTip = null
                liveInk.draftPoints.clear()
                liveInk.draftPoints.add(VlmStrokePoint(cx, cy))
                liveInk.draftPoints.add(VlmStrokePoint(cx, cy))
                liveInk.notifyDraw()
            }
            CanvasTool.TAPE -> {
                tapeDragOrigin = cx to cy
                liveInk.tapeDraftRect = VlmTapeMask(UUID.randomUUID().toString(), cx, cy, 18f, 18f)
                liveInk.notifyDraw()
            }
            CanvasTool.LASSO -> {
                liveInk.lassoPoints.clear()
                liveInk.lassoPoints.add(VlmStrokePoint(cx, cy))
                liveInk.notifyDraw()
                if (state.hasSelection) {
                    _uiState.update {
                        it.copy(
                            selectedStrokeIds = emptySet(),
                            selectedEmbedIds = emptySet(),
                            selectedTextBoxIds = emptySet(),
                            selectedTapeIds = emptySet()
                        )
                    }
                }
            }
            CanvasTool.ERASER -> eraseNear(cx, cy)
            CanvasTool.TEXT -> {
                spawnInlineTextBoxAt(cx, cy)
            }
        }
    }

    fun moveStrokeOrAction(
        pageX: Float,
        pageY: Float,
        pressure: Float,
        pressureCurve: PressureCurve,
        isStylus: Boolean = false,
        tiltX: Float = 0f,
        tiltY: Float = 0f,
        timeMs: Long = System.currentTimeMillis()
    ) {
        val state = _uiState.value
        val pg = state.page
        val cx = pageX.coerceIn(0f, pg.width)
        val cy = pageY.coerceIn(0f, pg.height)
        val toolSet = state.toolSettings[state.penStyle] ?: PerToolSettings.defaultFor(state.penStyle)

        when (state.activeTool) {
            CanvasTool.PEN, CanvasTool.HIGHLIGHTER -> {
                if (!isActiveLayerWritable()) return
                if (liveInk.isLineHoldMode) {
                    val anchor = lineHoldAnchor ?: liveInk.draftPoints.firstOrNull() ?: return
                    val rawEnd = VlmStrokePoint(cx, cy, mapPressure(pressure, pressureCurve), tiltX, tiltY, timeMs)
                    val snappedEnd = snapLineEndpointWithAngleHint(anchor, rawEnd)
                    liveInk.draftPoints.clear()
                    liveInk.draftPoints.add(anchor)
                    liveInk.draftPoints.add(snappedEnd)
                    liveInk.predictedTip = null
                    liveInk.notifyDraw()
                    return
                }
                val mappedP = mapPressure(pressure, pressureCurve)
                val smoothedPt = strokeFilter.filter(
                    x = cx,
                    y = cy,
                    rawPressure = mappedP,
                    isStylus = isStylus,
                    tiltX = tiltX,
                    tiltY = tiltY,
                    timeMs = timeMs,
                    stabilization = toolSet.stabilization,
                    pressureSensitivity = toolSet.pressureSensitivity
                )
                val last = liveInk.draftPoints.lastOrNull()
                if (last == null || hypot(smoothedPt.x - last.x, smoothedPt.y - last.y) >= 1.4f) {
                    liveInk.draftPoints.add(smoothedPt)
                }
                liveInk.predictedTip = strokeFilter.predictTip()
                // ZERO ViewModel setState during pointermove!
                liveInk.notifyDraw()
            }
            CanvasTool.SHAPE -> {
                val origin = shapeDragOrigin ?: return
                val pts = buildPresetShapePoints(state.activeShapeKind, origin.first, origin.second, cx, cy)
                liveInk.draftPoints.clear()
                liveInk.draftPoints.addAll(pts)
                liveInk.notifyDraw()
            }
            CanvasTool.TAPE -> {
                val origin = tapeDragOrigin ?: return
                val minX = min(origin.first, cx)
                val minY = min(origin.second, cy)
                val w = max(28f, abs(cx - origin.first))
                val h = max(22f, abs(cy - origin.second))
                liveInk.tapeDraftRect = liveInk.tapeDraftRect?.copy(x = minX, y = minY, width = w, height = h)
                liveInk.notifyDraw()
            }
            CanvasTool.LASSO -> {
                if (state.lassoMode == LassoMode.BOXED) {
                    val start = liveInk.lassoPoints.firstOrNull() ?: VlmStrokePoint(cx, cy)
                    liveInk.lassoPoints.clear()
                    liveInk.lassoPoints.add(start)
                    liveInk.lassoPoints.add(VlmStrokePoint(cx, cy))
                    liveInk.notifyDraw()
                } else {
                    val last = liveInk.lassoPoints.lastOrNull()
                    if (last == null || hypot(cx - last.x, cy - last.y) >= 6f) {
                        liveInk.lassoPoints.add(VlmStrokePoint(cx, cy))
                        liveInk.notifyDraw()
                    }
                }
            }
            CanvasTool.ERASER -> eraseNear(cx, cy)
            CanvasTool.TEXT -> Unit
        }
    }

    fun tryAutoSnapActiveStroke(): Boolean {
        val state = _uiState.value
        if (state.activeTool != CanvasTool.PEN && state.activeTool != CanvasTool.HIGHLIGHTER) return false
        if (liveInk.isLineHoldMode) return true
        val snapped = recognizeShapePoints(liveInk.draftPoints.toList()) ?: return false
        liveInk.draftPoints.clear()
        liveInk.draftPoints.addAll(snapped)
        liveInk.predictedTip = null
        if (snapped.size == 2) {
            lineHoldAnchor = snapped.first()
            liveInk.isLineHoldMode = true
            _uiState.update { it.copy(statusMessage = "Line snapped — drag to resize") }
        } else {
            _uiState.update { it.copy(statusMessage = "Shape snapped") }
        }
        liveInk.notifyDraw()
        return true
    }

    fun endStrokeOrAction() {
        val current = _uiState.value
        when (current.activeTool) {
            CanvasTool.PEN, CanvasTool.HIGHLIGHTER, CanvasTool.SHAPE -> {
                val pts = liveInk.draftPoints.toList()
                if (pts.isNotEmpty()) {
                    val effectiveStyle = if (current.activeTool == CanvasTool.HIGHLIGHTER) {
                        VlmPenStyle.HIGHLIGHTER
                    } else if (current.activeTool == CanvasTool.SHAPE) {
                        VlmPenStyle.BALLPOINT
                    } else {
                        current.penStyle
                    }
                    val isHighlighter = effectiveStyle == VlmPenStyle.HIGHLIGHTER
                    val styleSettings = current.toolSettings[effectiveStyle]
                        ?: PerToolSettings.defaultFor(effectiveStyle)
                    val stroke = VlmStroke(
                        id = UUID.randomUUID().toString(),
                        points = pts,
                        colorHex = current.penColorHex,
                        strokeWidth = if (isHighlighter) current.strokeWidth * 3.4f else current.strokeWidth,
                        isHighlighter = isHighlighter,
                        penStyle = effectiveStyle,
                        layerId = current.activeLayerId,
                        nibAngleDeg = current.nibAngleDeg,
                        opacity = current.strokeOpacity,
                        tipShape = if (effectiveStyle == VlmPenStyle.BALLPOINT && current.activeTool == CanvasTool.SHAPE) {
                            TipShape.ROUND
                        } else {
                            styleSettings.tipShape
                        },
                        audioRefId = if (current.isRecording) current.recordingEmbedId else null,
                        audioOffsetMs = if (current.isRecording) current.recordingElapsedMs else null
                    )
                    if (effectiveStyle == VlmPenStyle.MAGIC) {
                        liveInk.magicStrokes.add(MagicStrokeAnim(stroke = stroke, endedAtMs = System.currentTimeMillis()))
                        _uiState.update { it.copy(hasActiveMagic = true) }
                    } else {
                        // Single commit on pointerup!
                        updateCurrentPage(recordUndo = true) { it.copy(strokes = it.strokes + stroke) }
                    }
                }
                shapeDragOrigin = null
                lineHoldAnchor = null
                strokeFilter.reset()
                liveInk.clearDraft()
            }
            CanvasTool.TAPE -> {
                val rect = liveInk.tapeDraftRect
                if (rect != null && rect.width >= 24f && rect.height >= 20f) {
                    updateCurrentPage(recordUndo = true) { it.copy(tapeMasks = it.tapeMasks + rect) }
                }
                tapeDragOrigin = null
                liveInk.clearDraft()
            }
            CanvasTool.LASSO -> {
                val pts = liveInk.lassoPoints.toList()
                val pg = current.page
                val filters = current.lassoFilters
                if (pts.size >= 2) {
                    var hitStrokes = emptySet<String>()
                    var hitTexts = emptySet<String>()
                    var hitTapes = emptySet<String>()
                    var hitEmbeds = emptySet<String>()

                    if (current.lassoMode == LassoMode.BOXED) {
                        val p0 = pts.first(); val p1 = pts.last()
                        val box = RectF(min(p0.x, p1.x), min(p0.y, p1.y), max(p0.x, p1.x), max(p0.y, p1.y))
                        if (box.width() > 6f || box.height() > 6f) {
                            hitStrokes = pg.strokes.filter { s ->
                                val isHL = s.isHighlighter || s.penStyle == VlmPenStyle.HIGHLIGHTER
                                val allowed = if (isHL) filters.highlighter else filters.handwrite
                                allowed && strokeMatchesBox(s, box)
                            }.map { it.id }.toSet()
                            if (filters.text) {
                                hitTexts = pg.textBoxes.filter { tb ->
                                    RectF.intersects(box, RectF(tb.x, tb.y, tb.x + tb.width, tb.y + 60f))
                                }.map { it.id }.toSet()
                            }
                            if (filters.tape) {
                                hitTapes = pg.tapeMasks.filter { m ->
                                    RectF.intersects(box, RectF(m.x, m.y, m.x + m.width, m.y + m.height))
                                }.map { it.id }.toSet()
                            }
                            hitEmbeds = pg.embeds.filter { e ->
                                when (e) {
                                    is VlmEmbed.ImageEmbed -> filters.image && RectF.intersects(box, RectF(e.x, e.y, e.x + e.width, e.y + e.height))
                                    is VlmEmbed.AudioWaveform -> filters.voiceNote && RectF.intersects(box, RectF(e.x, e.y, e.x + e.width, e.y + 92f))
                                    is VlmEmbed.Model3dGlb -> filters.image && RectF.intersects(box, RectF(e.x, e.y, e.x + e.width, e.y + e.height))
                                    is VlmEmbed.WebClip -> filters.text && RectF.intersects(box, RectF(e.x, e.y, e.x + e.width, e.y + 72f))
                                    is VlmEmbed.VideoEmbed -> filters.image && RectF.intersects(box, RectF(e.x, e.y, e.x + e.width, e.y + e.height))
                                    is VlmEmbed.Unknown -> false
                                }
                            }.map { it.id }.toSet()
                        }
                    } else if (pts.size >= 3) {
                        val offsets = pts.map { Offset(it.x, it.y) }
                        hitStrokes = pg.strokes.filter { s ->
                            val isHL = s.isHighlighter || s.penStyle == VlmPenStyle.HIGHLIGHTER
                            val allowed = if (isHL) filters.highlighter else filters.handwrite
                            allowed && strokeMatchesLasso(s, offsets)
                        }.map { it.id }.toSet()
                        if (filters.text) {
                            hitTexts = pg.textBoxes.filter { tb ->
                                isPointInPolygon(tb.x + tb.width * 0.5f, tb.y + 24f, offsets)
                            }.map { it.id }.toSet()
                        }
                        if (filters.tape) {
                            hitTapes = pg.tapeMasks.filter { m ->
                                isPointInPolygon(m.x + m.width * 0.5f, m.y + m.height * 0.5f, offsets)
                            }.map { it.id }.toSet()
                        }
                        hitEmbeds = pg.embeds.filter { e ->
                            when (e) {
                                is VlmEmbed.ImageEmbed -> filters.image && isPointInPolygon(e.x + e.width * 0.5f, e.y + e.height * 0.5f, offsets)
                                is VlmEmbed.AudioWaveform -> filters.voiceNote && isPointInPolygon(e.x + e.width * 0.5f, e.y + 42f, offsets)
                                is VlmEmbed.Model3dGlb -> filters.image && isPointInPolygon(e.x + e.width * 0.5f, e.y + e.height * 0.5f, offsets)
                                is VlmEmbed.WebClip -> filters.text && isPointInPolygon(e.x + e.width * 0.5f, e.y + 34f, offsets)
                                is VlmEmbed.VideoEmbed -> filters.image && isPointInPolygon(e.x + e.width * 0.5f, e.y + e.height * 0.5f, offsets)
                                is VlmEmbed.Unknown -> false
                            }
                        }.map { it.id }.toSet()
                    }

                    // Expand selection to include siblings sharing any matched groupId
                    val matchedGroups = buildSet {
                        pg.strokes.filter { it.id in hitStrokes }.mapNotNullTo(this) { it.groupId }
                        pg.textBoxes.filter { it.id in hitTexts }.mapNotNullTo(this) { it.groupId }
                        pg.tapeMasks.filter { it.id in hitTapes }.mapNotNullTo(this) { it.groupId }
                        pg.embeds.filter { it.id in hitEmbeds }.mapNotNullTo(this) { it.groupIdOrNull() }
                    }
                    if (matchedGroups.isNotEmpty()) {
                        hitStrokes = hitStrokes + pg.strokes.filter { it.groupId in matchedGroups }.map { it.id }
                        hitTexts = hitTexts + pg.textBoxes.filter { it.groupId in matchedGroups }.map { it.id }
                        hitTapes = hitTapes + pg.tapeMasks.filter { it.groupId in matchedGroups }.map { it.id }
                        hitEmbeds = hitEmbeds + pg.embeds.filter { it.groupIdOrNull() in matchedGroups }.map { it.id }
                    }

                    _uiState.update {
                        it.copy(
                            selectedStrokeIds = hitStrokes,
                            selectedTextBoxIds = hitTexts,
                            selectedTapeIds = hitTapes,
                            selectedEmbedIds = hitEmbeds
                        )
                    }
                }
                liveInk.clearDraft()
            }
            CanvasTool.ERASER, CanvasTool.TEXT -> Unit
        }
    }

    private fun eraseNear(pageX: Float, pageY: Float) {
        val hitRadius = max(24f, _uiState.value.strokeWidth * 3.5f)
        val pg = _uiState.value.page
        val unlockedIds = pg.layers.filter { !it.locked && it.visible }.map { it.id }.toSet()
        val removedStroke = pg.strokes.any { s ->
            s.layerId in unlockedIds && s.points.any { hypot(it.x - pageX, it.y - pageY) <= hitRadius }
        }
        val removedTape = pg.tapeMasks.any { m ->
            pageX in m.x..(m.x + m.width) && pageY in m.y..(m.y + m.height)
        }
        if (removedStroke || removedTape) {
            updateCurrentPage(recordUndo = true) { p ->
                p.copy(
                    strokes = p.strokes.filterNot { s ->
                        s.layerId in unlockedIds && s.points.any { hypot(it.x - pageX, it.y - pageY) <= hitRadius }
                    },
                    tapeMasks = p.tapeMasks.filterNot { m ->
                        pageX in m.x..(m.x + m.width) && pageY in m.y..(m.y + m.height)
                    }
                )
            }
        }
    }

    fun onCanvasTap(pageX: Float, pageY: Float) {
        val pg = _uiState.value.page
        val hitTape = pg.tapeMasks.lastOrNull { m ->
            pageX in m.x..(m.x + m.width) && pageY in m.y..(m.y + m.height)
        }
        if (hitTape != null) {
            updateCurrentPage(recordUndo = false) { p ->
                p.copy(tapeMasks = p.tapeMasks.map { if (it.id == hitTape.id) it.copy(isRevealed = !it.isRevealed) else it })
            }
            return
        }
        // Audio-ink sync tap
        val audioStroke = pg.strokes.lastOrNull { s ->
            s.audioRefId != null && s.points.any { hypot(it.x - pageX, it.y - pageY) <= 28f }
        }
        if (audioStroke?.audioRefId != null) {
            val embed = pg.embeds.filterIsInstance<VlmEmbed.AudioWaveform>().firstOrNull { it.id == audioStroke.audioRefId }
            if (embed != null) {
                playOrPauseAudio(embed, seekToMs = audioStroke.audioOffsetMs ?: 0L)
            }
        }
    }

    // ---- Full Lasso & Object Selection Actions ----
    fun selectSingleEmbed(id: String) {
        _uiState.update {
            it.copy(
                selectedStrokeIds = emptySet(),
                selectedTextBoxIds = emptySet(),
                selectedTapeIds = emptySet(),
                selectedEmbedIds = setOf(id)
            )
        }
    }

    fun selectSingleTextBox(id: String) {
        _uiState.update {
            it.copy(
                selectedStrokeIds = emptySet(),
                selectedTextBoxIds = setOf(id),
                selectedTapeIds = emptySet(),
                selectedEmbedIds = emptySet()
            )
        }
    }

    fun snapshotForSelectionDrag() {
        if (_uiState.value.hasSelection) pushUndoSnapshot()
    }

    fun moveSelection(dx: Float, dy: Float) {
        val state = _uiState.value
        if (!state.hasSelection) return
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(
                strokes = pg.strokes.map { s ->
                    if (s.id in state.selectedStrokeIds) {
                        s.copy(points = s.points.map { it.copy(x = it.x + dx, y = it.y + dy) })
                    } else s
                },
                textBoxes = pg.textBoxes.map { tb ->
                    if (tb.id in state.selectedTextBoxIds) {
                        tb.copy(x = (tb.x + dx).coerceIn(0f, pg.width - 40f), y = (tb.y + dy).coerceIn(0f, pg.height - 30f))
                    } else tb
                },
                tapeMasks = pg.tapeMasks.map { m ->
                    if (m.id in state.selectedTapeIds) {
                        m.copy(x = (m.x + dx).coerceIn(0f, pg.width - 20f), y = (m.y + dy).coerceIn(0f, pg.height - 20f))
                    } else m
                },
                embeds = pg.embeds.map { e ->
                    if (e.id !in state.selectedEmbedIds) e
                    else when (e) {
                        is VlmEmbed.ImageEmbed -> e.copy(x = e.x + dx, y = e.y + dy)
                        is VlmEmbed.AudioWaveform -> e.copy(x = e.x + dx, y = e.y + dy)
                        is VlmEmbed.Model3dGlb -> e.copy(x = e.x + dx, y = e.y + dy)
                        is VlmEmbed.WebClip -> e.copy(x = e.x + dx, y = e.y + dy)
                        is VlmEmbed.VideoEmbed -> e.copy(x = e.x + dx, y = e.y + dy)
                        is VlmEmbed.Unknown -> e
                    }
                }
            )
        }
    }

    fun scaleSelection(factor: Float) {
        val state = _uiState.value
        if (!state.hasSelection) return
        val pg = state.page
        val xs = mutableListOf<Float>()
        val ys = mutableListOf<Float>()
        pg.strokes.filter { it.id in state.selectedStrokeIds }.forEach { s -> s.points.forEach { xs.add(it.x); ys.add(it.y) } }
        pg.textBoxes.filter { it.id in state.selectedTextBoxIds }.forEach { xs.add(it.x + it.width * 0.5f); ys.add(it.y + 24f) }
        pg.tapeMasks.filter { it.id in state.selectedTapeIds }.forEach { xs.add(it.x + it.width * 0.5f); ys.add(it.y + it.height * 0.5f) }
        pg.embeds.filter { it.id in state.selectedEmbedIds }.forEach { e ->
            when (e) {
                is VlmEmbed.ImageEmbed -> { xs.add(e.x + e.width * 0.5f); ys.add(e.y + e.height * 0.5f) }
                is VlmEmbed.AudioWaveform -> { xs.add(e.x + e.width * 0.5f); ys.add(e.y + 42f) }
                is VlmEmbed.Model3dGlb -> { xs.add(e.x + e.width * 0.5f); ys.add(e.y + e.height * 0.5f) }
                is VlmEmbed.WebClip -> { xs.add(e.x + e.width * 0.5f); ys.add(e.y + 34f) }
                is VlmEmbed.VideoEmbed -> { xs.add(e.x + e.width * 0.5f); ys.add(e.y + e.height * 0.5f) }
                is VlmEmbed.Unknown -> Unit
            }
        }
        if (xs.isEmpty()) return
        val cx = xs.average().toFloat()
        val cy = ys.average().toFloat()
        updateCurrentPage(recordUndo = true) { p ->
            p.copy(
                strokes = p.strokes.map { s ->
                    if (s.id in state.selectedStrokeIds) {
                        s.copy(
                            strokeWidth = (s.strokeWidth * factor).coerceIn(1.5f, 44f),
                            points = s.points.map { pt -> pt.copy(x = cx + (pt.x - cx) * factor, y = cy + (pt.y - cy) * factor) }
                        )
                    } else s
                },
                textBoxes = p.textBoxes.map { tb ->
                    if (tb.id in state.selectedTextBoxIds) {
                        tb.copy(
                            x = cx + (tb.x - cx) * factor,
                            y = cy + (tb.y - cy) * factor,
                            width = (tb.width * factor).coerceIn(120f, 800f),
                            fontSizeSp = (tb.fontSizeSp * factor).coerceIn(10f, 52f)
                        )
                    } else tb
                },
                tapeMasks = p.tapeMasks.map { m ->
                    if (m.id in state.selectedTapeIds) {
                        m.copy(
                            x = cx + (m.x - cx) * factor,
                            y = cy + (m.y - cy) * factor,
                            width = (m.width * factor).coerceIn(40f, 860f),
                            height = (m.height * factor).coerceIn(28f, 600f)
                        )
                    } else m
                },
                embeds = p.embeds.map { e ->
                    if (e.id !in state.selectedEmbedIds) e
                    else when (e) {
                        is VlmEmbed.ImageEmbed -> e.copy(
                            x = cx + (e.x - cx) * factor,
                            y = cy + (e.y - cy) * factor,
                            width = (e.width * factor).coerceIn(90f, pg.width * 0.92f),
                            height = (e.height * factor).coerceIn(70f, pg.height * 0.85f)
                        )
                        is VlmEmbed.AudioWaveform -> e.copy(width = (e.width * factor).coerceIn(260f, 620f))
                        is VlmEmbed.Model3dGlb -> e.copy(
                            x = cx + (e.x - cx) * factor,
                            y = cy + (e.y - cy) * factor,
                            width = (e.width * factor).coerceIn(140f, 560f),
                            height = (e.height * factor).coerceIn(120f, 480f)
                        )
                        is VlmEmbed.WebClip -> e.copy(width = (e.width * factor).coerceIn(220f, 640f))
                        is VlmEmbed.VideoEmbed -> e.copy(
                            x = cx + (e.x - cx) * factor,
                            y = cy + (e.y - cy) * factor,
                            width = (e.width * factor).coerceIn(180f, 760f),
                            height = (e.height * factor).coerceIn(120f, 520f)
                        )
                        is VlmEmbed.Unknown -> e
                    }
                }
            )
        }
    }

    fun recolorSelection(colorHex: String) {
        val state = _uiState.value
        if (!state.hasSelection) return
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(
                strokes = pg.strokes.map { if (it.id in state.selectedStrokeIds) it.copy(colorHex = colorHex) else it },
                textBoxes = pg.textBoxes.map { if (it.id in state.selectedTextBoxIds) it.copy(colorHex = colorHex) else it }
            )
        }
    }

    fun duplicateSelection() {
        val state = _uiState.value
        if (!state.hasSelection) return
        val pg = state.page
        val copyStrokes = pg.strokes.filter { it.id in state.selectedStrokeIds }.map { s ->
            s.copy(id = UUID.randomUUID().toString(), groupId = null, points = s.points.map { it.copy(x = it.x + 28f, y = it.y + 28f) })
        }
        val copyTexts = pg.textBoxes.filter { it.id in state.selectedTextBoxIds }.map { tb ->
            tb.copy(id = UUID.randomUUID().toString(), groupId = null, x = tb.x + 28f, y = tb.y + 28f)
        }
        val copyTapes = pg.tapeMasks.filter { it.id in state.selectedTapeIds }.map { m ->
            m.copy(id = UUID.randomUUID().toString(), groupId = null, x = m.x + 28f, y = m.y + 28f)
        }
        val copyEmbeds = pg.embeds.filter { it.id in state.selectedEmbedIds }.map { e ->
            when (e) {
                is VlmEmbed.ImageEmbed -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 28f, y = e.y + 28f)
                is VlmEmbed.AudioWaveform -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 28f, y = e.y + 28f)
                is VlmEmbed.Model3dGlb -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 28f, y = e.y + 28f)
                is VlmEmbed.WebClip -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 28f, y = e.y + 28f)
                is VlmEmbed.VideoEmbed -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 28f, y = e.y + 28f)
                is VlmEmbed.Unknown -> e
            }
        }
        updateCurrentPage(recordUndo = true) {
            it.copy(
                strokes = it.strokes + copyStrokes,
                textBoxes = it.textBoxes + copyTexts,
                tapeMasks = it.tapeMasks + copyTapes,
                embeds = it.embeds + copyEmbeds
            )
        }
        _uiState.update {
            it.copy(
                selectedStrokeIds = copyStrokes.map { s -> s.id }.toSet(),
                selectedTextBoxIds = copyTexts.map { t -> t.id }.toSet(),
                selectedTapeIds = copyTapes.map { t -> t.id }.toSet(),
                selectedEmbedIds = copyEmbeds.map { e -> e.id }.toSet(),
                statusMessage = "Duplicated"
            )
        }
    }

    fun groupSelection() {
        val state = _uiState.value
        if (state.selectionCount < 2) return
        val newGroup = "grp_${UUID.randomUUID().toString().take(8)}"
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(
                strokes = pg.strokes.map { if (it.id in state.selectedStrokeIds) it.copy(groupId = newGroup) else it },
                textBoxes = pg.textBoxes.map { if (it.id in state.selectedTextBoxIds) it.copy(groupId = newGroup) else it },
                tapeMasks = pg.tapeMasks.map { if (it.id in state.selectedTapeIds) it.copy(groupId = newGroup) else it },
                embeds = pg.embeds.map { e ->
                    if (e.id !in state.selectedEmbedIds) e
                    else when (e) {
                        is VlmEmbed.ImageEmbed -> e.copy(groupId = newGroup)
                        is VlmEmbed.AudioWaveform -> e.copy(groupId = newGroup)
                        is VlmEmbed.Model3dGlb -> e.copy(groupId = newGroup)
                        is VlmEmbed.WebClip -> e.copy(groupId = newGroup)
                        is VlmEmbed.VideoEmbed -> e.copy(groupId = newGroup)
                        is VlmEmbed.Unknown -> e
                    }
                }
            )
        }
        _uiState.update { it.copy(statusMessage = "Grouped") }
    }

    fun ungroupSelection() {
        val state = _uiState.value
        if (!state.hasSelection) return
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(
                strokes = pg.strokes.map { if (it.id in state.selectedStrokeIds) it.copy(groupId = null) else it },
                textBoxes = pg.textBoxes.map { if (it.id in state.selectedTextBoxIds) it.copy(groupId = null) else it },
                tapeMasks = pg.tapeMasks.map { if (it.id in state.selectedTapeIds) it.copy(groupId = null) else it },
                embeds = pg.embeds.map { e ->
                    if (e.id !in state.selectedEmbedIds) e
                    else when (e) {
                        is VlmEmbed.ImageEmbed -> e.copy(groupId = null)
                        is VlmEmbed.AudioWaveform -> e.copy(groupId = null)
                        is VlmEmbed.Model3dGlb -> e.copy(groupId = null)
                        is VlmEmbed.WebClip -> e.copy(groupId = null)
                        is VlmEmbed.VideoEmbed -> e.copy(groupId = null)
                        is VlmEmbed.Unknown -> e
                    }
                }
            )
        }
        _uiState.update { it.copy(statusMessage = "Ungrouped") }
    }

    fun bringSelectionForward() {
        val state = _uiState.value
        if (!state.hasSelection) return
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(
                strokes = pg.strokes.filterNot { it.id in state.selectedStrokeIds } + pg.strokes.filter { it.id in state.selectedStrokeIds },
                textBoxes = pg.textBoxes.filterNot { it.id in state.selectedTextBoxIds } + pg.textBoxes.filter { it.id in state.selectedTextBoxIds },
                embeds = pg.embeds.filterNot { it.id in state.selectedEmbedIds } + pg.embeds.filter { it.id in state.selectedEmbedIds }
            )
        }
    }

    fun sendSelectionBackward() {
        val state = _uiState.value
        if (!state.hasSelection) return
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(
                strokes = pg.strokes.filter { it.id in state.selectedStrokeIds } + pg.strokes.filterNot { it.id in state.selectedStrokeIds },
                textBoxes = pg.textBoxes.filter { it.id in state.selectedTextBoxIds } + pg.textBoxes.filterNot { it.id in state.selectedTextBoxIds },
                embeds = pg.embeds.filter { it.id in state.selectedEmbedIds } + pg.embeds.filterNot { it.id in state.selectedEmbedIds }
            )
        }
    }

    fun copySelection() {
        val state = _uiState.value
        if (!state.hasSelection) return
        val pg = state.page
        clipboard = ClipboardPayload(
            strokes = pg.strokes.filter { it.id in state.selectedStrokeIds },
            textBoxes = pg.textBoxes.filter { it.id in state.selectedTextBoxIds },
            tapeMasks = pg.tapeMasks.filter { it.id in state.selectedTapeIds },
            embeds = pg.embeds.filter { it.id in state.selectedEmbedIds }
        )
        _uiState.update { it.copy(hasClipboard = true, statusMessage = "Copied to clipboard") }
    }

    fun cutSelection() {
        val state = _uiState.value
        if (!state.hasSelection) return
        val pg = state.page
        clipboard = ClipboardPayload(
            strokes = pg.strokes.filter { it.id in state.selectedStrokeIds },
            textBoxes = pg.textBoxes.filter { it.id in state.selectedTextBoxIds },
            tapeMasks = pg.tapeMasks.filter { it.id in state.selectedTapeIds },
            embeds = pg.embeds.filter { it.id in state.selectedEmbedIds }
        )
        deleteSelection()
        _uiState.update { it.copy(hasClipboard = true, statusMessage = "Cut to clipboard") }
    }

    /** Proportionally scales active Lasso selection in real time from a corner drag anchor (strokes, text, tape, images, audio!). */
    fun scaleSelectionFromAnchor(factor: Float, anchorX: Float, anchorY: Float) {
        val state = _uiState.value
        if (!state.hasSelection) return
        val f = factor.coerceIn(0.88f, 1.14f)
        updateCurrentPage(recordUndo = false) { p ->
            p.copy(
                strokes = p.strokes.map { s ->
                    if (s.id in state.selectedStrokeIds) {
                        s.copy(
                            strokeWidth = (s.strokeWidth * f).coerceIn(1.5f, 44f),
                            points = s.points.map { pt ->
                                pt.copy(x = anchorX + (pt.x - anchorX) * f, y = anchorY + (pt.y - anchorY) * f)
                            }
                        )
                    } else s
                },
                textBoxes = p.textBoxes.map { tb ->
                    if (tb.id in state.selectedTextBoxIds) {
                        val nextFont = (tb.fontSizeSp * f).coerceIn(10f, 54f)
                        val minW = nextFont * 1.8f
                        tb.copy(
                            x = anchorX + (tb.x - anchorX) * f,
                            y = anchorY + (tb.y - anchorY) * f,
                            width = (tb.width * f).coerceIn(minW, 880f),
                            fontSizeSp = nextFont
                        )
                    } else tb
                },
                tapeMasks = p.tapeMasks.map { m ->
                    if (m.id in state.selectedTapeIds) {
                        m.copy(
                            x = anchorX + (m.x - anchorX) * f,
                            y = anchorY + (m.y - anchorY) * f,
                            width = (m.width * f).coerceIn(40f, 880f),
                            height = (m.height * f).coerceIn(28f, 640f)
                        )
                    } else m
                },
                embeds = p.embeds.map { e ->
                    if (e.id !in state.selectedEmbedIds) e
                    else when (e) {
                        is VlmEmbed.ImageEmbed -> e.copy(
                            x = anchorX + (e.x - anchorX) * f,
                            y = anchorY + (e.y - anchorY) * f,
                            width = (e.width * f).coerceIn(72f, p.width * 0.94f),
                            height = (e.height * f).coerceIn(56f, p.height * 0.90f)
                        )
                        is VlmEmbed.AudioWaveform -> e.copy(
                            x = anchorX + (e.x - anchorX) * f,
                            y = anchorY + (e.y - anchorY) * f,
                            width = (e.width * f).coerceIn(210f, 680f)
                        )
                        is VlmEmbed.Model3dGlb -> e.copy(
                            x = anchorX + (e.x - anchorX) * f,
                            y = anchorY + (e.y - anchorY) * f,
                            width = (e.width * f).coerceIn(120f, 580f),
                            height = (e.height * f).coerceIn(100f, 500f)
                        )
                        is VlmEmbed.WebClip -> e.copy(
                            x = anchorX + (e.x - anchorX) * f,
                            y = anchorY + (e.y - anchorY) * f,
                            width = (e.width * f).coerceIn(180f, 640f)
                        )
                        is VlmEmbed.VideoEmbed -> e.copy(
                            x = anchorX + (e.x - anchorX) * f,
                            y = anchorY + (e.y - anchorY) * f,
                            width = (e.width * f).coerceIn(160f, 780f),
                            height = (e.height * f).coerceIn(110f, 540f)
                        )
                        is VlmEmbed.Unknown -> e
                    }
                }
            )
        }
    }

    fun pasteClipboard() {
        val payload = clipboard ?: return
        if (!payload.isNotEmpty) return
        val copyStrokes = payload.strokes.map { s ->
            s.copy(id = UUID.randomUUID().toString(), groupId = null, points = s.points.map { it.copy(x = it.x + 36f, y = it.y + 36f) })
        }
        val copyTexts = payload.textBoxes.map { tb ->
            tb.copy(id = UUID.randomUUID().toString(), groupId = null, x = tb.x + 36f, y = tb.y + 36f)
        }
        val copyTapes = payload.tapeMasks.map { m ->
            m.copy(id = UUID.randomUUID().toString(), groupId = null, x = m.x + 36f, y = m.y + 36f)
        }
        val copyEmbeds = payload.embeds.map { e ->
            when (e) {
                is VlmEmbed.ImageEmbed -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 36f, y = e.y + 36f)
                is VlmEmbed.AudioWaveform -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 36f, y = e.y + 36f)
                is VlmEmbed.Model3dGlb -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 36f, y = e.y + 36f)
                is VlmEmbed.WebClip -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 36f, y = e.y + 36f)
                is VlmEmbed.VideoEmbed -> e.copy(id = UUID.randomUUID().toString(), groupId = null, x = e.x + 36f, y = e.y + 36f)
                is VlmEmbed.Unknown -> e
            }
        }
        updateCurrentPage(recordUndo = true) {
            it.copy(
                strokes = it.strokes + copyStrokes,
                textBoxes = it.textBoxes + copyTexts,
                tapeMasks = it.tapeMasks + copyTapes,
                embeds = it.embeds + copyEmbeds
            )
        }
        _uiState.update {
            it.copy(
                selectedStrokeIds = copyStrokes.map { s -> s.id }.toSet(),
                selectedTextBoxIds = copyTexts.map { t -> t.id }.toSet(),
                selectedTapeIds = copyTapes.map { t -> t.id }.toSet(),
                selectedEmbedIds = copyEmbeds.map { e -> e.id }.toSet(),
                statusMessage = "Pasted"
            )
        }
    }

    fun deleteSelection() {
        val state = _uiState.value
        if (!state.hasSelection) return
        if (state.playingAudioId != null && state.playingAudioId in state.selectedEmbedIds) {
            stopPlaybackInternal()
        }
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(
                strokes = pg.strokes.filterNot { it.id in state.selectedStrokeIds },
                textBoxes = pg.textBoxes.filterNot { it.id in state.selectedTextBoxIds },
                tapeMasks = pg.tapeMasks.filterNot { it.id in state.selectedTapeIds },
                embeds = pg.embeds.filterNot { it.id in state.selectedEmbedIds }
            )
        }
        clearSelection()
    }

    fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedStrokeIds = emptySet(),
                selectedTextBoxIds = emptySet(),
                selectedTapeIds = emptySet(),
                selectedEmbedIds = emptySet(),
                lassoPolygon = emptyList()
            )
        }
    }

    // ---- Text Boxes (Inline spawn directly on canvas + optional styling sheet) ----
    fun openNewTextBoxSheet() = _uiState.update { it.copy(editingTextBox = null, showNewTextBoxSheet = true) }
    fun openEditTextBox(tb: VlmTextBox) = _uiState.update { it.copy(editingTextBox = tb, showNewTextBoxSheet = true) }
    fun dismissTextBoxSheet() = _uiState.update { it.copy(editingTextBox = null, showNewTextBoxSheet = false) }

    fun spawnInlineTextBoxAt(pageX: Float, pageY: Float) {
        val pg = _uiState.value.page
        val existingId = _uiState.value.activeInlineTextBoxId
        if (existingId != null) {
            commitInlineTextBox()
            return
        }
        val boxW = 280f
        val x = pageX.coerceIn(12f, (pg.width - boxW - 12f).coerceAtLeast(12f))
        val y = pageY.coerceIn(12f, (pg.height - 80f).coerceAtLeast(12f))
        val tb = VlmTextBox(
            id = UUID.randomUUID().toString(),
            x = x,
            y = y,
            width = boxW,
            text = "",
            colorHex = _uiState.value.penColorHex,
            fontSizeSp = 18f,
            isBold = false,
            layerId = _uiState.value.activeLayerId
        )
        updateCurrentPage(recordUndo = true) { it.copy(textBoxes = it.textBoxes + tb) }
        _uiState.update {
            it.copy(
                activeInlineTextBoxId = tb.id,
                selectedTextBoxIds = setOf(tb.id),
                selectedStrokeIds = emptySet(),
                selectedEmbedIds = emptySet(),
                selectedTapeIds = emptySet()
            )
        }
    }

    fun startInlineEditing(id: String) {
        _uiState.update {
            it.copy(
                activeInlineTextBoxId = id,
                selectedTextBoxIds = setOf(id),
                selectedStrokeIds = emptySet(),
                selectedEmbedIds = emptySet(),
                selectedTapeIds = emptySet()
            )
        }
    }

    fun updateInlineTextBoxText(id: String, newText: String) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(textBoxes = pg.textBoxes.map { if (it.id == id) it.copy(text = newText) else it })
        }
    }

    fun updateTextBoxStyle(id: String, fontSizeSp: Float? = null, isBold: Boolean? = null, colorHex: String? = null) {
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(textBoxes = pg.textBoxes.map { tb ->
                if (tb.id != id) tb
                else {
                    val nextSize = fontSizeSp?.coerceIn(10f, 54f) ?: tb.fontSizeSp
                    tb.copy(
                        fontSizeSp = nextSize,
                        width = tb.width.coerceAtLeast(nextSize * 1.8f),
                        isBold = isBold ?: tb.isBold,
                        colorHex = colorHex ?: tb.colorHex
                    )
                }
            })
        }
    }

    fun resizeTextBox(id: String, dxPage: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(textBoxes = pg.textBoxes.map { tb ->
                if (tb.id == id) {
                    val minW = (tb.fontSizeSp * 2.2f).coerceAtLeast(56f)
                    tb.copy(width = (tb.width + dxPage).coerceIn(minW, (pg.width - tb.x - 8f).coerceAtLeast(minW)))
                } else tb
            })
        }
    }

    fun commitInlineTextBox() {
        val activeId = _uiState.value.activeInlineTextBoxId ?: return
        val tb = _uiState.value.page.textBoxes.firstOrNull { it.id == activeId }
        if (tb != null && tb.text.isBlank()) {
            updateCurrentPage(recordUndo = false) { pg -> pg.copy(textBoxes = pg.textBoxes.filterNot { it.id == activeId }) }
        }
        _uiState.update {
            it.copy(
                activeInlineTextBoxId = null,
                selectedTextBoxIds = if (tb?.text.isNullOrBlank()) emptySet() else it.selectedTextBoxIds
            )
        }
        saveNote()
    }

    fun saveTextBox(text: String, fontSizeSp: Float, isBold: Boolean, colorHex: String, bgTintHex: String?) {
        val existing = _uiState.value.editingTextBox
        updateCurrentPage(recordUndo = true) { pg ->
            if (existing != null) {
                pg.copy(textBoxes = pg.textBoxes.map {
                    if (it.id == existing.id) it.copy(text = text, fontSizeSp = fontSizeSp, isBold = isBold, colorHex = colorHex, bgTintHex = bgTintHex) else it
                })
            } else {
                val tb = VlmTextBox(
                    id = UUID.randomUUID().toString(),
                    x = pg.width * 0.16f,
                    y = pg.height * 0.22f,
                    width = 340f,
                    text = text,
                    colorHex = colorHex,
                    fontSizeSp = fontSizeSp,
                    isBold = isBold,
                    bgTintHex = bgTintHex,
                    layerId = _uiState.value.activeLayerId
                )
                pg.copy(textBoxes = pg.textBoxes + tb)
            }
        }
        dismissTextBoxSheet()
    }

    fun moveTextBox(id: String, dx: Float, dy: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(textBoxes = pg.textBoxes.map {
                if (it.id == id) it.copy(x = (it.x + dx).coerceIn(10f, pg.width - 60f), y = (it.y + dy).coerceIn(10f, pg.height - 40f)) else it
            })
        }
    }

    fun deleteTextBox(id: String) {
        updateCurrentPage(recordUndo = true) { pg -> pg.copy(textBoxes = pg.textBoxes.filterNot { it.id == id }) }
        _uiState.update {
            it.copy(
                activeInlineTextBoxId = if (it.activeInlineTextBoxId == id) null else it.activeInlineTextBoxId,
                selectedTextBoxIds = it.selectedTextBoxIds - id
            )
        }
        dismissTextBoxSheet()
    }

    // ---- Image Insertion on Canvas ----
    fun insertImageEmbed(context: Context, uri: Uri) {
        val wsDir = workspaceDir ?: return
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                val fileName = "img_${UUID.randomUUID()}.jpg"
                val dest = File(assetsDir, fileName)
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    } ?: return@withContext null
                    val bmp = BitmapFactory.decodeFile(dest.absolutePath) ?: return@withContext null
                    fileName to bmp
                }.getOrNull()
            }
            if (loaded != null) {
                val (fileName, bmp) = loaded
                val ratio = (bmp.height.toFloat() / bmp.width.coerceAtLeast(1)).coerceIn(0.4f, 1.8f)
                val w = 320f
                val h = w * ratio
                val embed = VlmEmbed.ImageEmbed(
                    id = UUID.randomUUID().toString(),
                    assetFile = fileName,
                    x = (_uiState.value.page.width - w) / 2f,
                    y = 220f,
                    width = w,
                    height = h,
                    layerId = _uiState.value.activeLayerId
                )
                updateCurrentPage(recordUndo = true) { it.copy(embeds = it.embeds + embed) }
                _uiState.update { it.copy(loadedBitmaps = it.loadedBitmaps + (fileName to bmp), statusMessage = "Image inserted") }
                saveNote()
            }
        }
    }

    fun moveImageEmbed(id: String, dx: Float, dy: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { e ->
                if (e is VlmEmbed.ImageEmbed && e.id == id) {
                    e.copy(
                        x = (e.x + dx).coerceIn(10f, pg.width - e.width - 10f),
                        y = (e.y + dy).coerceIn(10f, pg.height - e.height - 10f)
                    )
                } else e
            })
        }
    }

    fun removeImageEmbed(id: String) {
        updateCurrentPage(recordUndo = true) { pg -> pg.copy(embeds = pg.embeds.filterNot { it.id == id }) }
    }

    fun openCropImage(id: String) {
        _uiState.update { it.copy(cropTargetImageId = id) }
    }

    fun closeCropImage() {
        _uiState.update { it.copy(cropTargetImageId = null) }
    }

    fun applyImageCrop(
        id: String,
        cropL: Float,
        cropT: Float,
        cropR: Float,
        cropB: Float,
        rotDeg: Float,
        scaleFactor: Float = 1f
    ) {
        updateCurrentPage(recordUndo = true) { pg ->
            pg.copy(embeds = pg.embeds.map { e ->
                if (e is VlmEmbed.ImageEmbed && e.id == id) {
                    val sf = scaleFactor.coerceIn(0.30f, 2.60f)
                    val newW = (e.width * sf).coerceIn(64f, pg.width * 0.94f)
                    val newH = (e.height * sf).coerceIn(48f, pg.height * 0.90f)
                    e.copy(
                        width = newW,
                        height = newH,
                        cropLeft = cropL.coerceIn(0f, 0.9f),
                        cropTop = cropT.coerceIn(0f, 0.9f),
                        cropRight = cropR.coerceIn(0.1f, 1f),
                        cropBottom = cropB.coerceIn(0.1f, 1f),
                        rotationDeg = rotDeg % 360f
                    )
                } else e
            })
        }
        _uiState.update { it.copy(cropTargetImageId = null, statusMessage = "Image updated") }
        saveNote()
    }

    // ---- In-App Browser, Note+Note Split View & Swap Panes ----
    fun setBrowserMode(mode: BrowserPresentationMode) {
        _uiState.update { it.copy(browserMode = mode) }
    }

    fun toggleSplitSwap() {
        _uiState.update { it.copy(isSplitSwapped = !it.isSplitSwapped) }
    }

    fun openSplitNote(docId: String) {
        if (docId == _uiState.value.documentId) return
        viewModelScope.launch {
            val docEntity = repository.getDocumentById(docId)
            val wsDir = repository.getWorkspaceDir(docId)
            val vlmFile = docEntity?.vlmPath?.let { File(it) } ?: repository.getVlmFile(docId)
            val loaded = withContext(Dispatchers.IO) {
                val manifest = if (vlmFile.exists()) VlmPackageManager.unpackToWorkspace(vlmFile, wsDir) else null
                val order = manifest?.pageOrder?.ifEmpty { listOf("page_001.json") } ?: listOf("page_001.json")
                val pages = order.map { name -> VlmPackageManager.readPageFromWorkspace(wsDir, name, PageTemplate.RULED) }
                val bitmaps = mutableMapOf<String, Bitmap>()
                pages.forEach { pg -> bitmaps.putAll(loadBitmapsForPage(wsDir, pg)) }
                Triple(docEntity?.title ?: manifest?.title ?: "Note", pages, bitmaps)
            }
            _uiState.update {
                it.copy(
                    browserMode = BrowserPresentationMode.SPLIT_NOTE,
                    secondaryNoteId = docId,
                    secondaryNoteTitle = loaded.first,
                    secondaryNotePages = loaded.second,
                    secondaryNoteBitmaps = loaded.third
                )
            }
        }
    }

    fun closeSplitPane() {
        _uiState.update {
            it.copy(
                browserMode = BrowserPresentationMode.HIDDEN,
                secondaryNoteId = null,
                secondaryNotePages = emptyList(),
                secondaryNoteBitmaps = emptyMap()
            )
        }
    }

    fun openBrowserUrl(url: String, mode: BrowserPresentationMode = BrowserPresentationMode.FLOATING) {
        _uiState.update { it.copy(browserUrl = url, browserMode = mode) }
    }

    fun setBrowserSplitRatio(ratio: Float) {
        _uiState.update { it.copy(browserSplitRatio = ratio.coerceIn(0.28f, 0.74f)) }
    }

    fun insertWebClip(title: String, url: String) {
        val pg = _uiState.value.page
        val existingClips = pg.embeds.count { it is VlmEmbed.WebClip }
        val clip = VlmEmbed.WebClip(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "Web Link" },
            url = url,
            x = (pg.width * 0.14f + (existingClips % 4) * 26f).coerceIn(20f, pg.width - 360f),
            y = (180f + (existingClips % 5) * 90f).coerceIn(20f, pg.height - 120f),
            width = 360f
        )
        updateCurrentPage(recordUndo = true) { it.copy(embeds = it.embeds + clip) }
        _uiState.update { it.copy(statusMessage = "Web clip added to page") }
        saveNote()
    }

    fun moveWebClip(id: String, dx: Float, dy: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { e ->
                if (e is VlmEmbed.WebClip && e.id == id) {
                    e.copy(
                        x = (e.x + dx).coerceIn(10f, (pg.width - e.width - 10f).coerceAtLeast(10f)),
                        y = (e.y + dy).coerceIn(10f, pg.height - 80f)
                    )
                } else e
            })
        }
    }

    fun removeWebClip(id: String) {
        updateCurrentPage(recordUndo = true) { pg -> pg.copy(embeds = pg.embeds.filterNot { it.id == id }) }
        saveNote()
    }

    // ---- Persistent Inline Audio Card Positioning, Resizing & Removal ----
    fun moveAudioEmbed(id: String, dx: Float, dy: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { e ->
                if (e is VlmEmbed.AudioWaveform && e.id == id) {
                    e.copy(
                        x = (e.x + dx).coerceIn(12f, (pg.width - e.width - 12f).coerceAtLeast(12f)),
                        y = (e.y + dy).coerceIn(12f, (pg.height - 96f).coerceAtLeast(12f))
                    )
                } else e
            })
        }
    }

    fun resizeAudioEmbed(id: String, dxPage: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { e ->
                if (e is VlmEmbed.AudioWaveform && e.id == id) {
                    val maxW = (pg.width - e.x - 12f).coerceAtLeast(220f)
                    e.copy(width = (e.width + dxPage).coerceIn(200f, min(maxW, 680f)))
                } else e
            })
        }
    }

    fun deleteAudioById(id: String, pageIndex: Int) {
        if (_uiState.value.playingAudioId == id) stopPlaybackInternal()
        _uiState.update { state ->
            val list = state.pages.toMutableList()
            if (pageIndex in list.indices) {
                val pg = list[pageIndex]
                list[pageIndex] = pg.copy(embeds = pg.embeds.filterNot { it.id == id })
            }
            state.copy(pages = list, statusMessage = "Recording deleted")
        }
        saveNote()
    }

    fun jumpToRecording(audioId: String) {
        val pageIdx = _uiState.value.pages.indexOfFirst { pg ->
            pg.embeds.any { it.id == audioId }
        }
        if (pageIdx >= 0) {
            switchPage(pageIdx)
            selectSingleEmbed(audioId)
        }
    }

    fun removeAudioEmbed(id: String) {
        if (_uiState.value.playingAudioId == id) stopPlaybackInternal()
        updateCurrentPage(recordUndo = true) { pg -> pg.copy(embeds = pg.embeds.filterNot { it.id == id }) }
        _uiState.update { it.copy(statusMessage = "Voice note removed") }
        saveNote()
    }

    // ---- 3D GLB Models (kept cleanly bounded inside page!) ----
    fun insertBundledGlb(preset: BundledGlbPreset) {
        val wsDir = workspaceDir ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                val dest = File(assetsDir, "${UUID.randomUUID().toString().take(8)}_${preset.fileName}")
                GlbMeshLoader.writeBundledGlb(preset, dest)
                val mesh = GlbMeshLoader.loadMesh(dest)
                val embed = VlmEmbed.Model3dGlb(
                    id = UUID.randomUUID().toString(),
                    assetFile = dest.name,
                    label = preset.displayLabel,
                    x = 120f,
                    y = 240f,
                    width = 240f,
                    height = 196f,
                    yaw = 24f,
                    pitch = -16f,
                    zoom = 1f
                )
                embed to mesh
            }
            updateCurrentPage(recordUndo = true) { it.copy(embeds = it.embeds + result.first) }
            _uiState.update { it.copy(loadedGlbMeshes = it.loadedGlbMeshes + (result.first.id to result.second)) }
            saveNote()
        }
    }

    fun importCustomGlb(context: Context, uri: Uri, displayName: String) {
        val wsDir = workspaceDir ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "model.glb" }
                val dest = File(assetsDir, "${UUID.randomUUID().toString().take(8)}_$safeName")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                } ?: return@withContext null
                val mesh = GlbMeshLoader.loadMesh(dest)
                val embed = VlmEmbed.Model3dGlb(
                    id = UUID.randomUUID().toString(),
                    assetFile = dest.name,
                    label = displayName.removeSuffix(".glb"),
                    x = 140f,
                    y = 240f,
                    width = 240f,
                    height = 196f,
                    yaw = 24f,
                    pitch = -16f,
                    zoom = 1f
                )
                embed to mesh
            }
            if (result != null) {
                updateCurrentPage(recordUndo = true) { it.copy(embeds = it.embeds + result.first) }
                _uiState.update { it.copy(loadedGlbMeshes = it.loadedGlbMeshes + (result.first.id to result.second)) }
                saveNote()
            }
        }
    }

    fun moveGlbEmbed(embedId: String, dxPage: Float, dyPage: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { embed ->
                if (embed is VlmEmbed.Model3dGlb && embed.id == embedId) {
                    embed.copy(
                        x = (embed.x + dxPage).coerceIn(16f, (pg.width - embed.width - 16f).coerceAtLeast(16f)),
                        y = (embed.y + dyPage).coerceIn(16f, (pg.height - embed.height - 16f).coerceAtLeast(16f))
                    )
                } else embed
            })
        }
    }

    fun openGlbInspect(embed: VlmEmbed.Model3dGlb) = _uiState.update { it.copy(selectedGlbEmbed = embed) }
    fun closeGlbInspect() = _uiState.update { it.copy(selectedGlbEmbed = null) }

    fun updateGlbTransform(embedId: String, yaw: Float, pitch: Float, zoom: Float) {
        var nextSelected = _uiState.value.selectedGlbEmbed
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { embed ->
                if (embed is VlmEmbed.Model3dGlb && embed.id == embedId) {
                    val next = embed.copy(yaw = yaw, pitch = pitch.coerceIn(-80f, 80f), zoom = zoom.coerceIn(0.6f, 2.2f))
                    if (nextSelected?.id == embedId) nextSelected = next
                    next
                } else embed
            })
        }
        _uiState.update { it.copy(selectedGlbEmbed = nextSelected) }
    }

    fun removeGlbEmbed(embedId: String) {
        updateCurrentPage(recordUndo = true) { pg -> pg.copy(embeds = pg.embeds.filterNot { it.id == embedId }) }
        _uiState.update { it.copy(selectedGlbEmbed = if (it.selectedGlbEmbed?.id == embedId) null else it.selectedGlbEmbed) }
        saveNote()
    }

    fun resizeGlbEmbed(embedId: String, dxPage: Float, dyPage: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { embed ->
                if (embed is VlmEmbed.Model3dGlb && embed.id == embedId) {
                    embed.copy(
                        width = (embed.width + dxPage).coerceIn(140f, 640f),
                        height = (embed.height + dyPage).coerceIn(120f, 560f)
                    )
                } else embed
            })
        }
    }

    // ---- Video Embeds (structured import, drag, resize, playback, delete) ----
    fun resolveVideoFile(assetFile: String): File? {
        val ws = workspaceDir ?: return null
        val file = File(ws, "assets/$assetFile")
        return if (file.exists()) file else null
    }

    fun importVideoEmbed(context: Context, uri: Uri, displayName: String, pageX: Float? = null, pageY: Float? = null) {
        val ws = workspaceDir ?: return
        viewModelScope.launch {
            runCatching {
                val safeName = "video_${UUID.randomUUID().toString().take(8)}.mp4"
                val dest = File(ws, "assets/$safeName")
                dest.parentFile?.mkdirs()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Cannot open video stream")
                }
                val durationMs = withContext(Dispatchers.IO) {
                    runCatching {
                        val retriever = android.media.MediaMetadataRetriever()
                        retriever.setDataSource(dest.absolutePath)
                        val dur = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        retriever.release()
                        dur
                    }.getOrDefault(0L)
                }
                val pg = _uiState.value.page
                val embed = VlmEmbed.VideoEmbed(
                    id = UUID.randomUUID().toString(),
                    assetFile = safeName,
                    title = displayName.substringBeforeLast('.').ifBlank { "Video Clip" },
                    durationMs = durationMs,
                    x = (pageX ?: (pg.width * 0.25f)).coerceIn(24f, (pg.width - 380f).coerceAtLeast(24f)),
                    y = (pageY ?: (pg.height * 0.28f)).coerceIn(24f, (pg.height - 240f).coerceAtLeast(24f)),
                    width = 380f,
                    height = 240f
                )
                updateCurrentPage(recordUndo = true) { it.copy(embeds = it.embeds + embed) }
                _uiState.update { it.copy(statusMessage = "Video added — drag or resize freely") }
                saveNote()
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "Could not import video: ${err.message}") }
            }
        }
    }

    fun moveVideoEmbed(embedId: String, dxPage: Float, dyPage: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            val maxX = if (pg.canvasMode == VlmCanvasMode.INFINITE) Float.MAX_VALUE else (pg.width - 120f).coerceAtLeast(16f)
            val maxY = if (pg.canvasMode == VlmCanvasMode.INFINITE) Float.MAX_VALUE else (pg.height - 100f).coerceAtLeast(16f)
            pg.copy(embeds = pg.embeds.map { embed ->
                if (embed is VlmEmbed.VideoEmbed && embed.id == embedId) {
                    embed.copy(
                        x = if (pg.canvasMode == VlmCanvasMode.INFINITE) embed.x + dxPage else (embed.x + dxPage).coerceIn(16f, maxX),
                        y = if (pg.canvasMode == VlmCanvasMode.INFINITE) embed.y + dyPage else (embed.y + dyPage).coerceIn(16f, maxY)
                    )
                } else embed
            })
        }
    }

    fun resizeVideoEmbed(embedId: String, dxPage: Float, dyPage: Float) {
        updateCurrentPage(recordUndo = false) { pg ->
            pg.copy(embeds = pg.embeds.map { embed ->
                if (embed is VlmEmbed.VideoEmbed && embed.id == embedId) {
                    embed.copy(
                        width = (embed.width + dxPage).coerceIn(180f, 820f),
                        height = (embed.height + dyPage).coerceIn(120f, 560f)
                    )
                } else embed
            })
        }
    }

    fun removeVideoEmbed(embedId: String) {
        updateCurrentPage(recordUndo = true) { pg -> pg.copy(embeds = pg.embeds.filterNot { it.id == embedId }) }
        saveNote()
    }

    // ---- Place Recording from Library Record Section onto Note ----
    fun placeLibraryVoiceOnNote(sourceFile: File, title: String, durationMs: Long, pageX: Float? = null, pageY: Float? = null) {
        val ws = workspaceDir ?: return
        viewModelScope.launch {
            runCatching {
                val safeName = "voice_lib_${UUID.randomUUID().toString().take(8)}.${sourceFile.extension.ifBlank { "m4a" }}"
                val dest = File(ws, "assets/$safeName")
                dest.parentFile?.mkdirs()
                withContext(Dispatchers.IO) {
                    sourceFile.copyTo(dest, overwrite = true)
                }
                val peaks = List(36) { idx ->
                    (0.22f + 0.58f * kotlin.math.abs(kotlin.math.sin(idx * 0.62)).toFloat()).coerceIn(0.15f, 0.95f)
                }
                val pg = _uiState.value.page
                val embed = VlmEmbed.AudioWaveform(
                    id = UUID.randomUUID().toString(),
                    assetFile = safeName,
                    durationMs = durationMs.coerceAtLeast(1000L),
                    waveformPeaks = peaks,
                    createdAt = System.currentTimeMillis(),
                    x = (pageX ?: 80f).coerceIn(24f, (pg.width - 360f).coerceAtLeast(24f)),
                    y = (pageY ?: 120f).coerceIn(24f, (pg.height - 110f).coerceAtLeast(24f)),
                    width = 360f,
                    title = title.ifBlank { "Voice Note" }
                )
                updateCurrentPage(recordUndo = true) { it.copy(embeds = it.embeds + embed) }
                _uiState.update { it.copy(statusMessage = "Placed \"$title\" on note — drag & resize") }
                saveNote()
            }.onFailure { err ->
                _uiState.update { it.copy(statusMessage = "Could not place recording: ${err.message}") }
            }
        }
    }

    // ---- Infinite Canvas, Pixel-by-Pixel Dimensions & Landscape ↔ Portrait Conversion ----
    fun setCanvasMode(mode: VlmCanvasMode) {
        updateCurrentPage(recordUndo = true) { it.copy(canvasMode = mode) }
        _uiState.update {
            it.copy(statusMessage = if (mode == VlmCanvasMode.INFINITE) "Infinite Canvas enabled" else "Paged Canvas enabled")
        }
        saveNote()
    }

    fun setPageDimensionsPx(widthPx: Float, heightPx: Float) {
        val safeW = widthPx.coerceIn(320f, 6000f)
        val safeH = heightPx.coerceIn(320f, 8000f)
        updateCurrentPage(recordUndo = true) { it.copy(width = safeW, height = safeH) }
        _uiState.update { it.copy(statusMessage = "Page resized to ${safeW.toInt()}×${safeH.toInt()} px") }
        saveNote()
    }

    fun flipPageOrientation() {
        val pg = _uiState.value.page
        val newW = pg.height
        val newH = pg.width
        val sx = if (pg.width > 0f) newW / pg.width else 1f
        val sy = if (pg.height > 0f) newH / pg.height else 1f
        val scale = minOf(sx, sy).coerceIn(0.45f, 1.85f)
        val cxOld = pg.width * 0.5f
        val cyOld = pg.height * 0.5f
        val cxNew = newW * 0.5f
        val cyNew = newH * 0.5f
        updateCurrentPage(recordUndo = true) { page ->
            page.copy(
                width = newW,
                height = newH,
                strokes = page.strokes.map { s ->
                    s.copy(points = s.points.map { p ->
                        p.copy(
                            x = cxNew + (p.x - cxOld) * scale,
                            y = cyNew + (p.y - cyOld) * scale
                        )
                    })
                },
                textBoxes = page.textBoxes.map { tb ->
                    tb.copy(
                        x = cxNew + (tb.x - cxOld) * scale,
                        y = cyNew + (tb.y - cyOld) * scale
                    )
                },
                tapeMasks = page.tapeMasks.map { m ->
                    m.copy(
                        x = cxNew + (m.x - cxOld) * scale,
                        y = cyNew + (m.y - cyOld) * scale,
                        width = m.width * scale,
                        height = m.height * scale
                    )
                },
                embeds = page.embeds.map { e ->
                    when (e) {
                        is VlmEmbed.AudioWaveform -> e.copy(x = cxNew + (e.x - cxOld) * scale, y = cyNew + (e.y - cyOld) * scale)
                        is VlmEmbed.WebClip -> e.copy(x = cxNew + (e.x - cxOld) * scale, y = cyNew + (e.y - cyOld) * scale)
                        is VlmEmbed.ImageEmbed -> e.copy(x = cxNew + (e.x - cxOld) * scale, y = cyNew + (e.y - cyOld) * scale, width = e.width * scale, height = e.height * scale)
                        is VlmEmbed.Model3dGlb -> e.copy(x = cxNew + (e.x - cxOld) * scale, y = cyNew + (e.y - cyOld) * scale, width = e.width * scale, height = e.height * scale)
                        is VlmEmbed.VideoEmbed -> e.copy(x = cxNew + (e.x - cxOld) * scale, y = cyNew + (e.y - cyOld) * scale, width = e.width * scale, height = e.height * scale)
                        is VlmEmbed.Unknown -> e
                    }
                }
            )
        }
        val label = if (newW > newH) "Landscape" else "Portrait"
        _uiState.update { it.copy(statusMessage = "Converted to $label (${newW.toInt()}×${newH.toInt()} px)") }
        saveNote()
    }

    // ---- Voice Recording (High-Frequency 33ms Smooth Sampling + Coordinate Pinning!) ----
    fun startRecording(context: Context) = startRecordingAt(context, null, null)

    fun startRecordingAt(context: Context, pageX: Float?, pageY: Float?) {
        if (_uiState.value.isRecording) return
        val wsDir = workspaceDir ?: return
        pendingRecordingPos = if (pageX != null && pageY != null) pageX to pageY else null
        runCatching {
            val assetsDir = File(wsDir, "assets").apply { mkdirs() }
            val embedId = UUID.randomUUID().toString()
            val outFile = File(assetsDir, "voice_${embedId.take(8)}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(128000)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            recordingFile = outFile
            recordingStartMs = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    isRecording = true,
                    recordingEmbedId = embedId,
                    recordingElapsedMs = 0L,
                    liveAmplitude = 0.08f,
                    liveWaveformPeaks = List(36) { 0.08f }
                )
            }
            var smoothed = 0.08f
            var tick = 0
            recordingTickerJob = viewModelScope.launch {
                while (_uiState.value.isRecording) {
                    val raw = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val target = (raw / 15_000f).coerceIn(0.08f, 1f)
                    // Smooth EMA envelope so waveforms flow fluidly instead of snapping.
                    smoothed = smoothed * 0.58f + target * 0.42f
                    val elapsed = System.currentTimeMillis() - recordingStartMs
                    tick++
                    _uiState.update { state ->
                        val nextPeaks = if (tick % 2 == 0) {
                            (state.liveWaveformPeaks.drop(1) + smoothed)
                        } else state.liveWaveformPeaks
                        state.copy(recordingElapsedMs = elapsed, liveAmplitude = smoothed, liveWaveformPeaks = nextPeaks)
                    }
                    delay(33L) // ~30 Hz envelope feed -> silky 60 FPS animated Compose ribbon
                }
            }
        }.onFailure {
            _uiState.update { it.copy(statusMessage = "Unable to start microphone") }
        }
    }

    fun stopRecording() {
        stopRecordingInternal(commitEmbed = true)
    }

    private fun stopRecordingInternal(commitEmbed: Boolean) {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        val rec = mediaRecorder
        mediaRecorder = null
        val outFile = recordingFile
        recordingFile = null
        val embedId = _uiState.value.recordingEmbedId
        val duration = _uiState.value.recordingElapsedMs
        val peaks = _uiState.value.liveWaveformPeaks

        val stoppedOk = rec?.let {
            val ok = runCatching { it.stop(); true }.getOrDefault(false)
            runCatching { it.reset(); it.release() }
            ok
        } ?: false

        _uiState.update { it.copy(isRecording = false, recordingEmbedId = null, recordingElapsedMs = 0L) }
        val pinPos = pendingRecordingPos
        pendingRecordingPos = null
        if (commitEmbed && stoppedOk && outFile != null && outFile.exists() && embedId != null && duration > 400L) {
            val pg = _uiState.value.page
            val existingCount = pg.embeds.count { it is VlmEmbed.AudioWaveform }
            val defaultW = 360f
            val placeX = (pinPos?.first ?: 64f).coerceIn(12f, (pg.width - defaultW - 12f).coerceAtLeast(12f))
            val placeY = (pinPos?.second ?: (90f + existingCount * 116f)).coerceIn(24f, (pg.height - 130f).coerceAtLeast(24f))
            val embed = VlmEmbed.AudioWaveform(
                id = embedId,
                assetFile = outFile.name,
                durationMs = duration,
                waveformPeaks = peaks,
                createdAt = System.currentTimeMillis(),
                x = placeX,
                y = placeY,
                width = defaultW,
                title = "Voice Note ${existingCount + 1}"
            )
            updateCurrentPage(recordUndo = false) { it.copy(embeds = it.embeds + embed) }
            _uiState.update { it.copy(statusMessage = "Voice note pinned to canvas") }
            saveNote()
        }
    }

    fun playOrPauseAudio(embed: VlmEmbed.AudioWaveform, seekToMs: Long? = null) {
        val wsDir = workspaceDir ?: return
        if (_uiState.value.playingAudioId == embed.id && seekToMs == null) {
            stopPlaybackInternal()
            return
        }
        stopPlaybackInternal()
        val file = File(File(wsDir, "assets"), embed.assetFile)
        if (!file.exists()) return
        runCatching {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                if (seekToMs != null && seekToMs > 0L) seekTo(seekToMs.toInt())
                start()
                setOnCompletionListener { stopPlaybackInternal() }
            }
            mediaPlayer = player
            _uiState.update { it.copy(playingAudioId = embed.id, playbackPositionMs = seekToMs ?: 0L) }
            playbackTickerJob = viewModelScope.launch {
                while (_uiState.value.playingAudioId == embed.id) {
                    val pos = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                    _uiState.update { it.copy(playbackPositionMs = pos) }
                    delay(40L)
                }
            }
        }
    }

    private fun stopPlaybackInternal() {
        playbackTickerJob?.cancel()
        playbackTickerJob = null
        mediaPlayer?.let {
            runCatching { it.stop() }
            runCatching { it.reset(); it.release() }
        }
        mediaPlayer = null
        _uiState.update { it.copy(playingAudioId = null, playbackPositionMs = 0L) }
    }

    // ---- Save All Pages into .vlm ----
    fun saveNote(onSaved: (() -> Unit)? = null) {
        val current = _uiState.value
        val docId = current.documentId
        val wsDir = workspaceDir
        if (docId.isEmpty() || wsDir == null) {
            onSaved?.invoke()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val now = System.currentTimeMillis()
            val vlmFile = repository.getVlmFile(docId)
            val thumbCacheFile = repository.getThumbnailCacheFile(docId)
            val pageNames = current.pages.indices.map { idx -> "page_%03d.json".format(idx + 1) }
            val manifest = (current.manifest ?: VlmManifest(
                id = docId,
                title = current.title,
                createdAt = now,
                lastModified = now,
                folderId = current.folderId,
                accentColorHex = current.accentColorHex
            )).copy(
                schemaVersion = 3,
                title = current.title,
                lastModified = now,
                pageOrder = pageNames
            )

            withContext(Dispatchers.IO) {
                // Persist every page before packing
                current.pages.forEachIndexed { idx, pg ->
                    VlmPackageManager.writePageToWorkspace(wsDir, pageNames[idx], pg)
                }
                VlmPackageManager.packFromWorkspace(
                    workspaceDir = wsDir,
                    destVlmFile = vlmFile,
                    manifest = manifest,
                    pageOneSnapshot = current.pages.first()
                )
                val wsThumb = File(wsDir, "thumbnail.png")
                if (wsThumb.exists()) wsThumb.copyTo(thumbCacheFile, overwrite = true)
            }

            repository.updateDocumentAfterSave(
                docId = docId,
                title = current.title,
                pageCount = pageNames.size.coerceAtLeast(1),
                thumbnailPath = thumbCacheFile.absolutePath,
                vlmPath = vlmFile.absolutePath,
                lastModified = now
            )

            _uiState.update { it.copy(manifest = manifest, isSaving = false) }
            onSaved?.invoke()
        }
    }

    suspend fun saveAndGetVlmFile(): File? {
        val current = _uiState.value
        val docId = current.documentId
        val wsDir = workspaceDir ?: return null
        if (docId.isEmpty()) return null
        val now = System.currentTimeMillis()
        val vlmFile = repository.getVlmFile(docId)
        val thumbCacheFile = repository.getThumbnailCacheFile(docId)
        val pageNames = current.pages.indices.map { idx -> "page_%03d.json".format(idx + 1) }
        val manifest = (current.manifest ?: VlmManifest(
            id = docId,
            title = current.title,
            createdAt = now,
            lastModified = now,
            folderId = current.folderId,
            accentColorHex = current.accentColorHex
        )).copy(schemaVersion = 3, title = current.title, lastModified = now, pageOrder = pageNames)

        withContext(Dispatchers.IO) {
            current.pages.forEachIndexed { idx, pg ->
                VlmPackageManager.writePageToWorkspace(wsDir, pageNames[idx], pg)
            }
            VlmPackageManager.packFromWorkspace(
                workspaceDir = wsDir,
                destVlmFile = vlmFile,
                manifest = manifest,
                pageOneSnapshot = current.pages.first()
            )
            val wsThumb = File(wsDir, "thumbnail.png")
            if (wsThumb.exists()) wsThumb.copyTo(thumbCacheFile, overwrite = true)
        }
        repository.updateDocumentAfterSave(
            docId = docId,
            title = current.title,
            pageCount = pageNames.size.coerceAtLeast(1),
            thumbnailPath = thumbCacheFile.absolutePath,
            vlmPath = vlmFile.absolutePath,
            lastModified = now
        )
        return vlmFile
    }

    fun clearStatusMessage() = _uiState.update { it.copy(statusMessage = null) }

    private fun mapPressure(raw: Float, curve: PressureCurve): Float {
        val p = raw.coerceIn(0.25f, 1.45f)
        return when (curve) {
            PressureCurve.SOFT -> (p * 1.18f).coerceIn(0.4f, 1.45f)
            PressureCurve.BALANCED -> p
            PressureCurve.FIRM -> (p * 0.82f).coerceIn(0.3f, 1.25f)
        }
    }

    override fun onCleared() {
        stopRecordingInternal(commitEmbed = false)
        stopPlaybackInternal()
        super.onCleared()
    }

    companion object {
        fun factory(repository: LibraryRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(NoteEditorViewModel::class.java)) {
                        return NoteEditorViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
