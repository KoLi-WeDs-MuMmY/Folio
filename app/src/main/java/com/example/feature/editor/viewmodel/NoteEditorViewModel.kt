package com.example.feature.editor.viewmodel

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.database.PageTemplate
import com.example.core.settings.PressureCurve
import com.example.core.vlm.BundledGlbPreset
import com.example.core.vlm.GlbMeshData
import com.example.core.vlm.GlbMeshLoader
import com.example.core.vlm.VlmEmbed
import com.example.core.vlm.VlmManifest
import com.example.core.vlm.VlmPackageManager
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmStrokePoint
import com.example.core.vlm.VlmTapeMask
import com.example.feature.library.data.LibraryRepository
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
    TAPE("Smart Tape")
}

data class NoteEditorUiState(
    val documentId: String = "",
    val title: String = "Untitled Note",
    val folderId: String? = null,
    val accentColorHex: String = "#5B7E6C",
    val manifest: VlmManifest? = null,
    val page: VlmPageJson = VlmPageJson(),
    val activeTool: CanvasTool = CanvasTool.PEN,
    val penColorHex: String = "#1E2325",
    val penStyle: VlmPenStyle = VlmPenStyle.BALLPOINT,
    val strokeWidth: Float = 5f,
    val activeDraftPoints: List<VlmStrokePoint> = emptyList(),
    val tapeDraftRect: VlmTapeMask? = null,
    val isRecording: Boolean = false,
    val recordingEmbedId: String? = null,
    val recordingElapsedMs: Long = 0L,
    val liveWaveformPeaks: List<Float> = emptyList(),
    val playingAudioId: String? = null,
    val playbackPositionMs: Long = 0L,
    val loadedGlbMeshes: Map<String, GlbMeshData> = emptyMap(),
    val selectedGlbEmbed: VlmEmbed.Model3dGlb? = null,
    val isToolbarCollapsed: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: String? = null
)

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

    private var tapeDragOrigin: Pair<Float, Float>? = null

    fun openDocument(docId: String, fallbackTemplate: PageTemplate = PageTemplate.RULED) {
        stopRecordingInternal(commitEmbed = false)
        stopPlaybackInternal()

        viewModelScope.launch {
            val docEntity = repository.getDocumentById(docId)
            val wsDir = repository.getWorkspaceDir(docId)
            val vlmFile = docEntity?.vlmPath?.let { File(it) } ?: repository.getVlmFile(docId)

            val loaded = withContext(Dispatchers.IO) {
                val manifest = if (vlmFile.exists()) {
                    VlmPackageManager.unpackToWorkspace(vlmFile, wsDir)
                } else {
                    null
                } ?: VlmManifest(
                    id = docId,
                    title = docEntity?.title ?: "Untitled Note",
                    createdAt = docEntity?.createdAt ?: System.currentTimeMillis(),
                    lastModified = docEntity?.lastModified ?: System.currentTimeMillis(),
                    folderId = docEntity?.folderId,
                    accentColorHex = "#5B7E6C",
                    tags = docEntity?.tagsCsv?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
                )
                val page = VlmPackageManager.readPageOneFromWorkspace(wsDir, fallbackTemplate)
                val meshes = loadMeshesForPage(wsDir, page)
                Triple(manifest, page, meshes)
            }

            workspaceDir = wsDir
            _uiState.value = NoteEditorUiState(
                documentId = docId,
                title = docEntity?.title ?: loaded.first.title,
                folderId = docEntity?.folderId ?: loaded.first.folderId,
                accentColorHex = loaded.first.accentColorHex,
                manifest = loaded.first,
                page = loaded.second,
                loadedGlbMeshes = loaded.third
            )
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

    fun selectTool(tool: CanvasTool) {
        _uiState.update { it.copy(activeTool = tool) }
    }

    fun selectPenColor(hex: String) {
        _uiState.update {
            val nextTool = if (it.activeTool == CanvasTool.ERASER || it.activeTool == CanvasTool.TAPE) {
                CanvasTool.PEN
            } else {
                it.activeTool
            }
            it.copy(penColorHex = hex, activeTool = nextTool)
        }
    }

    fun setPenStyle(style: VlmPenStyle) {
        _uiState.update { state ->
            val nextTool = if (state.activeTool == CanvasTool.HIGHLIGHTER ||
                state.activeTool == CanvasTool.ERASER || state.activeTool == CanvasTool.TAPE
            ) CanvasTool.PEN else state.activeTool
            state.copy(penStyle = style, activeTool = nextTool)
        }
    }

    fun setStrokeWidth(width: Float) {
        _uiState.update { it.copy(strokeWidth = width.coerceIn(2f, 24f)) }
    }

    fun toggleToolbarCollapsed() {
        _uiState.update { it.copy(isToolbarCollapsed = !it.isToolbarCollapsed) }
    }

    fun updateTitle(newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                title = trimmed,
                manifest = state.manifest?.copy(title = trimmed)
            )
        }
    }

    fun setTemplate(template: PageTemplate) {
        _uiState.update { state ->
            state.copy(page = state.page.copy(template = template))
        }
    }

    /** B1: custom page size in page units; bumps schema to v2 (additive, v1 files still load). */
    fun setPageSize(width: Float, height: Float) {
        val w = width.coerceIn(200f, 6000f)
        val h = height.coerceIn(200f, 6000f)
        _uiState.update { state ->
            state.copy(
                page = state.page.copy(width = w, height = h),
                manifest = state.manifest?.copy(schemaVersion = 2)
            )
        }
    }

    fun setTemplateSpacing(spacing: Float) {
        val v = spacing.coerceIn(24f, 96f)
        _uiState.update { state ->
            state.copy(
                page = state.page.copy(templateSpacing = v),
                manifest = state.manifest?.copy(schemaVersion = 2)
            )
        }
    }

    /** Discard the in-progress draft without committing (used when a pinch interrupts a stroke). */
    fun cancelActiveStroke() {
        tapeDragOrigin = null
        _uiState.update { it.copy(activeDraftPoints = emptyList(), tapeDraftRect = null) }
    }

    fun beginStrokeOrAction(
        pageX: Float,
        pageY: Float,
        pressure: Float,
        pressureCurve: PressureCurve
    ) {
        val clampedX = pageX.coerceIn(0f, _uiState.value.page.width)
        val clampedY = pageY.coerceIn(0f, _uiState.value.page.height)
        when (_uiState.value.activeTool) {
            CanvasTool.PEN, CanvasTool.HIGHLIGHTER -> {
                val mappedPressure = mapPressure(pressure, pressureCurve)
                _uiState.update {
                    it.copy(activeDraftPoints = listOf(VlmStrokePoint(clampedX, clampedY, mappedPressure)))
                }
            }
            CanvasTool.TAPE -> {
                tapeDragOrigin = clampedX to clampedY
                _uiState.update {
                    it.copy(
                        tapeDraftRect = VlmTapeMask(
                            id = UUID.randomUUID().toString(),
                            x = clampedX,
                            y = clampedY,
                            width = 16f,
                            height = 16f
                        )
                    )
                }
            }
            CanvasTool.ERASER -> eraseNear(clampedX, clampedY)
        }
    }

    fun moveStrokeOrAction(
        pageX: Float,
        pageY: Float,
        pressure: Float,
        pressureCurve: PressureCurve
    ) {
        val clampedX = pageX.coerceIn(0f, _uiState.value.page.width)
        val clampedY = pageY.coerceIn(0f, _uiState.value.page.height)
        when (_uiState.value.activeTool) {
            CanvasTool.PEN, CanvasTool.HIGHLIGHTER -> {
                val mappedPressure = mapPressure(pressure, pressureCurve)
                _uiState.update { state ->
                    val last = state.activeDraftPoints.lastOrNull()
                    if (last != null && hypot(clampedX - last.x, clampedY - last.y) < 3f) {
                        state
                    } else {
                        state.copy(
                            activeDraftPoints = state.activeDraftPoints +
                                VlmStrokePoint(clampedX, clampedY, mappedPressure)
                        )
                    }
                }
            }
            CanvasTool.TAPE -> {
                val origin = tapeDragOrigin ?: return
                val minX = min(origin.first, clampedX)
                val minY = min(origin.second, clampedY)
                val w = max(24f, abs(clampedX - origin.first))
                val h = max(24f, abs(clampedY - origin.second))
                _uiState.update { state ->
                    state.copy(
                        tapeDraftRect = state.tapeDraftRect?.copy(
                            x = minX,
                            y = minY,
                            width = w,
                            height = h
                        )
                    )
                }
            }
            CanvasTool.ERASER -> eraseNear(clampedX, clampedY)
        }
    }

    fun endStrokeOrAction() {
        val current = _uiState.value
        when (current.activeTool) {
            CanvasTool.PEN, CanvasTool.HIGHLIGHTER -> {
                val pts = current.activeDraftPoints
                if (pts.size >= 2) {
                    val effectiveStyle = if (current.activeTool == CanvasTool.HIGHLIGHTER) {
                        VlmPenStyle.HIGHLIGHTER
                    } else {
                        current.penStyle
                    }
                    val isHighlighter = effectiveStyle == VlmPenStyle.HIGHLIGHTER
                    val stroke = VlmStroke(
                        id = UUID.randomUUID().toString(),
                        points = pts,
                        colorHex = current.penColorHex,
                        strokeWidth = if (isHighlighter) current.strokeWidth * 3.2f else current.strokeWidth,
                        isHighlighter = isHighlighter,
                        penStyle = effectiveStyle,
                        audioRefId = if (current.isRecording) current.recordingEmbedId else null,
                        audioOffsetMs = if (current.isRecording) current.recordingElapsedMs else null
                    )
                    _uiState.update {
                        it.copy(
                            page = it.page.copy(strokes = it.page.strokes + stroke),
                            activeDraftPoints = emptyList()
                        )
                    }
                } else {
                    _uiState.update { it.copy(activeDraftPoints = emptyList()) }
                }
            }
            CanvasTool.TAPE -> {
                val draft = current.tapeDraftRect
                tapeDragOrigin = null
                if (draft != null) {
                    val finalMask = draft.copy(
                        width = max(140f, draft.width),
                        height = max(48f, draft.height)
                    )
                    _uiState.update {
                        it.copy(
                            page = it.page.copy(tapeMasks = it.page.tapeMasks + finalMask),
                            tapeDraftRect = null
                        )
                    }
                }
            }
            CanvasTool.ERASER -> Unit
        }
    }

    private fun eraseNear(x: Float, y: Float) {
        val hitRadius = 26f
        _uiState.update { state ->
            val remainingStrokes = state.page.strokes.filterNot { stroke ->
                stroke.points.any { pt -> hypot(pt.x - x, pt.y - y) <= hitRadius }
            }
            val remainingTapes = state.page.tapeMasks.filterNot { mask ->
                x in mask.x..(mask.x + mask.width) && y in mask.y..(mask.y + mask.height)
            }
            state.copy(
                page = state.page.copy(
                    strokes = remainingStrokes,
                    tapeMasks = remainingTapes
                )
            )
        }
    }

    fun onCanvasTap(pageX: Float, pageY: Float) {
        val current = _uiState.value
        // 1. Check Smart Tape mask tap -> toggle reveal/hide
        val hitTape = current.page.tapeMasks.lastOrNull { mask ->
            pageX in mask.x..(mask.x + mask.width) && pageY in mask.y..(mask.y + mask.height)
        }
        if (hitTape != null) {
            toggleTapeRevealed(hitTape.id)
            return
        }

        // 2. Check Audio-Ink Sync stroke tap -> seek playback to stroke timestamp!
        val syncedStroke = current.page.strokes.lastOrNull { stroke ->
            stroke.audioRefId != null && stroke.points.any { pt -> hypot(pt.x - pageX, pt.y - pageY) <= 28f }
        }
        if (syncedStroke != null) {
            val embed = current.page.embeds
                .filterIsInstance<VlmEmbed.AudioWaveform>()
                .firstOrNull { it.id == syncedStroke.audioRefId }
            if (embed != null) {
                playOrPauseAudio(embed, startOffsetMs = syncedStroke.audioOffsetMs ?: 0L, forceSeek = true)
            }
        }
    }

    fun toggleTapeRevealed(tapeId: String) {
        _uiState.update { state ->
            val updated = state.page.tapeMasks.map { mask ->
                if (mask.id == tapeId) mask.copy(isRevealed = !mask.isRevealed) else mask
            }
            state.copy(page = state.page.copy(tapeMasks = updated))
        }
    }

    fun undoLast() {
        _uiState.update { state ->
            when {
                state.page.strokes.isNotEmpty() ->
                    state.copy(page = state.page.copy(strokes = state.page.strokes.dropLast(1)))
                state.page.tapeMasks.isNotEmpty() ->
                    state.copy(page = state.page.copy(tapeMasks = state.page.tapeMasks.dropLast(1)))
                else -> state
            }
        }
    }

    fun startRecording(context: Context) {
        if (_uiState.value.isRecording) return
        val wsDir = workspaceDir ?: return
        val assetsDir = File(wsDir, "assets").apply { mkdirs() }
        val embedId = UUID.randomUUID().toString()
        val audioFile = File(assetsDir, "voice_${embedId.take(8)}.m4a")

        val recorder = try {
            @Suppress("DEPRECATION")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(audioFile.absolutePath)
            mr.prepare()
            mr.start()
            mr
        } catch (ex: Exception) {
            audioFile.delete()
            _uiState.update {
                it.copy(statusMessage = "Microphone unavailable on this device (${ex.localizedMessage ?: "error"})")
            }
            return
        }

        mediaRecorder = recorder
        recordingFile = audioFile
        recordingStartMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                isRecording = true,
                recordingEmbedId = embedId,
                recordingElapsedMs = 0L,
                liveWaveformPeaks = listOf(0.2f),
                statusMessage = "Recording voice note · Write ink to audio-sync"
            )
        }

        recordingTickerJob?.cancel()
        recordingTickerJob = viewModelScope.launch {
            while (_uiState.value.isRecording) {
                delay(140L)
                val amp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (amp / 22_000f).coerceIn(0.14f, 1f)
                val elapsed = System.currentTimeMillis() - recordingStartMs
                _uiState.update { state ->
                    state.copy(
                        recordingElapsedMs = elapsed,
                        liveWaveformPeaks = (state.liveWaveformPeaks + normalized).takeLast(48)
                    )
                }
            }
        }
    }

    fun stopRecording() {
        stopRecordingInternal(commitEmbed = true)
    }

    private fun stopRecordingInternal(commitEmbed: Boolean) {
        recordingTickerJob?.cancel()
        recordingTickerJob = null

        val recorder = mediaRecorder
        mediaRecorder = null
        if (recorder != null) {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }

        val current = _uiState.value
        val file = recordingFile
        recordingFile = null

        if (commitEmbed && current.isRecording && file != null && file.exists()) {
            val embedId = current.recordingEmbedId ?: UUID.randomUUID().toString()
            val peaks = current.liveWaveformPeaks.ifEmpty { listOf(0.3f, 0.5f, 0.4f) }
            val duration = max(500L, current.recordingElapsedMs)
            val embed = VlmEmbed.AudioWaveform(
                id = embedId,
                assetFile = file.name,
                durationMs = duration,
                waveformPeaks = peaks,
                createdAt = System.currentTimeMillis()
            )
            _uiState.update { state ->
                state.copy(
                    isRecording = false,
                    recordingEmbedId = null,
                    recordingElapsedMs = 0L,
                    liveWaveformPeaks = emptyList(),
                    page = state.page.copy(embeds = state.page.embeds + embed),
                    statusMessage = "Voice note saved into .vlm assets"
                )
            }
            saveNote()
        } else {
            _uiState.update {
                it.copy(
                    isRecording = false,
                    recordingEmbedId = null,
                    recordingElapsedMs = 0L,
                    liveWaveformPeaks = emptyList()
                )
            }
        }
    }

    fun playOrPauseAudio(
        embed: VlmEmbed.AudioWaveform,
        startOffsetMs: Long = 0L,
        forceSeek: Boolean = false
    ) {
        val currentPlaying = _uiState.value.playingAudioId
        if (currentPlaying == embed.id && !forceSeek) {
            stopPlaybackInternal()
            return
        }

        stopPlaybackInternal()
        val wsDir = workspaceDir ?: return
        val audioFile = File(File(wsDir, "assets"), embed.assetFile)
        if (!audioFile.exists()) {
            _uiState.update { it.copy(statusMessage = "Audio file missing in package") }
            return
        }

        try {
            val mp = MediaPlayer().apply {
                setDataSource(audioFile.absolutePath)
                prepare()
                if (startOffsetMs > 0L) {
                    seekTo(startOffsetMs.toInt().coerceIn(0, duration))
                }
                setOnCompletionListener {
                    stopPlaybackInternal()
                }
                start()
            }
            mediaPlayer = mp
            _uiState.update {
                it.copy(
                    playingAudioId = embed.id,
                    playbackPositionMs = startOffsetMs
                )
            }
            playbackTickerJob = viewModelScope.launch {
                while (_uiState.value.playingAudioId == embed.id) {
                    val pos = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                    _uiState.update { it.copy(playbackPositionMs = pos) }
                    delay(120L)
                }
            }
        } catch (ex: Exception) {
            stopPlaybackInternal()
            _uiState.update { it.copy(statusMessage = "Unable to play audio clip") }
        }
    }

    private fun stopPlaybackInternal() {
        playbackTickerJob?.cancel()
        playbackTickerJob = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        _uiState.update { it.copy(playingAudioId = null, playbackPositionMs = 0L) }
    }

    fun insertBundledGlb(preset: BundledGlbPreset) {
        val wsDir = workspaceDir ?: return
        viewModelScope.launch {
            val (embed, mesh) = withContext(Dispatchers.IO) {
                val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                val embedId = UUID.randomUUID().toString()
                val fileName = "${embedId.take(6)}_${preset.fileName}"
                val glbFile = File(assetsDir, fileName)
                GlbMeshLoader.writeBundledGlb(preset, glbFile)
                val meshData = GlbMeshLoader.loadMesh(glbFile)
                val modelEmbed = VlmEmbed.Model3dGlb(
                    id = embedId,
                    assetFile = fileName,
                    label = preset.displayLabel,
                    x = 220f,
                    y = 320f,
                    width = 360f,
                    height = 280f,
                    yaw = 26f,
                    pitch = -18f,
                    zoom = 1f
                )
                modelEmbed to meshData
            }
            _uiState.update { state ->
                state.copy(
                    page = state.page.copy(embeds = state.page.embeds + embed),
                    loadedGlbMeshes = state.loadedGlbMeshes + (embed.id to mesh),
                    statusMessage = "Embedded ${preset.displayLabel} (.glb)"
                )
            }
            saveNote()
        }
    }

    fun importCustomGlb(context: Context, uri: Uri, displayName: String) {
        val wsDir = workspaceDir ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val assetsDir = File(wsDir, "assets").apply { mkdirs() }
                val embedId = UUID.randomUUID().toString()
                val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "custom_model.glb" }
                val destName = "${embedId.take(6)}_$safeName"
                val destFile = File(assetsDir, destName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                        output.flush()
                    }
                } ?: return@withContext null

                val parsed = GlbMeshLoader.parseGlbBytes(destFile.readBytes())
                if (parsed == null) {
                    destFile.delete()
                    return@withContext null
                }
                val embed = VlmEmbed.Model3dGlb(
                    id = embedId,
                    assetFile = destName,
                    label = displayName.substringBeforeLast('.').ifBlank { "3D Model" },
                    x = 220f,
                    y = 340f,
                    width = 360f,
                    height = 280f,
                    yaw = 25f,
                    pitch = -16f,
                    zoom = 1f
                )
                embed to parsed
            }
            if (result != null) {
                _uiState.update { state ->
                    state.copy(
                        page = state.page.copy(embeds = state.page.embeds + result.first),
                        loadedGlbMeshes = state.loadedGlbMeshes + (result.first.id to result.second),
                        statusMessage = "Imported ${result.first.label}"
                    )
                }
                saveNote()
            } else {
                _uiState.update { it.copy(statusMessage = "Invalid binary .glb file") }
            }
        }
    }

    fun moveGlbEmbed(embedId: String, dxPage: Float, dyPage: Float) {
        _uiState.update { state ->
            val updated = state.page.embeds.map { embed ->
                if (embed is VlmEmbed.Model3dGlb && embed.id == embedId) {
                    embed.copy(
                        x = (embed.x + dxPage).coerceIn(20f, state.page.width - embed.width - 20f),
                        y = (embed.y + dyPage).coerceIn(20f, state.page.height - embed.height - 20f)
                    )
                } else {
                    embed
                }
            }
            state.copy(page = state.page.copy(embeds = updated))
        }
    }

    fun openGlbInspect(embed: VlmEmbed.Model3dGlb) {
        _uiState.update { it.copy(selectedGlbEmbed = embed) }
    }

    fun closeGlbInspect() {
        _uiState.update { it.copy(selectedGlbEmbed = null) }
    }

    fun updateGlbTransform(embedId: String, yaw: Float, pitch: Float, zoom: Float) {
        _uiState.update { state ->
            var updatedSelected: VlmEmbed.Model3dGlb? = state.selectedGlbEmbed
            val updated = state.page.embeds.map { embed ->
                if (embed is VlmEmbed.Model3dGlb && embed.id == embedId) {
                    val next = embed.copy(
                        yaw = yaw,
                        pitch = pitch.coerceIn(-80f, 80f),
                        zoom = zoom.coerceIn(0.6f, 2.2f)
                    )
                    if (updatedSelected?.id == embedId) updatedSelected = next
                    next
                } else {
                    embed
                }
            }
            state.copy(
                page = state.page.copy(embeds = updated),
                selectedGlbEmbed = updatedSelected
            )
        }
    }

    fun removeGlbEmbed(embedId: String) {
        _uiState.update { state ->
            state.copy(
                page = state.page.copy(embeds = state.page.embeds.filterNot { it.id == embedId }),
                selectedGlbEmbed = if (state.selectedGlbEmbed?.id == embedId) null else state.selectedGlbEmbed
            )
        }
        saveNote()
    }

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
            val manifest = (current.manifest ?: VlmManifest(
                id = docId,
                title = current.title,
                createdAt = now,
                lastModified = now,
                folderId = current.folderId,
                accentColorHex = current.accentColorHex
            )).copy(
                title = current.title,
                lastModified = now
            )

            withContext(Dispatchers.IO) {
                VlmPackageManager.packFromWorkspace(
                    workspaceDir = wsDir,
                    destVlmFile = vlmFile,
                    manifest = manifest,
                    pageOneSnapshot = current.page
                )
                val wsThumb = File(wsDir, "thumbnail.png")
                if (wsThumb.exists()) {
                    wsThumb.copyTo(thumbCacheFile, overwrite = true)
                }
            }

            repository.updateDocumentAfterSave(
                docId = docId,
                title = current.title,
                pageCount = manifest.pageOrder.size.coerceAtLeast(1),
                thumbnailPath = thumbCacheFile.absolutePath,
                vlmPath = vlmFile.absolutePath,
                lastModified = now
            )

            _uiState.update {
                it.copy(
                    manifest = manifest,
                    isSaving = false
                )
            }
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
        val manifest = (current.manifest ?: VlmManifest(
            id = docId,
            title = current.title,
            createdAt = now,
            lastModified = now,
            folderId = current.folderId,
            accentColorHex = current.accentColorHex
        )).copy(title = current.title, lastModified = now)

        withContext(Dispatchers.IO) {
            VlmPackageManager.packFromWorkspace(
                workspaceDir = wsDir,
                destVlmFile = vlmFile,
                manifest = manifest,
                pageOneSnapshot = current.page
            )
            val wsThumb = File(wsDir, "thumbnail.png")
            if (wsThumb.exists()) {
                wsThumb.copyTo(thumbCacheFile, overwrite = true)
            }
        }
        repository.updateDocumentAfterSave(
            docId = docId,
            title = current.title,
            pageCount = manifest.pageOrder.size.coerceAtLeast(1),
            thumbnailPath = thumbCacheFile.absolutePath,
            vlmPath = vlmFile.absolutePath,
            lastModified = now
        )
        return vlmFile
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun mapPressure(raw: Float, curve: PressureCurve): Float {
        val p = raw.coerceIn(0.2f, 1.4f)
        return when (curve) {
            PressureCurve.SOFT -> (p * 1.18f).coerceIn(0.4f, 1.4f)
            PressureCurve.BALANCED -> p
            PressureCurve.FIRM -> (p * 0.82f).coerceIn(0.3f, 1.2f)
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
