package com.example.feature.editor.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.RectF
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.FlipToFront
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.GroupWork
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.SwipeLeft
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.example.core.settings.LassoMode
import com.example.core.settings.PerToolSettings
import com.example.core.settings.ToolbarConfig
import com.example.core.settings.ToolbarToolId
import com.example.core.settings.VellumSettingsState
import com.example.core.vlm.BundledGlbPreset
import com.example.core.vlm.GlbMeshData
import com.example.core.vlm.VlmBgFitMode
import com.example.core.vlm.VlmCanvasMode
import com.example.core.vlm.VlmEmbed
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmPenStyle
import com.example.feature.editor.engine.PageZoneCache
import com.example.feature.editor.engine.drawPageTemplateStyled
import com.example.feature.editor.engine.drawRealisticStroke
import com.example.feature.editor.engine.parseHexColorSafe
import com.example.feature.editor.engine.snapPointToRuler
import com.example.feature.editor.viewmodel.CanvasTool
import com.example.feature.editor.viewmodel.NoteEditorUiState
import com.example.feature.editor.viewmodel.NoteEditorViewModel
import com.example.feature.editor.viewmodel.PageNavMode
import com.example.ui.components.FluidVoiceWaveform
import com.example.ui.components.FrostedAnchoredPopover
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val INK_SWATCHES = listOf(
    "#1E2325", "#2C4D3E", "#4A6B8A", "#B06756",
    "#D99B52", "#6366F1", "#EC4899", "#FDE047", "#FFFFFF"
)

