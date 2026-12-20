package com.example.feature.editor.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.core.content.ContextCompat
import com.example.core.settings.VellumSettingsState
import com.example.core.vlm.BundledGlbPreset
import com.example.core.vlm.GlbMeshData
import com.example.core.vlm.VlmEmbed
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.feature.editor.engine.computeStrokesBounds
import com.example.feature.editor.engine.drawPageTemplateStyled
import com.example.feature.editor.engine.drawRealisticStroke
import com.example.feature.editor.engine.parseHexColorSafe
import com.example.feature.editor.engine.snapPointToRuler
import com.example.feature.editor.viewmodel.CanvasTool
import com.example.feature.editor.viewmodel.NoteEditorUiState
import com.example.feature.editor.viewmodel.NoteEditorViewModel
import com.example.ui.components.FluidVoiceWaveform
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.hypot
import kotlin.math.roundToInt

private val INK_SWATCHES = listOf(
    "#1E2325", "#2C4D3E", "#4A6B8A", "#B06756",
    "#D99B52", "#6366F1", "#EC4899", "#FDE047", "#FFFFFF"
)

@Composable
fun NoteCanvasScreen(
    uiState: NoteEditorUiState,
    settings: VellumSettingsState,
    viewModel: NoteEditorViewModel,
    onSetPalmRejection: (Boolean) -> Unit = {},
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
    var showShapeMenu by remember { mutableStateOf(false) }
    var permissionHintBanner by remember { mutableStateOf<String?>(null) }

    // Rock-solid GPU zoom/pan state (never drives layout width/height -> zero feedback glitch!)
    var zoomScale by remember(uiState.documentId) { mutableFloatStateOf(1f) }
    var panOffset by remember(uiState.documentId) { mutableStateOf(Offset.Zero) }
    var zoomLocked by remember(uiState.documentId) { mutableStateOf(false) }

    val currentPageState by rememberUpdatedState(uiState.page)
    val currentToolState by rememberUpdatedState(uiState.activeTool)
    val currentRulerState by rememberUpdatedState(uiState.ruler)
    val currentPalmReject by rememberUpdatedState(settings.palmRejection)
    val currentPressureCurve by rememberUpdatedState(settings.pressureCurve)
    val currentZoomLocked by rememberUpdatedState(zoomLocked)

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionHintBanner = null
            viewModel.startRecording(context)
        } else {
            permissionHintBanner = "Microphone permission denied."
        }
    }

    // Zero-permission Photo Picker for Canvas Image Insertion
    val canvasImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) viewModel.insertImageEmbed(context, uri)
    }

    // Zero-permission Photo Picker for Custom Template Background Image
    val templateBgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) viewModel.importBackgroundImage(context, uri)
    }

    val glbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = resolveDisplayName(context, uri) ?: "model.glb"
            viewModel.importCustomGlb(context, uri, name)
        }
    }

    // Auto-clear transient status snackbar pills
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
        // ==================== ROW A: Open Note Tab Bar (Freenotes-style) ====================
        if (uiState.openTabs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(tabBarBg)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                uiState.openTabs.forEach { tab ->
                    val active = tab.documentId == uiState.documentId
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .background(if (active) barBg else Color.Transparent)
                            .clickable {
                                if (active) showTemplateSheet = true else viewModel.switchTab(tab.documentId)
                            }
                            .padding(start = 14.dp, end = 6.dp)
                            .testTag("editor_tab_${tab.documentId}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = EditorialSerifFamily,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 13.sp
                            ),
                            color = if (active) palette.primaryInk else palette.mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.closeTab(tab.documentId, onAllClosed = exitAndSave) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Close tab",
                                tint = palette.mutedInk,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Box(modifier = Modifier.width(1.dp).height(18.dp).background(dividerColor))
                }
            }
        }

        // ==================== ROW B: Primary Actions Bar ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(barBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = exitAndSave, modifier = Modifier.testTag("editor_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = palette.primaryInk, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showThumbnailsSheet = true }, modifier = Modifier.testTag("editor_thumbnails_button")) {
                Icon(Icons.Outlined.GridView, "Page thumbnails", tint = palette.secondaryInk, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = viewModel::undo, enabled = uiState.canUndo, modifier = Modifier.testTag("editor_undo_button")) {
                Icon(Icons.AutoMirrored.Rounded.Undo, "Undo", tint = if (uiState.canUndo) palette.primaryInk else palette.mutedInk.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = viewModel::redo, enabled = uiState.canRedo, modifier = Modifier.testTag("editor_redo_button")) {
                Icon(Icons.AutoMirrored.Rounded.Redo, "Redo", tint = if (uiState.canRedo) palette.primaryInk else palette.mutedInk.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = viewModel::addPage, modifier = Modifier.testTag("editor_add_page_button")) {
                Icon(Icons.Outlined.NoteAdd, "Add page", tint = palette.secondaryInk, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showLayersSheet = true }, modifier = Modifier.testTag("editor_layers_button")) {
                Icon(Icons.Outlined.Layers, "Layers", tint = if (uiState.page.layers.size > 1) palette.sageActive else palette.secondaryInk, modifier = Modifier.size(20.dp))
            }

            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.width(1.dp).height(22.dp).background(dividerColor))
            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = {
                    if (uiState.isRecording) {
                        viewModel.stopRecording()
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        viewModel.startRecording(context)
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.testTag("editor_voice_button")
            ) {
                Icon(
                    Icons.Outlined.Mic,
                    contentDescription = if (uiState.isRecording) "Stop recording" else "Record voice note",
                    tint = if (uiState.isRecording) AccentTerracottaPrimary else palette.secondaryInk,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = { canvasImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.testTag("editor_insert_image_button")
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, "Insert image", tint = palette.secondaryInk, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showInsert3dSheet = true }, modifier = Modifier.testTag("editor_insert_3d_button")) {
                Icon(Icons.Outlined.ViewInAr, "Insert 3D model", tint = palette.secondaryInk, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = { showTemplateSheet = true }, modifier = Modifier.testTag("editor_templates_button")) {
                Icon(Icons.Outlined.AutoAwesomeMosaic, "Templates and page setup", tint = palette.secondaryInk, modifier = Modifier.size(20.dp))
            }
            IconButton(
                onClick = { scope.launch { viewModel.saveAndGetVlmFile()?.let(onShareVlmFile) } },
                modifier = Modifier.testTag("editor_share_button")
            ) {
                Icon(Icons.Outlined.Share, "Share note", tint = palette.secondaryInk, modifier = Modifier.size(19.dp))
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(dividerColor))

        // ==================== ROW C: Freenotes Illustrated Pen & Tool Rack ====================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .background(barBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CompactToolIcon(
                icon = Icons.Outlined.Gesture,
                label = "Lasso",
                selected = uiState.activeTool == CanvasTool.LASSO,
                onClick = { viewModel.selectTool(CanvasTool.LASSO) },
                testTag = "tool_lasso"
            )
            CompactToolIcon(
                icon = Icons.Outlined.VisibilityOff,
                label = "Tape",
                selected = uiState.activeTool == CanvasTool.TAPE,
                onClick = { viewModel.selectTool(CanvasTool.TAPE) },
                testTag = "tool_tape"
            )
            Box {
                CompactToolIcon(
                    icon = Icons.Outlined.Category,
                    label = "Shapes",
                    selected = uiState.activeTool == CanvasTool.SHAPE,
                    onClick = { showShapeMenu = true },
                    testTag = "tool_shape"
                )
                DropdownMenu(expanded = showShapeMenu, onDismissRequest = { showShapeMenu = false }) {
                    listOf("LINE" to "Line", "ARROW" to "Arrow", "RECT" to "Rectangle", "CIRCLE" to "Circle / Ellipse", "TRIANGLE" to "Triangle").forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                viewModel.setShapeKind(key)
                                showShapeMenu = false
                            }
                        )
                    }
                }
            }
            CompactToolIcon(
                icon = Icons.Outlined.TextFields,
                label = "Text",
                selected = uiState.activeTool == CanvasTool.TEXT,
                onClick = { viewModel.openNewTextBoxSheet() },
                testTag = "tool_text"
            )
            CompactToolIcon(
                icon = Icons.Outlined.Straighten,
                label = "Ruler",
                selected = uiState.ruler.visible,
                onClick = viewModel::toggleRuler,
                testTag = "tool_ruler"
            )

            Spacer(Modifier.width(4.dp))
            Box(modifier = Modifier.width(1.dp).height(26.dp).background(dividerColor))
            Spacer(Modifier.width(4.dp))

            // Vertical illustrated Freenotes pen rack
            IllustratedPenToolButton(
                kind = IllustratedToolKind.FOUNTAIN,
                selected = uiState.activeTool == CanvasTool.PEN && uiState.penStyle == VlmPenStyle.FOUNTAIN,
                inkColor = activeInkColor,
                onClick = { viewModel.selectPenStyleAndActivate(VlmPenStyle.FOUNTAIN) },
                testTag = "pen_fountain"
            )
            IllustratedPenToolButton(
                kind = IllustratedToolKind.BALLPOINT,
                selected = uiState.activeTool == CanvasTool.PEN && uiState.penStyle == VlmPenStyle.BALLPOINT,
                inkColor = activeInkColor,
                onClick = { viewModel.selectPenStyleAndActivate(VlmPenStyle.BALLPOINT) },
                testTag = "pen_ballpoint"
            )
            IllustratedPenToolButton(
                kind = IllustratedToolKind.BRUSH,
                selected = uiState.activeTool == CanvasTool.PEN && uiState.penStyle == VlmPenStyle.BRUSH,
                inkColor = activeInkColor,
                onClick = { viewModel.selectPenStyleAndActivate(VlmPenStyle.BRUSH) },
                testTag = "pen_brush"
            )
            IllustratedPenToolButton(
                kind = IllustratedToolKind.HIGHLIGHTER,
                selected = uiState.activeTool == CanvasTool.HIGHLIGHTER,
                inkColor = activeInkColor,
                onClick = { viewModel.selectPenStyleAndActivate(VlmPenStyle.HIGHLIGHTER) },
                testTag = "pen_highlighter"
            )
            IllustratedPenToolButton(
                kind = IllustratedToolKind.ERASER,
                selected = uiState.activeTool == CanvasTool.ERASER,
                inkColor = activeInkColor,
                onClick = { viewModel.selectTool(CanvasTool.ERASER) },
                testTag = "pen_eraser"
            )
            IllustratedPenToolButton(
                kind = IllustratedToolKind.PENCIL,
                selected = uiState.activeTool == CanvasTool.PEN && uiState.penStyle == VlmPenStyle.PENCIL,
                inkColor = activeInkColor,
                onClick = { viewModel.selectPenStyleAndActivate(VlmPenStyle.PENCIL) },
                testTag = "pen_pencil"
            )
            IllustratedPenToolButton(
                kind = IllustratedToolKind.MARKER,
                selected = uiState.activeTool == CanvasTool.PEN && uiState.penStyle == VlmPenStyle.MARKER,
                inkColor = activeInkColor,
                onClick = { viewModel.selectPenStyleAndActivate(VlmPenStyle.MARKER) },
                testTag = "pen_marker"
            )

            Spacer(Modifier.width(4.dp))
            Box(modifier = Modifier.width(1.dp).height(26.dp).background(dividerColor))
            Spacer(Modifier.width(4.dp))

            // 3 quick stroke size presets
            listOf(3f to 5f, 6f to 8.5f, 12f to 12.5f).forEachIndexed { idx, (widthVal, dotDp) ->
                StrokeSizeDotButton(
                    dotDiameterDp = dotDp,
                    selected = kotlin.math.abs(uiState.strokeWidth - widthVal) < 2f,
                    onClick = { viewModel.setStrokeWidth(widthVal) },
                    testTag = "stroke_size_$idx"
                )
            }

            IconButton(onClick = { showPenSettingsSheet = true }, modifier = Modifier.testTag("pen_settings_button")) {
                Icon(Icons.Outlined.Palette, "Pen & touch settings", tint = palette.secondaryInk, modifier = Modifier.size(19.dp))
            }

            // Ink color swatches
            INK_SWATCHES.forEach { hex ->
                val color = parseHexColorSafe(hex, Color.Black)
                val selected = uiState.penColorHex.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 2.2.dp else 1.dp,
                            color = if (selected) palette.sageActive else palette.cardBorder,
                            shape = CircleShape
                        )
                        .padding(if (selected) 3.dp else 1.dp)
                        .clip(CircleShape)
                        .background(color)
                        .clickable { viewModel.selectPenColor(hex) }
                        .testTag("swatch_${hex.removePrefix("#")}")
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(dividerColor))

        // Transient permission hint banner
        AnimatedVisibility(visible = permissionHintBanner != null) {
            permissionHintBanner?.let { msg ->
                Text(
                    text = msg,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.fillMaxWidth().background(AccentTerracottaPrimary).padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // ==================== STATIC VIEWPORT CANVAS (Zero-Glitch Zoom & Exact Touch Mapping) ====================
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(canvasBackdrop)
                .testTag("editor_canvas_viewport")
        ) {
            val viewportWPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val viewportHPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val page = uiState.page
            val pageAspect = (page.width / page.height.coerceAtLeast(1f)).coerceIn(0.35f, 3f)

            // Generously fill viewport while keeping subtle breathing margins
            val horizPadPx = with(density) { 16.dp.toPx() }
            val vertPadPx = with(density) { 16.dp.toPx() }
            val availW = (viewportWPx - horizPadPx * 2f).coerceAtLeast(100f)
            val availH = (viewportHPx - vertPadPx * 2f).coerceAtLeast(100f)
            val fitWPx: Float
            val fitHPx: Float
            if (availW / availH > pageAspect) {
                fitHPx = availH
                fitWPx = fitHPx * pageAspect
            } else {
                fitWPx = availW
                fitHPx = fitWPx / pageAspect
            }
            val fitWDp = with(density) { fitWPx.toDp() }
            val fitHDp = with(density) { fitHPx.toDp() }

            val curZoom by rememberUpdatedState(zoomScale)
            val curPan by rememberUpdatedState(panOffset)
            val curFitW by rememberUpdatedState(fitWPx)
            val curFitH by rememberUpdatedState(fitHPx)
            val curVpW by rememberUpdatedState(viewportWPx)
            val curVpH by rememberUpdatedState(viewportHPx)

            // Single source of truth: convert STATIC viewport screen coords -> exact live page coords
            fun screenToPage(screenPos: Offset): Offset {
                val centerX = curVpW / 2f
                val centerY = curVpH / 2f
                val z = curZoom.coerceAtLeast(0.1f)
                val sheetLocalX = (screenPos.x - centerX - curPan.x) / z + curFitW / 2f
                val sheetLocalY = (screenPos.y - centerY - curPan.y) / z + curFitH / 2f
                val pg = currentPageState
                return Offset(
                    x = sheetLocalX * (pg.width / curFitW.coerceAtLeast(1f)),
                    y = sheetLocalY * (pg.height / curFitH.coerceAtLeast(1f))
                )
            }

            // OUTER STATIC GESTURE RECEIVER: immune to zoom/pan feedback loops and template changes!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(uiState.documentId) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val canDraw = !currentPalmReject ||
                                down.type == PointerType.Stylus ||
                                down.type == PointerType.Mouse
                            val startPageRaw = screenToPage(down.position)
                            val pg0 = currentPageState
                            val insideSheet = startPageRaw.x in -16f..(pg0.width + 16f) &&
                                startPageRaw.y in -16f..(pg0.height + 16f)
                            val startSnapped = snapPointToRuler(startPageRaw, currentRulerState)

                            var maxMovePx = 0f
                            var isTransforming = false
                            var didHoldSnap = false
                            var lastPos = down.position
                            var lastMovedAt = System.currentTimeMillis()
                            var prevCentroid = down.position
                            var prevPinchDist = 0f

                            if (canDraw && insideSheet && currentToolState != CanvasTool.TEXT) {
                                viewModel.beginStrokeOrAction(
                                    pageX = startSnapped.x,
                                    pageY = startSnapped.y,
                                    pressure = down.pressure,
                                    pressureCurve = currentPressureCurve
                                )
                            } else if (canDraw && insideSheet && currentToolState == CanvasTool.TEXT) {
                                viewModel.openNewTextBoxSheet()
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    event.changes.forEach { it.consume() }
                                    break
                                }

                                // Two-finger anchored pinch zoom & pan (computed in STATIC viewport space!)
                                if (!currentZoomLocked && pressed.size >= 2) {
                                    var cx = 0f
                                    var cy = 0f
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
                                    } else {
                                        val oldZoom = zoomScale
                                        if (prevPinchDist > 8f && dist > 8f) {
                                            zoomScale = (zoomScale * (dist / prevPinchDist)).coerceIn(0.45f, 4.5f)
                                        }
                                        val ratio = if (oldZoom > 0f) zoomScale / oldZoom else 1f
                                        val vpCenter = Offset(curVpW / 2f, curVpH / 2f)
                                        // Pure affine invariant: keep page point under finger centroid locked!
                                        val newPanX = (centroid.x - vpCenter.x) - ((prevCentroid.x - vpCenter.x) - panOffset.x) * ratio
                                        val newPanY = (centroid.y - vpCenter.y) - ((prevCentroid.y - vpCenter.y) - panOffset.y) * ratio
                                        val maxPanX = (curFitW * zoomScale) * 0.65f + curVpW * 0.25f
                                        val maxPanY = (curFitH * zoomScale) * 0.65f + curVpH * 0.25f
                                        panOffset = Offset(
                                            x = newPanX.coerceIn(-maxPanX, maxPanX),
                                            y = newPanY.coerceIn(-maxPanY, maxPanY)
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

                                if (!canDraw || !insideSheet || currentToolState == CanvasTool.TEXT) {
                                    // Allow single-finger pan when stylus-only mode is active
                                    val c = pressed.first()
                                    if (!currentZoomLocked && !canDraw) {
                                        val delta = c.position - c.previousPosition
                                        val maxPanX = (curFitW * zoomScale) * 0.65f + curVpW * 0.25f
                                        val maxPanY = (curFitH * zoomScale) * 0.65f + curVpH * 0.25f
                                        panOffset = Offset(
                                            (panOffset.x + delta.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + delta.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                    }
                                    pressed.forEach { it.consume() }
                                    continue
                                }

                                val change = pressed.firstOrNull { it.id == down.id } ?: pressed.first()
                                val stepMove = hypot(change.position.x - lastPos.x, change.position.y - lastPos.y)
                                val moveFromStart = hypot(change.position.x - down.position.x, change.position.y - down.position.y)
                                if (moveFromStart > maxMovePx) maxMovePx = moveFromStart
                                if (stepMove > 3f) {
                                    lastPos = change.position
                                    lastMovedAt = System.currentTimeMillis()
                                    didHoldSnap = false
                                } else if (!didHoldSnap && maxMovePx > 28f && System.currentTimeMillis() - lastMovedAt > 440L) {
                                    didHoldSnap = true
                                    viewModel.tryAutoSnapActiveStroke()
                                }

                                val pagePos = snapPointToRuler(screenToPage(change.position), currentRulerState)
                                viewModel.moveStrokeOrAction(
                                    pageX = pagePos.x,
                                    pageY = pagePos.y,
                                    pressure = change.pressure,
                                    pressureCurve = currentPressureCurve
                                )
                                pressed.forEach { it.consume() }
                            }

                            if (canDraw && insideSheet && !isTransforming && currentToolState != CanvasTool.TEXT) {
                                if (maxMovePx < with(density) { 8.dp.toPx() } && currentToolState != CanvasTool.ERASER) {
                                    viewModel.cancelActiveStroke()
                                    viewModel.onCanvasTap(startPageRaw.x, startPageRaw.y)
                                } else {
                                    viewModel.endStrokeOrAction()
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // ==================== GPU-TRANSFORMED PAPER SHEET ====================
                Box(
                    modifier = Modifier
                        .width(fitWDp)
                        .height(fitHDp)
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        }
                        .shadow(16.dp, RoundedCornerShape(10.dp), ambientColor = Color.Black.copy(alpha = 0.45f))
                        .clip(RoundedCornerShape(10.dp))
                        .testTag("note_paper_canvas")
                ) {
                    val sx = fitWPx / page.width.coerceAtLeast(1f)
                    val sy = fitHPx / page.height.coerceAtLeast(1f)
                    val isDarkPaper = parseHexColorSafe(page.paperColorHex, Color(0xFFFAF8F3)).let {
                        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.45f
                    }

                    // Layer 0: Custom Background Image (if imported)
                    page.bgImageAsset?.let { asset ->
                        uiState.loadedBitmaps[asset]?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Page background",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Layer 1: Template Ruling + Multi-Layer Ink + Draft + Bounded Tape + Lasso Path
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (page.bgImageAsset == null || uiState.loadedBitmaps[page.bgImageAsset] == null) {
                            drawPageTemplateStyled(page, sx, sy)
                        }

                        val layerMap = page.layers.associateBy { it.id }
                        page.layers.filter { it.visible }.forEach { layer ->
                            page.strokes.filter { it.layerId == layer.id }.forEach { stroke ->
                                drawRealisticStroke(
                                    stroke = stroke,
                                    sx = sx,
                                    sy = sy,
                                    layerOpacity = layer.opacity,
                                    isSelected = stroke.id in uiState.selectedStrokeIds,
                                    isDarkPaper = isDarkPaper,
                                    isActivePlaybackMatch = uiState.playingAudioId != null &&
                                        stroke.audioRefId == uiState.playingAudioId &&
                                        (stroke.audioOffsetMs ?: 0L) <= uiState.playbackPositionMs + 400L
                                )
                            }
                        }
                        // Fallback for any legacy stroke whose layerId isn't listed
                        page.strokes.filter { it.layerId !in layerMap }.forEach { stroke ->
                            drawRealisticStroke(
                                stroke = stroke,
                                sx = sx,
                                sy = sy,
                                isSelected = stroke.id in uiState.selectedStrokeIds,
                                isDarkPaper = isDarkPaper
                            )
                        }

                        // Active in-progress stroke / shape preview
                        if (uiState.activeDraftPoints.isNotEmpty()) {
                            val isHL = uiState.activeTool == CanvasTool.HIGHLIGHTER
                            val draft = VlmStroke(
                                id = "draft",
                                points = uiState.activeDraftPoints,
                                colorHex = uiState.penColorHex,
                                strokeWidth = if (isHL) uiState.strokeWidth * 3.4f else uiState.strokeWidth,
                                isHighlighter = isHL,
                                penStyle = if (isHL) VlmPenStyle.HIGHLIGHTER else if (uiState.activeTool == CanvasTool.SHAPE) VlmPenStyle.BALLPOINT else uiState.penStyle
                            )
                            drawRealisticStroke(draft, sx, sy, isDarkPaper = isDarkPaper)
                        }

                        // Smart Active-Recall Tape masks (cleanly clipped inside paper!)
                        page.tapeMasks.forEach { mask ->
                            val left = mask.x * sx
                            val top = mask.y * sy
                            val w = mask.width * sx
                            val h = mask.height * sy
                            if (!mask.isRevealed) {
                                drawRoundRect(
                                    color = Color(0xFF4C6478),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                var stripeX = left + 10.dp.toPx()
                                while (stripeX < left + w - 4.dp.toPx()) {
                                    val xEnd = (stripeX - h * 0.35f).coerceAtLeast(left + 4.dp.toPx())
                                    drawLine(Color.White.copy(alpha = 0.16f), Offset(stripeX, top + 3.dp.toPx()), Offset(xEnd, top + h - 3.dp.toPx()), 1.4.dp.toPx())
                                    stripeX += 14.dp.toPx()
                                }
                            } else {
                                drawRoundRect(
                                    color = Color(0xFF4C6478).copy(alpha = 0.12f),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                drawRoundRect(
                                    color = Color(0xFF4C6478).copy(alpha = 0.65f),
                                    topLeft = Offset(left, top),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    style = Stroke(1.3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                                )
                            }
                        }

                        uiState.tapeDraftRect?.let { draft ->
                            drawRoundRect(
                                color = Color(0xFF4C6478).copy(alpha = 0.45f),
                                topLeft = Offset(draft.x * sx, draft.y * sy),
                                size = Size(draft.width * sx, draft.height * sy),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }

                        // Lasso marquee loop
                        if (uiState.lassoPolygon.size >= 2) {
                            val p = Path().apply {
                                moveTo(uiState.lassoPolygon.first().x * sx, uiState.lassoPolygon.first().y * sy)
                                for (i in 1 until uiState.lassoPolygon.size) {
                                    lineTo(uiState.lassoPolygon[i].x * sx, uiState.lassoPolygon[i].y * sy)
                                }
                            }
                            drawPath(
                                path = p,
                                color = palette.sageActive,
                                style = Stroke(
                                    width = 1.8.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                )
                            )
                        }

                        // Selected lasso bounding box
                        if (uiState.selectedStrokeIds.isNotEmpty()) {
                            computeStrokesBounds(page.strokes.filter { it.id in uiState.selectedStrokeIds })?.let { b ->
                                drawRoundRect(
                                    color = palette.sageActive,
                                    topLeft = Offset((b.left - 12f) * sx, (b.top - 12f) * sy),
                                    size = Size((b.width + 24f) * sx, (b.height + 24f) * sy),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                    style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
                                )
                            }
                        }
                    }

                    // Layer 2: Embedded Images
                    page.embeds.filterIsInstance<VlmEmbed.ImageEmbed>().forEach { img ->
                        val bmp = uiState.loadedBitmaps[img.assetFile] ?: return@forEach
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((img.x * sx).roundToInt(), (img.y * sy).roundToInt()) }
                                .width(with(density) { (img.width * sx).toDp() })
                                .height(with(density) { (img.height * sy).toDp() })
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, palette.cardBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .pointerInput(img.id, sx, sy) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        viewModel.moveImageEmbed(img.id, drag.x / sx, drag.y / sy)
                                    }
                                }
                        ) {
                            Image(bmp.asImageBitmap(), "Inserted image", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            IconButton(
                                onClick = { viewModel.removeImageEmbed(img.id) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(Icons.Outlined.Close, "Remove image", tint = Color.White, modifier = Modifier.size(16.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape).padding(2.dp))
                            }
                        }
                    }

                    // Layer 3: Text Boxes
                    page.textBoxes.forEach { tb ->
                        val bg = tb.bgTintHex?.let { parseHexColorSafe(it, Color.Transparent) } ?: Color.Transparent
                        Box(
                            modifier = Modifier
                                .offset { IntOffset((tb.x * sx).roundToInt(), (tb.y * sy).roundToInt()) }
                                .width(with(density) { (tb.width * sx).toDp() }.coerceAtLeast(100.dp))
                                .clip(RoundedCornerShape(6.dp))
                                .background(bg)
                                .pointerInput(tb.id, sx, sy) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        viewModel.moveTextBox(tb.id, drag.x / sx, drag.y / sy)
                                    }
                                }
                                .clickable { viewModel.openEditTextBox(tb) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = tb.text,
                                color = parseHexColorSafe(tb.colorHex, Color(0xFF1E2325)),
                                fontSize = (tb.fontSizeSp * sx).coerceIn(10f, 36f).sp,
                                fontWeight = if (tb.isBold) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    // Layer 4: Bounded Interactive 3D (.glb) Cards (never bleed outside page!)
                    page.embeds.filterIsInstance<VlmEmbed.Model3dGlb>().forEach { glb ->
                        val mesh = uiState.loadedGlbMeshes[glb.id]
                        val cardW = with(density) { (glb.width.coerceAtMost(page.width * 0.45f) * sx).toDp() }.coerceAtLeast(104.dp)
                        val cardH = with(density) { (glb.height.coerceAtMost(page.height * 0.35f) * sy).toDp() }.coerceAtLeast(88.dp)
                        val clampedX = glb.x.coerceIn(12f, (page.width - glb.width - 12f).coerceAtLeast(12f))
                        val clampedY = glb.y.coerceIn(12f, (page.height - glb.height - 12f).coerceAtLeast(12f))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF141820).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, palette.sageBorder),
                            modifier = Modifier
                                .offset { IntOffset((clampedX * sx).roundToInt(), (clampedY * sy).roundToInt()) }
                                .width(cardW)
                                .height(cardH)
                                .pointerInput(glb.id, sx, sy) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        viewModel.moveGlbEmbed(glb.id, drag.x / sx, drag.y / sy)
                                    }
                                }
                                .clickable { viewModel.openGlbInspect(glb) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (mesh != null) {
                                    GlbCanvasRenderer(
                                        mesh = mesh,
                                        yawDegrees = glb.yaw,
                                        pitchDegrees = glb.pitch,
                                        zoom = glb.zoom,
                                        accentColor = palette.sageActive,
                                        isDarkPaper = true,
                                        modifier = Modifier.fillMaxSize().padding(6.dp)
                                    )
                                }
                                Text(
                                    text = glb.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 9.sp),
                                    color = Color(0xFFF2F0EB),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Layer 5: Interactive On-Canvas Ruler
                    InteractiveRulerOverlay(
                        ruler = uiState.ruler,
                        sx = sx,
                        sy = sy,
                        onMove = viewModel::moveRuler,
                        onRotate = viewModel::rotateRuler,
                        onClose = viewModel::toggleRuler
                    )
                }
            }

            // ==================== CORNER HUD PILLS (Outside Writing Center!) ====================
            // Top-Left: Zoom % + Lock pill (tap % to fit page)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0B0E14).copy(alpha = 0.84f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .testTag("zoom_pill")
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
                            .clickable {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            }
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

            // Top-Right: < 1/N > Multi-Page Switcher pill
            val pageCount = uiState.pages.size
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0B0E14).copy(alpha = 0.84f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .testTag("page_counter_pill")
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
                        modifier = Modifier
                            .clickable { showThumbnailsSheet = true }
                            .padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { viewModel.switchPage(uiState.currentPageIndex + 1) },
                        enabled = uiState.currentPageIndex < pageCount - 1,
                        modifier = Modifier.testTag("page_next_button")
                    ) {
                        Text(">", color = if (uiState.currentPageIndex < pageCount - 1) Color.White else Color(0xFF5A6270), fontFamily = VellumMonoFamily)
                    }
                }
            }

            // Floating Lasso Selection Action Bar (when strokes are selected)
            androidx.compose.animation.AnimatedVisibility(
                visible = uiState.selectedStrokeIds.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF141820).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, palette.sageBorder),
                    shadowElevation = 12.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("${uiState.selectedStrokeIds.size} selected", color = palette.sageActive, style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily), modifier = Modifier.padding(horizontal = 6.dp))
                        IconButton(onClick = { viewModel.scaleSelection(0.85f) }) { Icon(Icons.Outlined.Remove, "Shrink", tint = Color.White, modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = { viewModel.scaleSelection(1.15f) }) { Icon(Icons.Outlined.Add, "Enlarge", tint = Color.White, modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = viewModel::duplicateSelection) { Icon(Icons.Outlined.ContentCopy, "Duplicate", tint = Color.White, modifier = Modifier.size(18.dp)) }
                        listOf("#1E2325", "#2C4D3E", "#4A6B8A", "#B06756", "#D99B52").forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColorSafe(hex, Color.Black))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
                                    .clickable { viewModel.recolorSelection(hex) }
                            )
                        }
                        IconButton(onClick = viewModel::deleteSelection) { Icon(Icons.Outlined.DeleteOutline, "Delete selected", tint = AccentTerracottaPrimary, modifier = Modifier.size(18.dp)) }
                        IconButton(onClick = viewModel::clearSelection) { Icon(Icons.Outlined.Close, "Done", tint = Color.White, modifier = Modifier.size(18.dp)) }
                    }
                }
            }

            // Floating Audio Pill (Bottom-Start with silky 60 FPS FluidVoiceWaveform!)
            val audioEmbeds = page.embeds.filterIsInstance<VlmEmbed.AudioWaveform>()
            if (uiState.isRecording || (audioEmbeds.isNotEmpty() && uiState.selectedStrokeIds.isEmpty())) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (uiState.isRecording) {
                        LiveFluidRecorderPill(
                            elapsedMs = uiState.recordingElapsedMs,
                            peaks = uiState.liveWaveformPeaks,
                            liveAmp = uiState.liveAmplitude,
                            onStop = viewModel::stopRecording
                        )
                    }
                    audioEmbeds.forEach { audio ->
                        val isPlaying = uiState.playingAudioId == audio.id
                        SavedFluidAudioPill(
                            embed = audio,
                            isPlaying = isPlaying,
                            playbackPosMs = if (isPlaying) uiState.playbackPositionMs else 0L,
                            onTogglePlay = { viewModel.playOrPauseAudio(audio) }
                        )
                    }
                }
            }

            // Transient subtle status pill (e.g., "Shape snapped")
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
    }

    // ==================== MODALS & SHEETS ====================
    if (showThumbnailsSheet) {
        PageThumbnailsBottomSheet(
            pages = uiState.pages,
            currentIndex = uiState.currentPageIndex,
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

    if (showTemplateSheet) {
        TemplateBuilderBottomSheet(
            currentTitle = uiState.title,
            currentPage = uiState.page,
            customTemplates = uiState.customTemplates,
            onApplyBuiltIn = { title, tpl, spacing, pHex, lHex, lOp, margin ->
                viewModel.updateTitle(title)
                viewModel.applyTemplateStyle(tpl, spacing, pHex, lHex, lOp, margin)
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

    if (showPenSettingsSheet) {
        StudioSheetShell(onDismiss = { showPenSettingsSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Pen & Touch Settings", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily), color = palette.primaryInk)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Stroke Width (${uiState.strokeWidth.roundToInt()})", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk, modifier = Modifier.weight(1f))
                }
                Slider(
                    value = uiState.strokeWidth,
                    onValueChange = viewModel::setStrokeWidth,
                    valueRange = 1.5f..28f,
                    colors = SliderDefaults.colors(thumbColor = palette.sageActive, activeTrackColor = palette.sageAccent)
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
        StudioSheetShell(onDismiss = { showInsert3dSheet = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 28.dp),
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
private fun CompactToolIcon(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = VellumTheme.palette
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.sageActive.copy(alpha = 0.22f) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, palette.sageActive.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = if (selected) palette.sageActive else palette.secondaryInk, modifier = Modifier.size(19.dp))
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
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "rec_dot_scale"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF141013).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, AccentTerracottaPrimary.copy(alpha = 0.7f)),
        shadowElevation = 10.dp,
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
private fun SavedFluidAudioPill(
    embed: VlmEmbed.AudioWaveform,
    isPlaying: Boolean,
    playbackPosMs: Long,
    onTogglePlay: () -> Unit
) {
    val palette = VellumTheme.palette
    val progress = if (embed.durationMs > 0L && isPlaying) (playbackPosMs.toFloat() / embed.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isPlaying) palette.sageChipBg else Color(0xFF12161E).copy(alpha = 0.90f),
        border = BorderStroke(1.dp, if (isPlaying) palette.sageBorder else Color.White.copy(alpha = 0.14f)),
        modifier = Modifier.clickable(onClick = onTogglePlay).testTag("audio_waveform_card_${embed.id}")
    ) {
        Row(
            modifier = Modifier.height(44.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = palette.sageActive,
                modifier = Modifier.size(18.dp)
            )
            FluidVoiceWaveform(
                peaks = embed.waveformPeaks,
                liveAmplitude = 0.3f,
                isLive = isPlaying,
                progressFraction = progress,
                activeColor = palette.sageActive,
                inactiveColor = Color.White.copy(alpha = 0.25f),
                barCount = 24,
                modifier = Modifier.width(96.dp).height(22.dp)
            )
            Text(
                text = formatDurationMs(if (isPlaying) playbackPosMs else embed.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                color = Color.White
            )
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
    StudioSheetShell(onDismiss = onDismiss) {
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