private const val HOLD_TO_ADD_PAGE_MS = 600f

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun NoteCanvasScreen(
    uiState: NoteEditorUiState,
    settings: VellumSettingsState,
    viewModel: NoteEditorViewModel,
    onSetPalmRejection: (Boolean) -> Unit = {},
    onSaveToolSettings: (Map<VlmPenStyle, PerToolSettings>) -> Unit = {},
    onSaveRecentColors: (List<String>) -> Unit = {},
    onSaveToolbarConfig: (ToolbarConfig) -> Unit = {},
    availableNotes: List<Pair<String, String>> = emptyList(),
    onShareVlmFile: (File) -> Unit,
    onNavigateBack: () -> Unit
) {
    val palette = VellumTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var showTemplateSheet by remember { mutableStateOf(false) }
    var showThumbnailsSheet by remember { mutableStateOf(false) }
    var showLayersSheet by remember { mutableStateOf(false) }
    var showInsert3dSheet by remember { mutableStateOf(false) }
    var showPenSettingsSheet by remember { mutableStateOf(false) }
    var showShapePopover by remember { mutableStateOf(false) }
    var showLassoPopover by remember { mutableStateOf(false) }
    var openPenPopoverStyle by remember { mutableStateOf<VlmPenStyle?>(null) }
    var showColorPickerPopover by remember { mutableStateOf(false) }
    var showNavModePopover by remember { mutableStateOf(false) }
    var showRecordingsManager by remember { mutableStateOf(false) }
    var showCustomizeToolbar by remember { mutableStateOf(false) }
    var showSplitPickerPopover by remember { mutableStateOf(false) }
    var isLassoResizeActive by remember { mutableStateOf(false) }
    var showLassoColorPicker by remember { mutableStateOf(false) }
    var canvasContextMenu by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }
    var pendingMicPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var permissionHintBanner by remember { mutableStateOf<String?>(null) }

    // Sync persisted per-tool settings into ViewModel whenever document or prefs change
    LaunchedEffect(uiState.documentId, settings.toolSettings) {
        viewModel.syncToolSettingsFromPrefs(settings.toolSettings)
    }

    // 6-Zone offscreen bitmap dry ink cache per page (released on document change / exit)
    val zoneCaches = remember(uiState.documentId) { mutableMapOf<Int, PageZoneCache>() }
    DisposableEffect(uiState.documentId) {
        onDispose {
            zoneCaches.values.forEach { it.release() }
            zoneCaches.clear()
        }
    }

    fun getOrCreateZoneCache(index: Int, page: VlmPageJson): PageZoneCache {
        val existing = zoneCaches[index]
        if (existing != null && existing.pageWidth == page.width && existing.pageHeight == page.height) {
            return existing
        }
        existing?.release()
        return PageZoneCache(page.width, page.height).also { zoneCaches[index] = it }
    }

    // Rock-solid GPU zoom/pan state (never feeds back into layout measurement)
    var zoomScale by remember(uiState.documentId) { mutableFloatStateOf(1f) }
    var panOffset by remember(uiState.documentId) { mutableStateOf(Offset.Zero) }
    var zoomLocked by remember(uiState.documentId) { mutableStateOf(false) }
    var isObjectGestureActive by remember { mutableStateOf(false) }

    // Reset zoom/pan cleanly whenever closing split view to prevent squeezed sheets
    val isSplitMode = uiState.browserMode == BrowserPresentationMode.SPLIT ||
        uiState.browserMode == BrowserPresentationMode.SPLIT_NOTE
    var wasSplit by remember { mutableStateOf(isSplitMode) }
    LaunchedEffect(isSplitMode) {
        if (wasSplit && !isSplitMode) {
            zoomScale = 1f
            panOffset = Offset.Zero
        }
        wasSplit = isSplitMode
    }

    // Hold-to-add-page (~600ms) overscroll state for BOTH PDF vertical scroll & horizontal swipe
    var overscrollActive by remember { mutableStateOf(false) }
    var overscrollHoldProgress by remember { mutableFloatStateOf(0f) }
    var overscrollTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(overscrollActive) {
        if (!overscrollActive) {
            overscrollHoldProgress = 0f
            overscrollTriggered = false
            return@LaunchedEffect
        }
        val startMs = System.currentTimeMillis()
        while (overscrollActive && !overscrollTriggered) {
            withFrameMillis {
                val elapsed = (System.currentTimeMillis() - startMs).toFloat()
                val progress = (elapsed / HOLD_TO_ADD_PAGE_MS).coerceIn(0f, 1f)
                overscrollHoldProgress = progress
                if (progress >= 1f && !overscrollTriggered) {
                    overscrollTriggered = true
                    viewModel.addPage()
                    overscrollHoldProgress = 0f
                    overscrollActive = false
                }
            }
        }
    }

    // On-demand Magic Pen fade clock (ZERO idle loops!)
    var magicNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(uiState.hasActiveMagic) {
        while (uiState.hasActiveMagic) {
            withFrameMillis {
                val now = System.currentTimeMillis()
                magicNowMs = now
                viewModel.pruneExpiredMagicStrokes(now)
            }
        }
    }

    // On-demand Lasso marching ants clock (ZERO idle loops!)
    var marchingAntsPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(uiState.hasSelection) {
        if (!uiState.hasSelection) {
            marchingAntsPhase = 0f
            isLassoResizeActive = false
            showLassoColorPicker = false
            return@LaunchedEffect
        }
        var lastMs = 0L
        while (uiState.hasSelection) {
            withFrameMillis { frameMs ->
                if (lastMs != 0L) {
                    val dt = (frameMs - lastMs).coerceIn(0L, 64L)
                    marchingAntsPhase = (marchingAntsPhase + dt * 0.032f) % 20f
                }
                lastMs = frameMs
            }
        }
    }

    val recordRecentColor: (String) -> Unit = { hex ->
        val norm = hex.uppercase()
        val updated = (listOf(norm) + settings.recentColors.filterNot { it.equals(norm, ignoreCase = true) }).take(8)
        onSaveRecentColors(updated)
    }

    val currentPageState by rememberUpdatedState(uiState.page)
    val currentPagesState by rememberUpdatedState(uiState.pages)
    val currentToolState by rememberUpdatedState(uiState.activeTool)
    val currentRulerState by rememberUpdatedState(uiState.ruler)
    val currentPalmReject by rememberUpdatedState(settings.palmRejection)
    val currentPressureCurve by rememberUpdatedState(settings.pressureCurve)
    val currentZoomLocked by rememberUpdatedState(zoomLocked)
    val currentNavMode by rememberUpdatedState(uiState.pageNavMode)
    val currentPageIdx by rememberUpdatedState(uiState.currentPageIndex)
    val currentObjectGestureActive by rememberUpdatedState(isObjectGestureActive)
    val currentActiveInlineTextId by rememberUpdatedState(uiState.activeInlineTextBoxId)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionHintBanner = null
            val pos = pendingMicPos
            pendingMicPos = null
            if (pos != null) {
                viewModel.startRecordingAt(context, pos.first, pos.second)
            } else {
                viewModel.startRecording(context)
            }
        } else {
            pendingMicPos = null
            permissionHintBanner = "Microphone permission denied."
        }
    }

    val startVoiceRecordingWithPermission: (Pair<Float, Float>?) -> Unit = { pos ->
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            if (pos != null) viewModel.startRecordingAt(context, pos.first, pos.second)
            else viewModel.startRecording(context)
        } else {
            pendingMicPos = pos
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val canvasImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) viewModel.insertImageEmbed(context, uri)
    }

    val canvasVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = resolveDisplayName(context, uri) ?: "Video Clip"
            viewModel.importVideoEmbed(context, uri, name)
        }
    }

    val templateBgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) viewModel.importTemplateImageExactSize(context, uri)
    }

    val glbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = resolveDisplayName(context, uri) ?: "model.glb"
            viewModel.importCustomGlb(context, uri, name)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        if (uiState.statusMessage != null) {
            delay(2200L)
            viewModel.clearStatusMessage()
        }
    }

    val exitAndSave = {
        if (uiState.isRecording) viewModel.stopRecording()
        viewModel.saveNote(onSaved = onNavigateBack)
    }
    BackHandler(onBack = exitAndSave)

    val barBg = if (palette.isDark) Color(0xFF0E1116) else Color(0xFFFFFFFF)
    val tabBarBg = if (palette.isDark) Color(0xFF07090D) else Color(0xFFF0F3F7)
    val dividerColor = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.08f)
    val canvasBackdrop = if (palette.isDark) Color(0xFF000000) else Color(0xFFE7EBF0)
    val activeInkColor = parseHexColorSafe(uiState.penColorHex, Color(0xFF1E2325))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("note_canvas_screen_root")
    ) {
        // ==================== ELEVATED TOP CHROME (zIndex guarantees zoom NEVER bleeds over!) ====================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(10f)
                .shadow(if (palette.isDark) 6.dp else 4.dp)
                .background(barBg)
        ) {
            // ROW A: Compact Open Note Tab Bar (30.dp)
            if (uiState.openTabs.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .background(tabBarBg)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.openTabs.forEach { tab ->
                        val active = tab.documentId == uiState.documentId
                        Row(
                            modifier = Modifier
                                .height(30.dp)
                                .background(if (active) barBg else Color.Transparent)
                                .clickable {
                                    if (active) showTemplateSheet = true else viewModel.switchTab(tab.documentId)
                                }
                                .padding(start = 12.dp, end = 6.dp)
                                .testTag("editor_tab_${tab.documentId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 12.sp
                                ),
                                color = if (active) palette.primaryInk else palette.mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.closeTab(tab.documentId, onAllClosed = exitAndSave) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Close, "Close tab", tint = palette.mutedInk, modifier = Modifier.size(11.dp))
                            }
                        }
                        Box(modifier = Modifier.width(1.dp).height(16.dp).background(dividerColor))
                    }
                }
            }

            // ROW B: Slim Freenotes Primary Actions Bar (42.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(barBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveActionIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", false, exitAndSave, "editor_back_button")
                ExpressiveActionIcon(Icons.Outlined.GridView, "Page thumbnails", false, { showThumbnailsSheet = true }, "editor_thumbnails_button")
                ExpressiveActionIcon(
                    Icons.AutoMirrored.Rounded.Undo, "Undo", false,
                    onClick = { if (uiState.canUndo) viewModel.undo() },
                    testTag = "editor_undo_button",
                    enabled = uiState.canUndo
                )
                ExpressiveActionIcon(
                    Icons.AutoMirrored.Rounded.Redo, "Redo", false,
                    onClick = { if (uiState.canRedo) viewModel.redo() },
                    testTag = "editor_redo_button",
                    enabled = uiState.canRedo
                )
                ExpressiveActionIcon(Icons.Outlined.NoteAdd, "Add page", false, viewModel::addPage, "editor_add_page_button")
                ExpressiveActionIcon(Icons.Outlined.Layers, "Layers", uiState.page.layers.size > 1, { showLayersSheet = true }, "editor_layers_button")

                Spacer(Modifier.width(4.dp))
                Box(modifier = Modifier.width(1.dp).height(20.dp).background(dividerColor))
                Spacer(Modifier.width(4.dp))

                // Mic button opens Recordings Manager (does NOT auto-spawn on canvas!)
                ExpressiveActionIcon(
                    icon = Icons.Outlined.Mic,
                    label = if (uiState.isRecording) "Stop recording" else "Voice recordings",
                    selected = uiState.isRecording || showRecordingsManager,
                    tintOverride = if (uiState.isRecording) AccentTerracottaPrimary else null,
                    onClick = {
                        if (uiState.isRecording) viewModel.stopRecording()
                        else showRecordingsManager = true
                    },
                    testTag = "editor_voice_button"
                )
                ExpressiveActionIcon(
                    Icons.Outlined.AddPhotoAlternate, "Insert image", false,
                    { canvasImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    "editor_insert_image_button"
                )
                ExpressiveActionIcon(Icons.Outlined.ViewInAr, "Insert 3D model", false, { showInsert3dSheet = true }, "editor_insert_3d_button")

                // Dual Split Screen Picker (Note+Browser, Note+Note, Swap, Float)
                Box {
                    ExpressiveActionIcon(
                        icon = Icons.Outlined.VerticalSplit,
                        label = "Split screen",
                        selected = isSplitMode,
                        tintOverride = if (isSplitMode) Color(0xFF60A5FA) else null,
                        onClick = { showSplitPickerPopover = !showSplitPickerPopover },
                        testTag = "editor_split_button"
                    )
                    if (showSplitPickerPopover) {
                        FrostedAnchoredPopover(
                            onDismiss = { showSplitPickerPopover = false },
                            accentColor = Color(0xFF60A5FA),
                            offset = IntOffset(0, 44),
                            widthDp = 248.dp
                        ) {
                            Text("Split Screen", style = MaterialTheme.typography.labelLarge, color = palette.primaryInk)
                            Spacer(Modifier.height(6.dp))
                            SplitMenuRow(Icons.Outlined.Public, "Split with Browser") {
                                viewModel.setBrowserMode(BrowserPresentationMode.SPLIT)
                                showSplitPickerPopover = false
                            }
                            SplitMenuRow(Icons.Outlined.Public, "Floating Browser Window") {
                                viewModel.setBrowserMode(BrowserPresentationMode.FLOATING)
                                showSplitPickerPopover = false
                            }
                            if (isSplitMode) {
                                SplitMenuRow(Icons.Outlined.SwapHoriz, "Swap Left / Right Panes") {
                                    viewModel.toggleSplitSwap()
                                    showSplitPickerPopover = false
                                }
                                SplitMenuRow(Icons.Outlined.Close, "Close Split View", AccentTerracottaPrimary) {
                                    viewModel.closeSplitPane()
                                    showSplitPickerPopover = false
                                }
                            }
                            val otherNotes = availableNotes.filter { it.first != uiState.documentId }
                            if (otherNotes.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
                                Spacer(Modifier.height(6.dp))
                                Text("Split with Note", style = MaterialTheme.typography.labelSmall, color = palette.secondaryInk)
                                Spacer(Modifier.height(4.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth().height(min(180f, otherNotes.size * 42f).dp).verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    otherNotes.forEach { (id, title) ->
                                        SplitMenuRow(Icons.Outlined.Description, title) {
                                            viewModel.openSplitNote(id)
                                            showSplitPickerPopover = false
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ExpressiveActionIcon(
                    icon = Icons.Outlined.Public,
                    label = "In-app browser",
                    selected = uiState.browserMode == BrowserPresentationMode.FLOATING || uiState.browserMode == BrowserPresentationMode.SPLIT,
                    tintOverride = if (uiState.browserMode == BrowserPresentationMode.FLOATING || uiState.browserMode == BrowserPresentationMode.SPLIT) Color(0xFF60A5FA) else null,
                    onClick = {
                        viewModel.setBrowserMode(
                            if (uiState.browserMode == BrowserPresentationMode.HIDDEN || uiState.browserMode == BrowserPresentationMode.SPLIT_NOTE)
                                BrowserPresentationMode.FLOATING
                            else BrowserPresentationMode.HIDDEN
                        )
                    },
                    testTag = "editor_browser_button"
                )
                // Direct Gemini Chat floating window shortcut (connects automatically to your Google/Gemini session)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (uiState.browserUrl.contains("gemini.google.com", ignoreCase = true) && uiState.browserMode != BrowserPresentationMode.HIDDEN) {
                        Color(0xFF4F7CFF).copy(alpha = 0.28f)
                    } else if (palette.isDark) {
                        Color(0xFF1F2B52).copy(alpha = 0.85f)
                    } else {
                        Color(0xFFE8EEFF)
                    },
                    border = BorderStroke(1.dp, Color(0xFF7CA7FF).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clickable {
                            viewModel.openBrowserUrl("https://gemini.google.com/app", BrowserPresentationMode.FLOATING)
                        }
                        .testTag("editor_gemini_chat_button")
                ) {
                    Text(
                        text = "✦ Gemini",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = if (palette.isDark) Color(0xFFBBD4FF) else Color(0xFF1E3A8A),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                // Infinite Canvas one-tap toggle pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (uiState.page.canvasMode == VlmCanvasMode.INFINITE) palette.sageChipBg else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.page.canvasMode == VlmCanvasMode.INFINITE) palette.sageActive else palette.cardBorder.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .clickable {
                            val nextMode = if (uiState.page.canvasMode == VlmCanvasMode.INFINITE) VlmCanvasMode.PAGED else VlmCanvasMode.INFINITE
                            viewModel.setCanvasMode(nextMode)
                        }
                        .testTag("editor_infinite_toggle_button")
                ) {
                    Text(
                        text = if (uiState.page.canvasMode == VlmCanvasMode.INFINITE) "∞ On" else "∞",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = if (uiState.page.canvasMode == VlmCanvasMode.INFINITE) palette.sageActive else palette.secondaryInk,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                    )
                }
                ExpressiveActionIcon(Icons.Outlined.AutoAwesomeMosaic, "Template Studio", false, { showTemplateSheet = true }, "editor_templates_button")
                ExpressiveActionIcon(
                    Icons.Outlined.Share, "Share note", false,
                    { scope.launch { viewModel.saveAndGetVlmFile()?.let(onShareVlmFile) } },
                    "editor_share_button"
                )
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(dividerColor))

            // ROW C: Slim, Customizable Freenotes Pen & Tool Rack (48.dp) with anti-flicker tooltips
            val visibleRackTools = remember(settings.toolbarConfig) {
                settings.toolbarConfig.order.filterNot { it in settings.toolbarConfig.hidden }
            }
            val switchToolSafe: (CanvasTool) -> Unit = { tool ->
                if (uiState.activeInlineTextBoxId != null) viewModel.commitInlineTextBox()
                openPenPopoverStyle = null
                showLassoPopover = false
                showShapePopover = false
                viewModel.selectTool(tool)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(
                        Brush.verticalGradient(
                            if (palette.isDark) listOf(Color(0xFF141922), Color(0xFF0C1016))
                            else listOf(Color(0xFFFFFFFF), Color(0xFFF3F6FB))
                        )
                    )
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                visibleRackTools.forEach { toolId ->
                    when (toolId) {
                        ToolbarToolId.LASSO -> {
                            Box {
                                FreenotesCompactToolButton(
                                    label = "Lasso",
                                    shortcut = "L",
                                    selected = uiState.activeTool == CanvasTool.LASSO,
                                    onClick = {
                                        if (uiState.activeInlineTextBoxId != null) viewModel.commitInlineTextBox()
                                        openPenPopoverStyle = null
                                        showColorPickerPopover = false
                                        if (uiState.activeTool == CanvasTool.LASSO) {
                                            showLassoPopover = !showLassoPopover
                                        } else {
                                            showLassoPopover = false
                                            viewModel.selectTool(CanvasTool.LASSO)
                                        }
                                    },
                                    testTag = "tool_lasso"
                                ) {
                                    Icon(
                                        Icons.Outlined.Gesture,
                                        contentDescription = "Lasso",
                                        tint = if (uiState.activeTool == CanvasTool.LASSO) palette.sageActive else palette.secondaryInk,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (showLassoPopover) {
                                    LassoSettingsPopover(
                                        mode = uiState.lassoMode,
                                        filters = uiState.lassoFilters,
                                        onModeChange = viewModel::setLassoMode,
                                        onFiltersChange = viewModel::setLassoFilters,
                                        onDismiss = { showLassoPopover = false },
                                        offset = IntOffset(0, 48)
                                    )
                                }
                            }
                            if (uiState.activeTool == CanvasTool.LASSO) {
                                val nextMode = if (uiState.lassoMode == LassoMode.FREEDOM) LassoMode.BOXED else LassoMode.FREEDOM
                                FreenotesCompactToolButton(
                                    label = if (uiState.lassoMode == LassoMode.FREEDOM) "Free Lasso (tap for Box)" else "Box Lasso (tap for Free)",
                                    selected = uiState.lassoMode == LassoMode.BOXED,
                                    accentColor = Color(0xFF60A5FA),
                                    onClick = { viewModel.setLassoMode(nextMode) },
                                    testTag = "tool_lasso_mode_toggle"
                                ) {
                                    Icon(
                                        if (uiState.lassoMode == LassoMode.BOXED) Icons.Outlined.CropFree else Icons.Outlined.Gesture,
                                        contentDescription = "Toggle Box/Free Lasso",
                                        tint = Color(0xFF60A5FA),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        ToolbarToolId.TAPE -> FreenotesCompactToolButton(
                            label = "Tape",
                            shortcut = "T",
                            selected = uiState.activeTool == CanvasTool.TAPE,
                            onClick = { switchToolSafe(CanvasTool.TAPE) },
                            testTag = "tool_tape"
                        ) {
                            Icon(Icons.Outlined.VisibilityOff, "Tape", tint = if (uiState.activeTool == CanvasTool.TAPE) palette.sageActive else palette.secondaryInk, modifier = Modifier.size(17.dp))
                        }
                        ToolbarToolId.SHAPES -> Box {
                            FreenotesCompactToolButton(
                                label = "Shapes",
                                shortcut = "S",
                                selected = uiState.activeTool == CanvasTool.SHAPE,
                                onClick = {
                                    if (uiState.activeInlineTextBoxId != null) viewModel.commitInlineTextBox()
                                    openPenPopoverStyle = null
                                    showLassoPopover = false
                                    showShapePopover = !showShapePopover
                                },
                                testTag = "tool_shape"
                            ) {
                                Icon(Icons.Outlined.Category, "Shapes", tint = if (uiState.activeTool == CanvasTool.SHAPE) palette.sageActive else palette.secondaryInk, modifier = Modifier.size(17.dp))
                            }
                            if (showShapePopover) {
                                FrostedAnchoredPopover(
                                    onDismiss = { showShapePopover = false },
                                    accentColor = palette.sageActive,
                                    offset = IntOffset(0, 48),
                                    widthDp = 228.dp
                                ) {
                                    Text("Insert Preset Shape", style = MaterialTheme.typography.labelLarge, color = palette.primaryInk)
                                    Spacer(Modifier.height(6.dp))
                                    listOf(
                                        "LINE" to "Straight Line",
                                        "ARROW" to "Arrow",
                                        "RECT" to "Rectangle",
                                        "CIRCLE" to "Circle / Ellipse",
                                        "TRIANGLE" to "Triangle",
                                        "DIAMOND" to "Diamond"
                                    ).forEach { (key, label) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (uiState.activeShapeKind == key && uiState.activeTool == CanvasTool.SHAPE) palette.sageChipBg else Color.Transparent)
                                                .clickable {
                                                    viewModel.setShapeKind(key)
                                                    showShapePopover = false
                                                }
                                                .padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.primaryInk)
                                        }
                                    }
                                }
                            }
                        }
                        ToolbarToolId.IMAGE -> FreenotesCompactToolButton(
                            label = "Insert Image",
                            shortcut = "I",
                            selected = false,
                            onClick = { canvasImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            testTag = "tool_image"
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, "Insert image", tint = palette.secondaryInk, modifier = Modifier.size(17.dp))
                        }
                        ToolbarToolId.TEXT -> FreenotesCompactToolButton(
                            label = "Text Box (tap canvas)",
                            shortcut = "X",
                            selected = uiState.activeTool == CanvasTool.TEXT,
                            onClick = { switchToolSafe(CanvasTool.TEXT) },
                            testTag = "tool_text"
                        ) {
                            Icon(Icons.Outlined.TextFields, "Text tool", tint = if (uiState.activeTool == CanvasTool.TEXT) palette.sageActive else palette.secondaryInk, modifier = Modifier.size(18.dp))
                        }
                        ToolbarToolId.RULER -> FreenotesCompactToolButton(
                            label = "Ruler",
                            shortcut = "U",
                            selected = uiState.ruler.visible,
                            onClick = viewModel::toggleRuler,
                            testTag = "tool_ruler"
                        ) {
                            Icon(Icons.Outlined.Straighten, "Ruler", tint = if (uiState.ruler.visible) palette.sageActive else palette.secondaryInk, modifier = Modifier.size(18.dp))
                        }
                        ToolbarToolId.FOUNTAIN,
                        ToolbarToolId.BALLPOINT,
                        ToolbarToolId.PENCIL,
                        ToolbarToolId.CALLIGRAPHY,
                        ToolbarToolId.BRUSH,
                        ToolbarToolId.HIGHLIGHTER,
                        ToolbarToolId.MARKER,
                        ToolbarToolId.MAGIC,
                        ToolbarToolId.DASHED,
                        ToolbarToolId.DOTTED -> {
                            val (kind, style, tag) = when (toolId) {
                                ToolbarToolId.FOUNTAIN -> Triple(IllustratedToolKind.FOUNTAIN, VlmPenStyle.FOUNTAIN, "pen_fountain")
                                ToolbarToolId.BALLPOINT -> Triple(IllustratedToolKind.BALLPOINT, VlmPenStyle.BALLPOINT, "pen_ballpoint")
                                ToolbarToolId.PENCIL -> Triple(IllustratedToolKind.PENCIL, VlmPenStyle.PENCIL, "pen_pencil")
                                ToolbarToolId.CALLIGRAPHY -> Triple(IllustratedToolKind.CALLIGRAPHY, VlmPenStyle.CALLIGRAPHY, "pen_calligraphy")
                                ToolbarToolId.BRUSH -> Triple(IllustratedToolKind.BRUSH, VlmPenStyle.BRUSH, "pen_brush")
                                ToolbarToolId.HIGHLIGHTER -> Triple(IllustratedToolKind.HIGHLIGHTER, VlmPenStyle.HIGHLIGHTER, "pen_highlighter")
                                ToolbarToolId.MARKER -> Triple(IllustratedToolKind.MARKER, VlmPenStyle.MARKER, "pen_marker")
                                ToolbarToolId.DASHED -> Triple(IllustratedToolKind.DASHED, VlmPenStyle.DASHED, "pen_dashed")
                                ToolbarToolId.DOTTED -> Triple(IllustratedToolKind.DOTTED, VlmPenStyle.DOTTED, "pen_dotted")
                                else -> Triple(IllustratedToolKind.MAGIC, VlmPenStyle.MAGIC, "pen_magic")
                            }
                            val isSelected = if (style == VlmPenStyle.HIGHLIGHTER) {
                                uiState.activeTool == CanvasTool.HIGHLIGHTER
                            } else {
                                uiState.activeTool == CanvasTool.PEN && uiState.penStyle == style
                            }
                            val toolColor = parseHexColorSafe(
                                (uiState.toolSettings[style] ?: PerToolSettings.defaultFor(style)).colorHex,
                                activeInkColor
                            )
                            Box {
                                IllustratedPenToolButton(
                                    kind = kind,
                                    selected = isSelected,
                                    inkColor = toolColor,
                                    onClick = {
                                        if (uiState.activeInlineTextBoxId != null) viewModel.commitInlineTextBox()
                                        showLassoPopover = false
                                        showColorPickerPopover = false
                                        if (isSelected) {
                                            openPenPopoverStyle = if (openPenPopoverStyle == style) null else style
                                        } else {
                                            openPenPopoverStyle = null
                                            viewModel.selectPenStyleAndActivate(style)
                                        }
                                    },
                                    testTag = tag
                                )
                                if (openPenPopoverStyle == style) {
                                    PenToolSettingsPopover(
                                        style = style,
                                        label = kind.label,
                                        settings = uiState.toolSettings[style] ?: PerToolSettings.defaultFor(style),
                                        onUpdate = { updated ->
                                            val nextMap = viewModel.updateActiveToolSettings(style, updated)
                                            onSaveToolSettings(nextMap)
                                        },
                                        onDismiss = { openPenPopoverStyle = null },
                                        offset = IntOffset(0, 48)
                                    )
                                }
                            }
                        }
                        ToolbarToolId.ERASER -> IllustratedPenToolButton(
                            kind = IllustratedToolKind.ERASER,
                            selected = uiState.activeTool == CanvasTool.ERASER,
                            inkColor = activeInkColor,
                            onClick = { switchToolSafe(CanvasTool.ERASER) },
                            testTag = "pen_eraser"
                        )
                    }
                }

                Spacer(Modifier.width(2.dp))
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(dividerColor))
                Spacer(Modifier.width(2.dp))

                listOf(3f to 4.5f, 6f to 7.5f, 12f to 11f).forEachIndexed { idx, (widthVal, dotDp) ->
                    StrokeSizeDotButton(
                        dotDiameterDp = dotDp,
                        selected = abs(uiState.strokeWidth - widthVal) < 2f,
                        onClick = {
                            viewModel.setStrokeWidth(widthVal)
                            onSaveToolSettings(viewModel.uiState.value.toolSettings)
                        },
                        testTag = "stroke_size_$idx"
                    )
                }

                FreenotesCompactToolButton(
                    label = "Stylus & Palm Rejection",
                    selected = settings.palmRejection,
                    onClick = { showPenSettingsSheet = true },
                    testTag = "pen_settings_button"
                ) {
                    Icon(
                        Icons.Outlined.TouchApp,
                        "Stylus and palm rejection settings",
                        tint = if (settings.palmRejection) palette.sageActive else palette.secondaryInk,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // Custom 2D Color Picker Popover trigger
                Box {
                    FreenotesCompactToolButton(
                        label = "Custom Color",
                        selected = showColorPickerPopover,
                        accentColor = activeInkColor,
                        onClick = {
                            openPenPopoverStyle = null
                            showLassoPopover = false
                            showColorPickerPopover = !showColorPickerPopover
                        },
                        testTag = "color_picker_popover_button"
                    ) {
                        Icon(
                            Icons.Outlined.Palette,
                            "Custom color picker",
                            tint = activeInkColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (showColorPickerPopover) {
                        ColorGradientPickerPopover(
                            currentHex = uiState.penColorHex,
                            recentColors = settings.recentColors,
                            onColorSelected = { hex ->
                                viewModel.selectPenColor(hex)
                                recordRecentColor(hex)
                                onSaveToolSettings(viewModel.uiState.value.toolSettings)
                            },
                            onDismiss = { showColorPickerPopover = false },
                            offset = IntOffset(-180, 48)
                        )
                    }
                }

                INK_SWATCHES.forEach { hex ->
                    val color = parseHexColorSafe(hex, Color.Black)
                    val selected = uiState.penColorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .shadow(if (selected) 3.dp else 1.dp, CircleShape)
                            .clip(CircleShape)
                            .border(if (selected) 2.dp else 0.9.dp, if (selected) palette.sageActive else palette.cardBorder, CircleShape)
                            .padding(if (selected) 2.5.dp else 1.dp)
                            .clip(CircleShape)
                            .background(color)
                            .clickable {
                                viewModel.selectPenColor(hex)
                                recordRecentColor(hex)
                                onSaveToolSettings(viewModel.uiState.value.toolSettings)
                            }
                            .testTag("swatch_${hex.removePrefix("#")}")
                    )
                }

                Spacer(Modifier.width(2.dp))
                Box(modifier = Modifier.width(1.dp).height(24.dp).background(dividerColor))
                Spacer(Modifier.width(2.dp))

                FreenotesCompactToolButton(
                    label = "Customize Toolbar",
                    selected = showCustomizeToolbar,
                    accentColor = Color(0xFF60A5FA),
                    onClick = { showCustomizeToolbar = true },
                    testTag = "customize_toolbar_button"
                ) {
                    Icon(Icons.Outlined.Tune, "Customize toolbar", tint = palette.secondaryInk, modifier = Modifier.size(17.dp))
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(dividerColor))
        }

        // Permission hint banner
        androidx.compose.animation.AnimatedVisibility(visible = permissionHintBanner != null) {
            permissionHintBanner?.let { msg ->
                Text(
                    text = msg,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.fillMaxWidth().background(AccentTerracottaPrimary).padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // ==================== MAIN WORKSPACE: Optional Split View with Variable Draggable Divider ====================
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds() // CRITICAL FIX #1: Zoomed paper NEVER bleeds onto toolbar!
                .background(canvasBackdrop)
        ) {
            val totalW = maxWidth
            val totalWPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val totalHPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val isSplit = uiState.browserMode == BrowserPresentationMode.SPLIT ||
                uiState.browserMode == BrowserPresentationMode.SPLIT_NOTE
            val swapped = isSplit && uiState.isSplitSwapped

            Row(modifier = Modifier.fillMaxSize()) {
                val secondaryPaneContent: @Composable () -> Unit = {
                    val secWeight = (1f - uiState.browserSplitRatio).coerceIn(0.22f, 0.78f)
                    if (uiState.browserMode == BrowserPresentationMode.SPLIT_NOTE) {
                        SecondaryNoteReadOnlyPane(
                            title = uiState.secondaryNoteTitle.ifBlank { "Note" },
                            pages = uiState.secondaryNotePages,
                            loadedBitmaps = uiState.secondaryNoteBitmaps,
                            onSwapSplit = viewModel::toggleSplitSwap,
                            onClose = viewModel::closeSplitPane,
                            modifier = Modifier.weight(secWeight).fillMaxHeight()
                        )
                    } else {
                        VellumBrowserPane(
                            initialUrl = uiState.browserUrl,
                            isFloating = false,
                            onToggleMode = { viewModel.setBrowserMode(BrowserPresentationMode.FLOATING) },
                            onInsertWebClip = { t, u -> viewModel.insertWebClip(t, u) },
                            onClose = viewModel::closeSplitPane,
                            onSwapSplit = viewModel::toggleSplitSwap,
                            modifier = Modifier.weight(secWeight).fillMaxHeight()
                        )
                    }
                }

                val splitDividerContent: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .fillMaxHeight()
                            .background(if (palette.isDark) Color(0xFF131822) else Color(0xFFDDE4EE))
                            .pointerInput(totalWPx, swapped) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val deltaRatio = (if (swapped) -drag.x else drag.x) / totalWPx.coerceAtLeast(1f)
                                    viewModel.setBrowserSplitRatio(uiState.browserSplitRatio + deltaRatio)
                                }
                            }
                            .testTag("browser_split_divider"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3B82F6).copy(alpha = 0.2f))
                                    .border(0.8.dp, Color(0xFF60A5FA).copy(alpha = 0.65f), CircleShape)
                                    .clickable(onClick = viewModel::toggleSplitSwap)
                                    .testTag("split_swap_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.SwapHoriz, "Swap left and right panes", tint = Color(0xFF60A5FA), modifier = Modifier.size(13.dp))
                            }
                            repeat(3) {
                                Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(palette.secondaryInk.copy(alpha = 0.55f)))
                            }
                        }
                    }
                }

                if (swapped) {
                    secondaryPaneContent()
                    splitDividerContent()
                }

                // Primary Note Canvas Viewport (strictly clipped!)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(if (isSplit) uiState.browserSplitRatio.coerceIn(0.22f, 0.78f) else 1f)
                        .fillMaxHeight()
                        .clipToBounds()
                        .background(canvasBackdrop)
                        .testTag("editor_canvas_viewport")
                ) {
                    val vpW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val vpH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                    val page = uiState.page
                    val pageAspect = (page.width / page.height.coerceAtLeast(1f)).coerceIn(0.35f, 3f)

                    val horizPadPx = with(density) { 16.dp.toPx() }
                    val vertPadPx = with(density) { 16.dp.toPx() }
                    val availW = (vpW - horizPadPx * 2f).coerceAtLeast(100f)
                    val availH = (vpH - vertPadPx * 2f).coerceAtLeast(100f)
                    val fitWPx: Float
                    val fitHPx: Float
                    if (uiState.pageNavMode == PageNavMode.PDF_VERTICAL) {
                        // PDF continuous vertical scroll fits comfortably across viewport width
                        fitWPx = availW.coerceAtMost(with(density) { 860.dp.toPx() })
                        fitHPx = fitWPx / pageAspect
                    } else if (availW / availH > pageAspect) {
                        fitHPx = availH
                        fitWPx = fitHPx * pageAspect
                    } else {
                        fitWPx = availW
                        fitHPx = fitWPx / pageAspect
                    }

                    val pageGapPx = with(density) { 20.dp.toPx() }
                    val curZoom by rememberUpdatedState(zoomScale)
                    val curPan by rememberUpdatedState(panOffset)
                    val curFitW by rememberUpdatedState(fitWPx)
                    val curFitH by rememberUpdatedState(fitHPx)
                    val curVpW by rememberUpdatedState(vpW)
                    val curVpH by rememberUpdatedState(vpH)

                    fun screenToPagePdf(screenPos: Offset): Pair<Int, Offset> {
                        val centerX = curVpW / 2f
                        val z = curZoom.coerceAtLeast(0.2f)
                        val contentLocalX = (screenPos.x - centerX - curPan.x) / z + curFitW / 2f
                        val topOriginY = vertPadPx
                        val contentLocalY = (screenPos.y - topOriginY - curPan.y) / z
                        val stride = curFitH + pageGapPx
                        val idx = (contentLocalY / stride).toInt().coerceIn(0, (currentPagesState.size - 1).coerceAtLeast(0))
                        val pg = currentPagesState[idx]
                        val inPageY = contentLocalY - idx * stride
                        return idx to Offset(
                            x = contentLocalX * (pg.width / curFitW.coerceAtLeast(1f)),
                            y = inPageY * (pg.height / curFitH.coerceAtLeast(1f))
                        )
                    }

                    fun screenToPageSingle(screenPos: Offset): Offset {
                        val centerX = curVpW / 2f
                        val centerY = curVpH / 2f
                        val z = curZoom.coerceAtLeast(0.2f)
                        val sheetLocalX = (screenPos.x - centerX - curPan.x) / z + curFitW / 2f
                        val sheetLocalY = (screenPos.y - centerY - curPan.y) / z + curFitH / 2f
                        val pg = currentPageState
                        return Offset(
                            x = sheetLocalX * (pg.width / curFitW.coerceAtLeast(1f)),
                            y = sheetLocalY * (pg.height / curFitH.coerceAtLeast(1f))
                        )
                    }

                    // OUTER STATIC GESTURE RECEIVER (drag-isolated + coalesced samples + 600ms overscroll hold-to-add!)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(uiState.documentId) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    // Requirement #12: Never draw/pan/swipe while dragging/resizing an embedded object!
                                    if (currentObjectGestureActive) {
                                        while (true) {
                                            val ev = awaitPointerEvent()
                                            if (ev.changes.none { it.pressed }) break
                                        }
                                        return@awaitEachGesture
                                    }

                                    val isStylus = down.type == PointerType.Stylus
                                    val canDraw = !currentPalmReject || isStylus || down.type == PointerType.Mouse
                                    val isPdfMode = currentNavMode == PageNavMode.PDF_VERTICAL

                                    val (hitPageIdx, startPageRaw) = if (isPdfMode) {
                                        screenToPagePdf(down.position)
                                    } else {
                                        currentPageIdx to screenToPageSingle(down.position)
                                    }
                                    if (isPdfMode && canDraw) viewModel.setActivePageForGesture(hitPageIdx)

                                    val pg0 = currentPagesState.getOrNull(hitPageIdx) ?: currentPageState
                                    val insideSheet = startPageRaw.x in -16f..(pg0.width + 16f) &&
                                        startPageRaw.y in -16f..(pg0.height + 16f)
                                    val startSnapped = snapPointToRuler(startPageRaw, currentRulerState)

                                    var maxMovePx = 0f
                                    var isTransforming = false
                                    var didHoldSnap = false
                                    var longPressFired = false
                                    val downWallMs = System.currentTimeMillis()
                                    val longPressSlopPx = with(density) { 10.dp.toPx() }
                                    var lastPos = down.position
                                    var lastMovedAt = System.currentTimeMillis()
                                    var prevCentroid = down.position
                                    var prevPinchDist = 0f
                                    var swipeAccumX = 0f
                                    var overscrollPullY = 0f

                                    // Dismiss open context menu on any fresh canvas touch
                                    canvasContextMenu = null

                                    if (canDraw && insideSheet && currentToolState != CanvasTool.TEXT) {
                                        viewModel.beginStrokeOrAction(
                                            pageX = startSnapped.x,
                                            pageY = startSnapped.y,
                                            pressure = down.pressure,
                                            pressureCurve = currentPressureCurve,
                                            isStylus = isStylus,
                                            timeMs = down.uptimeMillis
                                        )
                                    }

                                    while (true) {
                                        val canFireLongPress = !longPressFired && canDraw && insideSheet &&
                                            !isTransforming && maxMovePx < longPressSlopPx &&
                                            currentToolState != CanvasTool.ERASER && currentToolState != CanvasTool.LASSO
                                        val event = if (canFireLongPress) {
                                            val waitMs = (480L - (System.currentTimeMillis() - downWallMs)).coerceAtLeast(1L)
                                            withTimeoutOrNull(waitMs) { awaitPointerEvent() }
                                        } else {
                                            awaitPointerEvent()
                                        }
                                        if (event == null) {
                                            // Stationary long-press fired -> open floating canvas context menu!
                                            longPressFired = true
                                            viewModel.cancelActiveStroke()
                                            canvasContextMenu = down.position to Offset(startPageRaw.x, startPageRaw.y)
                                            while (true) {
                                                val ev2 = awaitPointerEvent()
                                                if (ev2.changes.none { it.pressed }) {
                                                    ev2.changes.forEach { it.consume() }
                                                    break
                                                }
                                                ev2.changes.forEach { it.consume() }
                                            }
                                            break
                                        }
                                        if (currentObjectGestureActive) {
                                            viewModel.cancelActiveStroke()
                                            overscrollActive = false
                                            break
                                        }
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) {
                                            event.changes.forEach { it.consume() }
                                            break
                                        }

                                        // Two-finger pinch zoom / PDF scroll / Horizontal page slide
                                        if (pressed.size >= 2) {
                                            var cx = 0f; var cy = 0f
                                            pressed.forEach { cx += it.position.x; cy += it.position.y }
                                            val centroid = Offset(cx / pressed.size, cy / pressed.size)
                                            val dist = hypot(
                                                pressed[0].position.x - pressed[1].position.x,
                                                pressed[0].position.y - pressed[1].position.y
                                            )
                                            if (!isTransforming) {
                                                isTransforming = true
                                                viewModel.cancelActiveStroke()
                                                prevCentroid = centroid
                                                prevPinchDist = dist
                                                swipeAccumX = 0f
                                                overscrollPullY = 0f
                                            } else if (currentNavMode == PageNavMode.HORIZONTAL_SWIPE && zoomScale <= 1.08f && abs(dist - prevPinchDist) < 18f) {
                                                swipeAccumX += (centroid.x - prevCentroid.x)
                                                if (currentPageIdx == currentPagesState.lastIndex && swipeAccumX < -58f) {
                                                    overscrollActive = true
                                                } else if (overscrollActive) {
                                                    overscrollActive = false
                                                }
                                                prevCentroid = centroid
                                                prevPinchDist = dist
                                            } else if (!currentZoomLocked) {
                                                val oldZoom = zoomScale
                                                if (prevPinchDist > 8f && dist > 8f) {
                                                    zoomScale = (zoomScale * (dist / prevPinchDist)).coerceIn(0.45f, 4.5f)
                                                }
                                                val ratio = if (oldZoom > 0f) zoomScale / oldZoom else 1f
                                                val vpCenter = Offset(curVpW / 2f, if (isPdfMode) vertPadPx else curVpH / 2f)
                                                val newPanX = (centroid.x - vpCenter.x) - ((prevCentroid.x - vpCenter.x) - panOffset.x) * ratio
                                                val newPanY = (centroid.y - vpCenter.y) - ((prevCentroid.y - vpCenter.y) - panOffset.y) * ratio
                                                val maxPanX = (curFitW * zoomScale) * 0.65f + curVpW * 0.25f
                                                val totalDocH = (curFitH + pageGapPx) * currentPagesState.size.coerceAtLeast(1) * zoomScale
                                                val maxPanYUp = if (isPdfMode) -(totalDocH - curVpH * 0.35f).coerceAtLeast(0f) else -((curFitH * zoomScale) * 0.65f + curVpH * 0.25f)
                                                val maxPanYDown = if (isPdfMode) 120f else (curFitH * zoomScale) * 0.65f + curVpH * 0.25f
                                                val clampedY = newPanY.coerceIn(maxPanYUp, maxPanYDown)
                                                if (isPdfMode && newPanY < maxPanYUp - 4f) {
                                                    overscrollPullY += (maxPanYUp - newPanY).coerceAtMost(24f)
                                                    if (overscrollPullY > 44f) overscrollActive = true
                                                } else if (overscrollActive && isPdfMode && newPanY > maxPanYUp + 10f) {
                                                    overscrollPullY = 0f
                                                    overscrollActive = false
                                                }
                                                panOffset = Offset(
                                                    x = newPanX.coerceIn(-maxPanX, maxPanX),
                                                    y = clampedY
                                                )
                                                prevCentroid = centroid
                                                prevPinchDist = dist
                                            }
                                            pressed.forEach { it.consume() }
                                            continue
                                        }

                                        if (isTransforming) {
                                            pressed.forEach { it.consume() }
                                            continue
                                        }

                                        // Single-finger pan when stylus-only mode is active or Text tool is armed
                                        if (!canDraw || !insideSheet || currentToolState == CanvasTool.TEXT) {
                                            val c = pressed.first()
                                            val mv = hypot(c.position.x - down.position.x, c.position.y - down.position.y)
                                            if (mv > maxMovePx) maxMovePx = mv
                                            if (!currentZoomLocked && !canDraw) {
                                                val delta = c.position - c.previousPosition
                                                if (currentNavMode == PageNavMode.HORIZONTAL_SWIPE && zoomScale <= 1.05f) {
                                                    swipeAccumX += delta.x
                                                    if (currentPageIdx == currentPagesState.lastIndex && swipeAccumX < -58f) {
                                                        overscrollActive = true
                                                    } else if (overscrollActive) {
                                                        overscrollActive = false
                                                    }
                                                } else {
                                                    val maxPanX = (curFitW * zoomScale) * 0.65f + curVpW * 0.25f
                                                    val totalDocH = (curFitH + pageGapPx) * currentPagesState.size.coerceAtLeast(1) * zoomScale
                                                    val minY = if (isPdfMode) -(totalDocH - curVpH * 0.35f).coerceAtLeast(0f) else -((curFitH * zoomScale) * 0.65f + curVpH * 0.25f)
                                                    val maxY = if (isPdfMode) 120f else (curFitH * zoomScale) * 0.65f + curVpH * 0.25f
                                                    val nextY = panOffset.y + delta.y
                                                    if (isPdfMode && nextY < minY - 4f && delta.y < 0f) {
                                                        overscrollPullY += -delta.y
                                                        if (overscrollPullY > 44f) overscrollActive = true
                                                    } else if (overscrollActive && isPdfMode && delta.y > 6f) {
                                                        overscrollPullY = 0f
                                                        overscrollActive = false
                                                    }
                                                    panOffset = Offset(
                                                        (panOffset.x + delta.x).coerceIn(-maxPanX, maxPanX),
                                                        nextY.coerceIn(minY, maxY)
                                                    )
                                                }
                                            }
                                            pressed.forEach { it.consume() }
                                            continue
                                        }

                                        val change = pressed.firstOrNull { it.id == down.id } ?: pressed.first()
                                        // Ultra-smooth coalesced historical samples (zero ViewModel setState!)
                                        change.historical.forEach { h ->
                                            val hPageRaw = if (isPdfMode) screenToPagePdf(h.position).second else screenToPageSingle(h.position)
                                            val hSnapped = snapPointToRuler(hPageRaw, currentRulerState)
                                            viewModel.moveStrokeOrAction(
                                                pageX = hSnapped.x,
                                                pageY = hSnapped.y,
                                                // Compose 1.7 HistoricalChange exposes only time + position,
                                                // so pressure/device type come from the enclosing event.
                                                pressure = change.pressure,
                                                pressureCurve = currentPressureCurve,
                                                isStylus = change.type == PointerType.Stylus,
                                                timeMs = h.uptimeMillis
                                            )
                                        }

                                        val stepMove = hypot(change.position.x - lastPos.x, change.position.y - lastPos.y)
                                        val moveFromStart = hypot(change.position.x - down.position.x, change.position.y - down.position.y)
                                        if (moveFromStart > maxMovePx) maxMovePx = moveFromStart
                                        if (stepMove > 3f) {
                                            lastPos = change.position
                                            lastMovedAt = System.currentTimeMillis()
                                            if (!didHoldSnap) didHoldSnap = false
                                        } else if (!didHoldSnap && maxMovePx > 24f && System.currentTimeMillis() - lastMovedAt > 360L) {
                                            didHoldSnap = viewModel.tryAutoSnapActiveStroke()
                                        }

                                        val curRaw = if (isPdfMode) screenToPagePdf(change.position).second else screenToPageSingle(change.position)
                                        val pagePos = snapPointToRuler(curRaw, currentRulerState)
                                        viewModel.moveStrokeOrAction(
                                            pageX = pagePos.x,
                                            pageY = pagePos.y,
                                            pressure = change.pressure,
                                            pressureCurve = currentPressureCurve,
                                            isStylus = change.type == PointerType.Stylus,
                                            timeMs = change.uptimeMillis
                                        )
                                        pressed.forEach { it.consume() }
                                    }

                                    // Release any incomplete overscroll hold
                                    val didAutoAdd = overscrollTriggered
                                    overscrollActive = false

                                    if (longPressFired) return@awaitEachGesture

                                    // Check horizontal swipe flip on release (unless hold-to-add fired)
                                    if (!didAutoAdd && currentNavMode == PageNavMode.HORIZONTAL_SWIPE && abs(swipeAccumX) > 90f) {
                                        if (swipeAccumX < 0f && currentPageIdx < currentPagesState.lastIndex) {
                                            viewModel.switchPage(currentPageIdx + 1)
                                        } else if (swipeAccumX > 0f && currentPageIdx > 0) {
                                            viewModel.switchPage(currentPageIdx - 1)
                                        }
                                    }

                                    if (canDraw && insideSheet && !isTransforming) {
                                        val isTap = maxMovePx < with(density) { 9.dp.toPx() }
                                        if (currentToolState == CanvasTool.TEXT) {
                                            if (isTap) {
                                                viewModel.spawnInlineTextBoxAt(startSnapped.x, startSnapped.y)
                                            }
                                        } else if (isTap && currentToolState != CanvasTool.ERASER && currentToolState != CanvasTool.PEN && currentToolState != CanvasTool.HIGHLIGHTER) {
                                            viewModel.cancelActiveStroke()
                                            if (currentActiveInlineTextId != null) viewModel.commitInlineTextBox()
                                            viewModel.onCanvasTap(startPageRaw.x, startPageRaw.y)
                                        } else {
                                            if (isTap && currentActiveInlineTextId != null) viewModel.commitInlineTextBox()
                                            viewModel.endStrokeOrAction()
                                        }
                                    } else if (currentActiveInlineTextId != null && maxMovePx < with(density) { 9.dp.toPx() }) {
                                        viewModel.commitInlineTextBox()
                                    }
                                }
                            }
                    ) {
                        val fitWDp = with(density) { fitWPx.toDp() }
                        val fitHDp = with(density) { fitHPx.toDp() }

                        if (uiState.pageNavMode == PageNavMode.PDF_VERTICAL) {
                            // Continuous Vertical PDF Stack — unbounded top-aligned height fixes sticky top / input offset!
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                                    .padding(top = 16.dp)
                                    .graphicsLayer {
                                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    },
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                uiState.pages.forEachIndexed { idx, pg ->
                                    val zCache = getOrCreateZoneCache(idx, pg)
                                    val visRect = computeVisiblePageRect(
                                        page = pg,
                                        pageIndex = idx,
                                        zoomScale = zoomScale,
                                        panOffset = panOffset,
                                        vpW = vpW,
                                        vpH = vpH,
                                        fitWPx = fitWPx,
                                        fitHPx = fitHPx,
                                        vertPadPx = vertPadPx,
                                        pageGapPx = pageGapPx,
                                        isPdfMode = true
                                    )
                                    NotePageSheetContent(
                                        page = pg,
                                        isActivePage = idx == uiState.currentPageIndex,
                                        pageIndex = idx,
                                        fitWPx = fitWPx,
                                        fitHPx = fitHPx,
                                        uiState = uiState,
                                        zoneCache = zCache,
                                        liveInk = viewModel.liveInk,
                                        visiblePageRect = visRect,
                                        marchingAntsPhase = marchingAntsPhase,
                                        magicNowMs = magicNowMs,
                                        onObjectGestureActiveChanged = { active -> isObjectGestureActive = active },
                                        onSelectSingleEmbed = viewModel::selectSingleEmbed,
                                        onSelectSingleTextBox = viewModel::selectSingleTextBox,
                                        onMoveSelectionStart = viewModel::snapshotForSelectionDrag,
                                        onMoveSelection = viewModel::moveSelection,
                                        isLassoResizeActive = isLassoResizeActive,
                                        onScaleSelectionFromAnchor = viewModel::scaleSelectionFromAnchor,
                                        onMoveImage = viewModel::moveImageEmbed,
                                        onMoveTextBox = viewModel::moveTextBox,
                                        onResizeTextBox = viewModel::resizeTextBox,
                                        onUpdateInlineText = viewModel::updateInlineTextBoxText,
                                        onStartInlineEditTextBox = viewModel::startInlineEditing,
                                        onCommitInlineTextBox = viewModel::commitInlineTextBox,
                                        onDeleteTextBox = viewModel::deleteTextBox,
                                        onUpdateTextBoxStyle = { id, sz, bold -> viewModel.updateTextBoxStyle(id, fontSizeSp = sz, isBold = bold) },
                                        onEditTextBox = viewModel::openEditTextBox,
                                        onToggleAudio = { viewModel.playOrPauseAudio(it) },
                                        onResizeAudio = viewModel::resizeAudioEmbed,
                                        onOpenWebClip = { url -> viewModel.openBrowserUrl(url, BrowserPresentationMode.FLOATING) },
                                        onMoveWebClip = viewModel::moveWebClip,
                                        onMoveGlb = viewModel::moveGlbEmbed,
                                        onResizeGlb = viewModel::resizeGlbEmbed,
                                        onInspectGlb = viewModel::openGlbInspect,
                                        resolveVideoFile = viewModel::resolveVideoFile,
                                        onMoveVideo = viewModel::moveVideoEmbed,
                                        onResizeVideo = viewModel::resizeVideoEmbed,
                                        onDeleteVideo = viewModel::removeVideoEmbed,
                                        onMoveRuler = viewModel::moveRuler,
                                        onRotateRuler = viewModel::rotateRuler,
                                        onCloseRuler = viewModel::toggleRuler,
                                        modifier = Modifier.requiredSize(fitWDp, fitHDp)
                                    )
                                }
                            }
                        } else {
                            // Horizontal Swipe / Single Page Centered Sheet — strictly size-locked (fixes squeeze bug #16!)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = zoomScale
                                        scaleY = zoomScale
                                        translationX = panOffset.x
                                        translationY = panOffset.y
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier.width(fitWDp).height(fitHDp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedContent(
                                        targetState = uiState.currentPageIndex,
                                        transitionSpec = {
                                            if (targetState > initialState) {
                                                (slideInHorizontally { it / 2 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 2 } + fadeOut())
                                            } else {
                                                (slideInHorizontally { -it / 2 } + fadeIn()) togetherWith (slideOutHorizontally { it / 2 } + fadeOut())
                                            }
                                        },
                                        label = "horizontal_page_slide"
                                    ) { idx ->
                                        val pg = uiState.pages.getOrNull(idx) ?: page
                                        val zCache = getOrCreateZoneCache(idx, pg)
                                        val visRect = computeVisiblePageRect(
                                            page = pg,
                                            pageIndex = idx,
                                            zoomScale = zoomScale,
                                            panOffset = panOffset,
                                            vpW = vpW,
                                            vpH = vpH,
                                            fitWPx = fitWPx,
                                            fitHPx = fitHPx,
                                            vertPadPx = vertPadPx,
                                            pageGapPx = pageGapPx,
                                            isPdfMode = false
                                        )
                                        NotePageSheetContent(
                                            page = pg,
                                            isActivePage = idx == uiState.currentPageIndex,
                                            pageIndex = idx,
                                            fitWPx = fitWPx,
                                            fitHPx = fitHPx,
                                            uiState = uiState,
                                            zoneCache = zCache,
                                            liveInk = viewModel.liveInk,
                                            visiblePageRect = visRect,
                                            marchingAntsPhase = marchingAntsPhase,
                                            magicNowMs = magicNowMs,
                                            onObjectGestureActiveChanged = { active -> isObjectGestureActive = active },
                                            onSelectSingleEmbed = viewModel::selectSingleEmbed,
                                            onSelectSingleTextBox = viewModel::selectSingleTextBox,
                                            onMoveSelectionStart = viewModel::snapshotForSelectionDrag,
                                            onMoveSelection = viewModel::moveSelection,
                                            isLassoResizeActive = isLassoResizeActive,
                                            onScaleSelectionFromAnchor = viewModel::scaleSelectionFromAnchor,
                                            onMoveImage = viewModel::moveImageEmbed,
                                            onMoveTextBox = viewModel::moveTextBox,
                                            onResizeTextBox = viewModel::resizeTextBox,
                                            onUpdateInlineText = viewModel::updateInlineTextBoxText,
                                            onStartInlineEditTextBox = viewModel::startInlineEditing,
                                            onCommitInlineTextBox = viewModel::commitInlineTextBox,
                                            onDeleteTextBox = viewModel::deleteTextBox,
                                            onUpdateTextBoxStyle = { id, sz, bold -> viewModel.updateTextBoxStyle(id, fontSizeSp = sz, isBold = bold) },
                                            onEditTextBox = viewModel::openEditTextBox,
                                            onToggleAudio = { viewModel.playOrPauseAudio(it) },
                                            onResizeAudio = viewModel::resizeAudioEmbed,
                                            onOpenWebClip = { url -> viewModel.openBrowserUrl(url, BrowserPresentationMode.FLOATING) },
                                            onMoveWebClip = viewModel::moveWebClip,
                                            onMoveGlb = viewModel::moveGlbEmbed,
                                            onResizeGlb = viewModel::resizeGlbEmbed,
                                            onInspectGlb = viewModel::openGlbInspect,
                                            resolveVideoFile = viewModel::resolveVideoFile,
                                            onMoveVideo = viewModel::moveVideoEmbed,
                                            onResizeVideo = viewModel::resizeVideoEmbed,
                                            onDeleteVideo = viewModel::removeVideoEmbed,
                                            onMoveRuler = viewModel::moveRuler,
                                            onRotateRuler = viewModel::rotateRuler,
                                            onCloseRuler = viewModel::toggleRuler,
                                            modifier = Modifier.requiredSize(fitWDp, fitHDp)
                                        )
                                    }
                                }
                            }
                        }

                        // Sleek 600ms Hold-to-Add-Page Overscroll Indicator Pill (appears strictly while holding!)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = overscrollHoldProgress > 0.02f,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(if (uiState.pageNavMode == PageNavMode.PDF_VERTICAL) Alignment.BottomCenter else Alignment.CenterEnd)
                                .padding(if (uiState.pageNavMode == PageNavMode.PDF_VERTICAL) 20.dp else 14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF10151E).copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, palette.sageActive.copy(alpha = 0.65f)),
                                shadowElevation = 12.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Hold to add page",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = Color(0xFFF3F4F6)
                                    )
                                    LinearProgressIndicator(
                                        progress = { overscrollHoldProgress },
                                        color = palette.sageActive,
                                        trackColor = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier.width(120.dp).height(4.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }

                    // ==================== CORNER HUD PILLS (strictly inside viewport!) ====================
                    // Top-Left: Zoom % + Lock pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF0B0E14).copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp).testTag("zoom_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 2.dp)
                        ) {
                            Text(
                                text = "${(zoomScale * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily, fontSize = 12.sp),
                                color = Color(0xFFF5F5F7),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { zoomScale = 1f; panOffset = Offset.Zero }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("zoom_reset_button")
                            )
                            IconButton(onClick = { zoomLocked = !zoomLocked }, modifier = Modifier.testTag("zoom_lock_toggle")) {
                                Icon(
                                    if (zoomLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                    contentDescription = if (zoomLocked) "Unlock zoom" else "Lock zoom",
                                    tint = if (zoomLocked) palette.sageActive else Color(0xFFD3D9E2),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Top-Right: Page Switcher + Mode Switcher Popover
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)) {
                        val pageCount = uiState.pages.size
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0B0E14).copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.testTag("page_counter_pill")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.switchPage(uiState.currentPageIndex - 1) },
                                    enabled = uiState.currentPageIndex > 0,
                                    modifier = Modifier.testTag("page_prev_button")
                                ) {
                                    Text("<", color = if (uiState.currentPageIndex > 0) Color.White else Color(0xFF5A6270), fontFamily = VellumMonoFamily)
                                }
                                Text(
                                    text = "${uiState.currentPageIndex + 1}/$pageCount",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily, fontSize = 12.sp),
                                    color = Color(0xFFF5F5F7),
                                    modifier = Modifier.clickable { showThumbnailsSheet = true }.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { viewModel.switchPage(uiState.currentPageIndex + 1) },
                                    enabled = uiState.currentPageIndex < pageCount - 1,
                                    modifier = Modifier.testTag("page_next_button")
                                ) {
                                    Text(">", color = if (uiState.currentPageIndex < pageCount - 1) Color.White else Color(0xFF5A6270), fontFamily = VellumMonoFamily)
                                }
                                IconButton(
                                    onClick = { showNavModePopover = true },
                                    modifier = Modifier.testTag("page_nav_mode_button")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.pageNavMode == PageNavMode.PDF_VERTICAL) Icons.Outlined.ViewAgenda else Icons.Outlined.SwipeLeft,
                                        contentDescription = "Page scroll mode",
                                        tint = Color(0xFF60A5FA),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (showNavModePopover) {
                            FrostedAnchoredPopover(
                                onDismiss = { showNavModePopover = false },
                                accentColor = Color(0xFF60A5FA),
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, 52),
                                widthDp = 230.dp
                            ) {
                                Text("Page Navigation Mode", style = MaterialTheme.typography.labelLarge, color = palette.primaryInk)
                                Spacer(Modifier.height(6.dp))
                                PageNavMode.entries.forEach { mode ->
                                    val active = uiState.pageNavMode == mode
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) palette.sageChipBg else Color.Transparent)
                                            .clickable {
                                                viewModel.setPageNavMode(mode)
                                                zoomScale = 1f
                                                panOffset = Offset.Zero
                                                showNavModePopover = false
                                            }
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(mode.label, style = MaterialTheme.typography.labelMedium, color = palette.primaryInk)
                                    }
                                }
                            }
                        }
                    }

                    // Long-Press Canvas Frosted Context Menu (pin Voice Note right here!)
                    canvasContextMenu?.let { (screenPos, pagePos) ->
                        val menuW = with(density) { 206.dp.toPx() }
                        val menuH = with(density) { 188.dp.toPx() }
                        val mx = screenPos.x.coerceIn(with(density) { 8.dp.toPx() }, (vpW - menuW - with(density) { 8.dp.toPx() }).coerceAtLeast(8f))
                        val my = screenPos.y.coerceIn(with(density) { 52.dp.toPx() }, (vpH - menuH - with(density) { 8.dp.toPx() }).coerceAtLeast(52f))
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null,
                                    onClick = { canvasContextMenu = null }
                                )
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (palette.isDark) Color(0xFF141A24).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.97f),
                                border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.42f)),
                                shadowElevation = 18.dp,
                                modifier = Modifier
                                    .offset { IntOffset(mx.roundToInt(), my.roundToInt()) }
                                    .width(206.dp)
                                    .testTag("canvas_context_menu")
                            ) {
                                Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    SplitMenuRow(Icons.Outlined.Mic, "Record Voice Here", AccentTerracottaPrimary) {
                                        canvasContextMenu = null
                                        startVoiceRecordingWithPermission(pagePos.x to pagePos.y)
                                    }
                                    SplitMenuRow(Icons.Outlined.TextFields, "Add Text Box") {
                                        canvasContextMenu = null
                                        viewModel.spawnInlineTextBoxAt(pagePos.x, pagePos.y)
                                    }
                                    SplitMenuRow(Icons.Outlined.AddPhotoAlternate, "Insert Image") {
                                        canvasContextMenu = null
                                        canvasImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                    SplitMenuRow(Icons.Outlined.ViewAgenda, "Insert Video") {
                                        canvasContextMenu = null
                                        canvasVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    }
                                    if (uiState.hasClipboard) {
                                        SplitMenuRow(Icons.Outlined.ContentPaste, "Paste Here", palette.sageActive) {
                                            canvasContextMenu = null
                                            viewModel.pasteClipboard()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Lasso Floating Action Bar anchored directly ABOVE the selection bounding box!
                    if (uiState.hasSelection) {
                        val selBounds = computeSelectionBounds(page, uiState)
                        val selectedImageId = uiState.page.embeds
                            .filterIsInstance<VlmEmbed.ImageEmbed>()
                            .firstOrNull { it.id in uiState.selectedEmbedIds }?.id
                        val singleSelectedTextBox = if (uiState.selectionCount == 1 && uiState.selectedTextBoxIds.size == 1) {
                            uiState.page.textBoxes.firstOrNull { it.id in uiState.selectedTextBoxIds }
                        } else null

                        val estBarW = with(density) { 360.dp.toPx().coerceAtMost((vpW - 20f).coerceAtLeast(180f)) }
                        val barH = with(density) { 50.dp.toPx() }
                        val padEdge = with(density) { 8.dp.toPx() }
                        val topSafe = with(density) { 54.dp.toPx() }
                        val barOffset = if (selBounds != null) {
                            val sx = fitWPx / page.width.coerceAtLeast(1f)
                            val sy = fitHPx / page.height.coerceAtLeast(1f)
                            val centerScreenX: Float
                            val topScreenY: Float
                            if (uiState.pageNavMode == PageNavMode.PDF_VERTICAL) {
                                val stride = fitHPx + pageGapPx
                                val localX = selBounds.center.x * sx
                                val localTopY = uiState.currentPageIndex * stride + selBounds.top * sy
                                centerScreenX = vpW / 2f + panOffset.x + (localX - fitWPx / 2f) * zoomScale
                                topScreenY = vertPadPx + panOffset.y + localTopY * zoomScale
                            } else {
                                val localX = selBounds.center.x * sx
                                val localTopY = selBounds.top * sy
                                centerScreenX = vpW / 2f + panOffset.x + (localX - fitWPx / 2f) * zoomScale
                                topScreenY = vpH / 2f + panOffset.y + (localTopY - fitHPx / 2f) * zoomScale
                            }
                            IntOffset(
                                x = (centerScreenX - estBarW / 2f).coerceIn(padEdge, (vpW - estBarW - padEdge).coerceAtLeast(padEdge)).roundToInt(),
                                y = (topScreenY - barH - with(density) { 10.dp.toPx() }).coerceIn(topSafe, (vpH - barH - padEdge).coerceAtLeast(topSafe)).roundToInt()
                            )
                        } else {
                            IntOffset(
                                x = ((vpW - estBarW) / 2f).coerceAtLeast(padEdge).roundToInt(),
                                y = (vpH - barH - with(density) { 16.dp.toPx() }).coerceAtLeast(topSafe).roundToInt()
                            )
                        }

                        Box(
                            modifier = Modifier
                                .offset { barOffset }
                                .zIndex(15f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF141923).copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, palette.sageActive.copy(alpha = 0.62f)),
                                shadowElevation = 18.dp,
                                modifier = Modifier.testTag("lasso_floating_action_bar")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        "${uiState.selectionCount} sel",
                                        color = palette.sageActive,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 11.sp),
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    // Direct Resize handle toggle (replaces old - / + buttons!)
                                    IconButton(
                                        onClick = { isLassoResizeActive = !isLassoResizeActive },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (isLassoResizeActive) Color(0xFF3B82F6).copy(alpha = 0.35f) else Color.Transparent)
                                            .testTag("lasso_resize_toggle")
                                    ) {
                                        Icon(
                                            Icons.Outlined.OpenInFull,
                                            "Toggle resize corner handle",
                                            tint = if (isLassoResizeActive) Color(0xFF60A5FA) else Color.White,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    if (singleSelectedTextBox != null) {
                                        IconButton(onClick = { viewModel.startInlineEditing(singleSelectedTextBox.id) }) {
                                            Icon(Icons.Outlined.Edit, "Edit text inline", tint = Color(0xFF60A5FA), modifier = Modifier.size(17.dp))
                                        }
                                    }
                                    if (selectedImageId != null) {
                                        IconButton(onClick = { viewModel.openCropImage(selectedImageId) }) {
                                            Icon(Icons.Outlined.Crop, "Crop or resize image", tint = Color(0xFF60A5FA), modifier = Modifier.size(17.dp))
                                        }
                                    }
                                    IconButton(onClick = viewModel::copySelection) {
                                        Icon(Icons.Outlined.ContentCopy, "Copy", tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = viewModel::cutSelection) {
                                        Icon(Icons.Outlined.ContentCut, "Cut", tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = viewModel::duplicateSelection) {
                                        Icon(Icons.Outlined.Add, "Duplicate", tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                    if (uiState.hasClipboard) {
                                        IconButton(onClick = viewModel::pasteClipboard) {
                                            Icon(Icons.Outlined.ContentPaste, "Paste", tint = palette.sageActive, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                    if (uiState.selectionCount >= 2 || uiState.isSelectionGrouped) {
                                        IconButton(onClick = {
                                            if (uiState.isSelectionGrouped) viewModel.ungroupSelection() else viewModel.groupSelection()
                                        }) {
                                            Icon(
                                                Icons.Outlined.GroupWork,
                                                if (uiState.isSelectionGrouped) "Ungroup" else "Group",
                                                tint = if (uiState.isSelectionGrouped) Color(0xFFFDE047) else Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { showLassoColorPicker = !showLassoColorPicker }) {
                                        Icon(Icons.Outlined.Palette, "Change color", tint = Color(0xFF93C5FD), modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = viewModel::bringSelectionForward) {
                                        Icon(Icons.Outlined.FlipToFront, "Bring forward", tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = viewModel::sendSelectionBackward) {
                                        Icon(Icons.Outlined.FlipToBack, "Send back", tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = viewModel::deleteSelection) {
                                        Icon(Icons.Outlined.DeleteOutline, "Delete", tint = AccentTerracottaPrimary, modifier = Modifier.size(17.dp))
                                    }
                                    IconButton(onClick = viewModel::clearSelection) {
                                        Icon(Icons.Outlined.Close, "Done", tint = Color.White, modifier = Modifier.size(17.dp))
                                    }
                                }
                            }
                            if (showLassoColorPicker) {
                                ColorGradientPickerPopover(
                                    currentHex = uiState.penColorHex,
                                    recentColors = settings.recentColors,
                                    onColorSelected = { hex ->
                                        viewModel.recolorSelection(hex)
                                        recordRecentColor(hex)
                                    },
                                    onDismiss = { showLassoColorPicker = false },
                                    offset = IntOffset(0, 52)
                                )
                            }
                        }
                    }

                    // Compact Paste chip when clipboard has cut content and nothing is currently selected
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !uiState.hasSelection && uiState.hasClipboard,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF141923).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, palette.sageActive.copy(alpha = 0.65f)),
                            shadowElevation = 10.dp,
                            modifier = Modifier.clickable(onClick = viewModel::pasteClipboard).testTag("clipboard_paste_pill")
                        ) {
                            Row(
                                modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.ContentPaste, "Paste cut selection", tint = palette.sageActive, modifier = Modifier.size(17.dp))
                                Text("Paste", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }

                    // Live recording pill ONLY while actively recording (saved clips stay permanently directly on canvas!)
                    if (uiState.isRecording) {
                        Box(modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)) {
                            LiveFluidRecorderPill(
                                elapsedMs = uiState.recordingElapsedMs,
                                peaks = uiState.liveWaveformPeaks,
                                liveAmp = uiState.liveAmplitude,
                                onStop = viewModel::stopRecording
                            )
                        }
                    }

                    // Transient status pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.statusMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.sageChipBg,
                            border = BorderStroke(1.dp, palette.sageBorder)
                        ) {
                            Text(
                                text = uiState.statusMessage ?: "",
                                color = palette.primaryInk,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Variable Draggable Split Divider + Right Pane when NOT swapped
                if (isSplit && !swapped) {
                    splitDividerContent()
                    secondaryPaneContent()
                }
            }

            // Floating Draggable + Resizable Browser Window overlay
            if (uiState.browserMode == BrowserPresentationMode.FLOATING) {
                FloatingBrowserWindow(
                    initialUrl = uiState.browserUrl,
                    maxWidthPx = totalWPx,
                    maxHeightPx = totalHPx,
                    onSwitchToSplit = { viewModel.setBrowserMode(BrowserPresentationMode.SPLIT) },
                    onInsertWebClip = { t, u -> viewModel.insertWebClip(t, u) },
                    onClose = { viewModel.setBrowserMode(BrowserPresentationMode.HIDDEN) }
                )
            }
        }
    }

    // ==================== FLOATING FROSTED DIALOGS ====================
    if (showThumbnailsSheet) {
        PageThumbnailsBottomSheet(
            pages = uiState.pages,
            currentIndex = uiState.currentPageIndex,
            loadedBitmaps = uiState.loadedBitmaps,
            onSelectPage = viewModel::switchPage,
            onAddPage = viewModel::addPage,
            onDuplicatePage = viewModel::duplicatePage,
            onDeletePage = viewModel::deletePage,
            onDismiss = { showThumbnailsSheet = false }
        )
    }

    if (showLayersSheet) {
        LayersPanelBottomSheet(
            layers = uiState.page.layers,
            activeLayerId = uiState.activeLayerId,
            onSelectLayer = viewModel::selectLayer,
            onAddLayer = viewModel::addLayer,
            onToggleVisibility = viewModel::toggleLayerVisibility,
            onToggleLock = viewModel::toggleLayerLock,
            onChangeOpacity = viewModel::setLayerOpacity,
            onMoveLayer = viewModel::moveLayer,
            onDeleteLayer = viewModel::deleteLayer,
            onDismiss = { showLayersSheet = false }
        )
    }

    if (showRecordingsManager) {
        RecordingsManagerDialog(
            pages = uiState.pages,
            playingAudioId = uiState.playingAudioId,
            isRecording = uiState.isRecording,
            onStartRecording = { startVoiceRecordingWithPermission(null) },
            onStopRecording = viewModel::stopRecording,
            onTogglePlay = { viewModel.playOrPauseAudio(it) },
            onJumpTo = viewModel::jumpToRecording,
            onDelete = viewModel::deleteAudioById,
            onDismiss = { showRecordingsManager = false }
        )
    }

    if (showCustomizeToolbar) {
        CustomizeToolbarDialog(
            config = settings.toolbarConfig,
            onSave = onSaveToolbarConfig,
            onDismiss = { showCustomizeToolbar = false }
        )
    }

    if (showTemplateSheet) {
        TemplateBuilderBottomSheet(
            currentTitle = uiState.title,
            currentPage = uiState.page,
            customTemplates = uiState.customTemplates,
            onApplyBuiltIn = { title, tpl, spacing, pHex, lHex, lOp, margin, cfg ->
                viewModel.updateTitle(title)
                viewModel.applyTemplateStyle(tpl, spacing, pHex, lHex, lOp, margin, cfg)
            },
            onApplyCustom = { tpl ->
                viewModel.applyCustomTemplate(tpl)
                showTemplateSheet = false
            },
            onSaveCustom = viewModel::saveCustomTemplate,
            onDeleteCustom = viewModel::deleteCustomTemplate,
            onImportBackgroundImage = {
                templateBgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onClearBackgroundImage = viewModel::clearBackgroundImage,
            onApplyPageSize = viewModel::applyPageDimensions,
            onToggleOrientation = viewModel::togglePageOrientation,
            onSetCanvasMode = viewModel::setCanvasMode,
            onDismiss = { showTemplateSheet = false }
        )
    }

    if (uiState.showNewTextBoxSheet) {
        TextBoxEditorBottomSheet(
            existing = uiState.editingTextBox,
            defaultColorHex = uiState.penColorHex,
            onSave = viewModel::saveTextBox,
            onDelete = uiState.editingTextBox?.let { tb -> { viewModel.deleteTextBox(tb.id) } },
            onDismiss = viewModel::dismissTextBoxSheet
        )
    }

    uiState.cropTargetImageId?.let { targetId ->
        val imgEmbed = uiState.page.embeds.filterIsInstance<VlmEmbed.ImageEmbed>().firstOrNull { it.id == targetId }
        if (imgEmbed != null) {
            ImageCropFloatingDialog(
                embed = imgEmbed,
                bitmap = uiState.loadedBitmaps[imgEmbed.assetFile],
                onApply = { l, t, r, b, rot, sf -> viewModel.applyImageCrop(imgEmbed.id, l, t, r, b, rot, sf) },
                onDismiss = viewModel::closeCropImage
            )
        }
    }

    if (showPenSettingsSheet) {
        StudioSheetShell(onDismiss = { showPenSettingsSheet = false }, accentColor = palette.sageActive) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Pen & Touch Settings", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily), color = palette.primaryInk)
                Text("Stroke Width (${uiState.strokeWidth.roundToInt()})", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                Slider(
                    value = uiState.strokeWidth,
                    onValueChange = viewModel::setStrokeWidth,
                    valueRange = 1.5f..28f,
                    colors = SliderDefaults.colors(thumbColor = palette.sageActive, activeTrackColor = palette.sageAccent)
                )
                Text("Calligraphy Nib Angle (${uiState.nibAngleDeg.roundToInt()}°)", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                Slider(
                    value = uiState.nibAngleDeg,
                    onValueChange = viewModel::setNibAngleDeg,
                    valueRange = 0f..90f,
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFD99B52), activeTrackColor = Color(0xFFD99B52))
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Stylus-Only Mode (Palm Rejection)", style = MaterialTheme.typography.labelLarge, color = palette.primaryInk)
                        Text("Turn OFF so finger & all touches draw immediately.", style = MaterialTheme.typography.bodySmall, color = palette.secondaryInk)
                    }
                    Switch(checked = settings.palmRejection, onCheckedChange = onSetPalmRejection, modifier = Modifier.testTag("stylus_only_switch"))
                }
            }
        }
    }

    if (showInsert3dSheet) {
        StudioSheetShell(onDismiss = { showInsert3dSheet = false }, accentColor = Color(0xFF818CF8)) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Insert 3D Model (.glb)", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily), color = palette.primaryInk)
                OutlinedButton(
                    onClick = {
                        showInsert3dSheet = false
                        glbPickerLauncher.launch(arrayOf("model/gltf-binary", "application/octet-stream", "*/*"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.FileOpen, null, tint = palette.sageActive, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick .glb File", color = palette.primaryInk)
                }
                BundledGlbPreset.entries.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                showInsert3dSheet = false
                                viewModel.insertBundledGlb(preset)
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.ViewInAr, null, tint = palette.sageActive, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(preset.displayLabel, style = MaterialTheme.typography.titleSmall, color = palette.primaryInk, modifier = Modifier.weight(1f))
                        Text("Insert", style = MaterialTheme.typography.labelLarge, color = palette.sageActive)
                    }
                }
            }
        }
    }

    val inspectGlb = uiState.selectedGlbEmbed
    if (inspectGlb != null) {
        val mesh = uiState.loadedGlbMeshes[inspectGlb.id]
        Inspect3dSheetCompact(
            embed = inspectGlb,
            mesh = mesh,
            onTransformChange = { yaw, pitch, z -> viewModel.updateGlbTransform(inspectGlb.id, yaw, pitch, z) },
            onRemove = { viewModel.removeGlbEmbed(inspectGlb.id) },
            onDismiss = {
                viewModel.saveNote()
                viewModel.closeGlbInspect()
            }
        )
    }
}

@Composable
private fun SplitMenuRow(
    icon: ImageVector,
    label: String,
    tintOverride: Color? = null,
    onClick: () -> Unit
) {
    val palette = VellumTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tintOverride ?: palette.secondaryInk, modifier = Modifier.size(17.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tintOverride ?: palette.primaryInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SecondaryNoteReadOnlyPane(
    title: String,
    pages: List<VlmPageJson>,
    loadedBitmaps: Map<String, android.graphics.Bitmap>,
    onSwapSplit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    Column(
        modifier = modifier
            .background(if (palette.isDark) Color(0xFF0A0D12) else Color(0xFFE5EAF2))
            .testTag("secondary_note_split_pane")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(if (palette.isDark) Color(0xFF141A24) else Color(0xFFF8FAFC))
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Outlined.Description, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = EditorialSerifFamily),
                color = palette.primaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSwapSplit) {
                Icon(Icons.Outlined.SwapHoriz, "Swap panes", tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, "Close split note", tint = palette.secondaryInk, modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider(color = palette.cardBorder.copy(alpha = 0.5f))
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            pages.forEach { pg ->
                val aspect = (pg.width / pg.height.coerceAtLeast(1f)).coerceIn(0.4f, 2.5f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .shadow(8.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    val bgBmp = pg.bgImageAsset?.let { loadedBitmaps[it] }
                    if (bgBmp != null) {
                        val cs = when (pg.templateConfig?.bgFitMode ?: VlmBgFitMode.COVER) {
                            VlmBgFitMode.COVER -> ContentScale.Crop
                            VlmBgFitMode.CONTAIN -> ContentScale.Fit
                            VlmBgFitMode.STRETCH -> ContentScale.FillBounds
                        }
                        Image(
                            bitmap = bgBmp.asImageBitmap(),
                            contentDescription = "Split note background",
                            contentScale = cs,
                            alpha = (pg.templateConfig?.bgOpacity ?: 1f).coerceIn(0.15f, 1f),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sx = size.width / pg.width.coerceAtLeast(1f)
                        val sy = size.height / pg.height.coerceAtLeast(1f)
                        if (bgBmp == null) {
                            drawPageTemplateStyled(pg, sx, sy)
                        }
                        pg.strokes.forEach { stroke ->
                            drawRealisticStroke(stroke, sx, sy)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveActionIcon(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    tintOverride: Color? = null
) {
    val palette = VellumTheme.palette
    val bgColor = if (selected) (tintOverride ?: palette.sageActive).copy(alpha = 0.2f) else Color.Transparent
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = when {
                !enabled -> palette.mutedInk.copy(alpha = 0.35f)
                tintOverride != null -> tintOverride
                selected -> palette.sageActive
                else -> palette.secondaryInk
            },
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun LiveFluidRecorderPill(
    elapsedMs: Long,
    peaks: List<Float>,
    liveAmp: Float,
    onStop: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "live_rec_glow")
    val dotScale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rec_dot_scale"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF141013).copy(alpha = 0.94f),
        border = BorderStroke(1.dp, AccentTerracottaPrimary.copy(alpha = 0.75f)),
        shadowElevation = 12.dp,
        modifier = Modifier.clickable(onClick = onStop).testTag("live_voice_recorder_card")
    ) {
        Row(
            modifier = Modifier.height(48.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer { scaleX = dotScale; scaleY = dotScale }
                    .clip(CircleShape)
                    .background(AccentTerracottaPrimary)
            )
            Icon(Icons.Outlined.Stop, "Stop recording", tint = AccentTerracottaPrimary, modifier = Modifier.size(18.dp))
            FluidVoiceWaveform(
                peaks = peaks,
                liveAmplitude = liveAmp,
                isLive = true,
                progressFraction = 1f,
                activeColor = AccentTerracottaPrimary,
                secondaryColor = Color(0xFFF5A38F),
                barCount = 28,
                modifier = Modifier.width(116.dp).height(26.dp)
            )
            Text(formatDurationMs(elapsedMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily), color = Color.White)
        }
    }
}

@Composable
private fun Inspect3dSheetCompact(
    embed: VlmEmbed.Model3dGlb,
    mesh: GlbMeshData?,
    onTransformChange: (yaw: Float, pitch: Float, zoom: Float) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    StudioSheetShell(onDismiss = onDismiss, accentColor = Color(0xFF818CF8)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(embed.label, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily), color = palette.primaryInk, modifier = Modifier.weight(1f))
                IconButton(onClick = { onTransformChange(24f, -16f, 1f) }) { Icon(Icons.Outlined.Refresh, "Reset view", tint = palette.secondaryInk) }
                IconButton(onClick = onRemove) { Icon(Icons.Outlined.DeleteOutline, "Remove 3D model", tint = AccentTerracottaPrimary) }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.recessedWell)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
                    .pointerInput(embed.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onTransformChange(embed.yaw + drag.x * 0.45f, embed.pitch + drag.y * 0.45f, embed.zoom)
                        }
                    }
            ) {
                if (mesh != null) {
                    GlbCanvasRenderer(mesh, embed.yaw, embed.pitch, embed.zoom, palette.sageActive, palette.isDark, Modifier.fillMaxSize().padding(14.dp))
                }
            }
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Save Angle", color = Color(0xFFF5F5F7))
            }
        }
    }
}

private fun computeVisiblePageRect(
    page: VlmPageJson,
    pageIndex: Int,
    zoomScale: Float,
    panOffset: Offset,
    vpW: Float,
    vpH: Float,
    fitWPx: Float,
    fitHPx: Float,
    vertPadPx: Float,
    pageGapPx: Float,
    isPdfMode: Boolean
): RectF {
    val z = zoomScale.coerceAtLeast(0.2f)
    val sx = page.width / fitWPx.coerceAtLeast(1f)
    val sy = page.height / fitHPx.coerceAtLeast(1f)
    val margin = 120f
    return if (isPdfMode) {
        val centerX = vpW / 2f
        val stride = fitHPx + pageGapPx
        val contentL = (0f - centerX - panOffset.x) / z + fitWPx / 2f
        val contentR = (vpW - centerX - panOffset.x) / z + fitWPx / 2f
        val contentT = (0f - vertPadPx - panOffset.y) / z
        val contentB = (vpH - vertPadPx - panOffset.y) / z
        val pageTopInContent = pageIndex * stride
        val l = (contentL * sx) - margin
        val r = (contentR * sx) + margin
        val t = ((contentT - pageTopInContent) * sy) - margin
        val b = ((contentB - pageTopInContent) * sy) + margin
        RectF(
            max(0f, min(page.width, l)),
            max(0f, min(page.height, t)),
            max(0f, min(page.width, r)),
            max(0f, min(page.height, b))
        )
    } else {
        val centerX = vpW / 2f
        val centerY = vpH / 2f
        val l = ((0f - centerX - panOffset.x) / z + fitWPx / 2f) * sx - margin
        val r = ((vpW - centerX - panOffset.x) / z + fitWPx / 2f) * sx + margin
        val t = ((0f - centerY - panOffset.y) / z + fitHPx / 2f) * sy - margin
        val b = ((vpH - centerY - panOffset.y) / z + fitHPx / 2f) * sy + margin
        RectF(
            max(0f, min(page.width, l)),
            max(0f, min(page.height, t)),
            max(0f, min(page.width, r)),
            max(0f, min(page.height, b))
        )
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) return cursor.getString(idx)
        }
    }
    return uri.lastPathSegment
}
