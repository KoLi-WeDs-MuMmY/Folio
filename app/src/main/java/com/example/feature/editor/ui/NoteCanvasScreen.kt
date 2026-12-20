package com.example.feature.editor.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import com.example.R
import com.example.core.database.PageTemplate
import com.example.core.settings.VellumSettingsState
import com.example.core.vlm.BundledGlbPreset
import com.example.core.vlm.GlbMeshData
import com.example.core.vlm.VlmEmbed
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.feature.editor.viewmodel.CanvasTool
import com.example.feature.editor.viewmodel.NoteEditorUiState
import com.example.feature.editor.viewmodel.NoteEditorViewModel
import com.example.ui.theme.AccentOchrePrimary
import com.example.ui.theme.AccentSagePrimary
import com.example.ui.theme.AccentSlateBluePrimary
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.hypot
import kotlin.math.roundToInt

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

    var showTitleTemplateSheet by remember { mutableStateOf(false) }
    var showInsert3dSheet by remember { mutableStateOf(false) }
    var showPenSettingsSheet by remember { mutableStateOf(false) }
    var permissionHintBanner by remember { mutableStateOf<String?>(null) }

    // B1: viewport zoom/pan (1f = fit-to-box). Pinch/pan via two fingers; Zoom Lock freezes both.
    var zoomScale by remember(uiState.documentId) { mutableFloatStateOf(1f) }
    var panOffset by remember(uiState.documentId) { mutableStateOf(Offset.Zero) }
    var zoomLocked by remember(uiState.documentId) { mutableStateOf(false) }
    var viewportSizePx by remember(uiState.documentId) { mutableStateOf(IntSize.Zero) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionHintBanner = null
            viewModel.startRecording(context)
        } else {
            permissionHintBanner = "Microphone permission denied. Enable mic access in Settings to record voice notes."
        }
    }

    val glbPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(context, uri) ?: "model.glb"
            viewModel.importCustomGlb(context, uri, fileName)
        }
    }

    val exitAndSave = {
        if (uiState.isRecording) {
            viewModel.stopRecording()
        }
        viewModel.saveNote(onSaved = onNavigateBack)
    }

    BackHandler(onBack = exitAndSave)

    val editorBarColor = if (palette.isDark) Color(0xFF0D1015) else Color(0xFFFFFFFF)
    val editorBarColorAlt = if (palette.isDark) Color(0xFF0B0D11) else Color(0xFFF6F8FA)
    val hairlineColor = if (palette.isDark) Color(0xFFFFFFFF).copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.08f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (palette.isDark) Color(0xFF000000) else Color(0xFFE9EDF2))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("note_canvas_screen_root")
    ) {
        // Row A — note tab bar (~32dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .background(editorBarColorAlt),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .background(editorBarColor)
                    .clickable { showTitleTemplateSheet = true }
                    .padding(horizontal = 12.dp)
                    .testTag("editor_title_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = uiState.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = EditorialSerifFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = palette.primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable { exitAndSave() }
                        .testTag("editor_tab_close"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close note",
                        tint = palette.secondaryInk,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            IconButton(
                onClick = { showTitleTemplateSheet = true },
                modifier = Modifier.size(32.dp).testTag("editor_tabs_overflow")
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Note properties",
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))

        // Row B — primary actions (~42dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(editorBarColor)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = exitAndSave, modifier = Modifier.size(36.dp).testTag("editor_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back_to_library), tint = palette.primaryInk, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = { showTitleTemplateSheet = true }, modifier = Modifier.size(36.dp).testTag("editor_page_button")) {
                Icon(Icons.Outlined.Description, contentDescription = "Page and paper", tint = palette.secondaryInk, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = viewModel::undoLast, modifier = Modifier.size(36.dp).testTag("editor_undo_button")) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = palette.secondaryInk, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.weight(1f))
            if (uiState.isRecording) {
                Text(
                    text = "REC ${formatDurationMs(uiState.recordingElapsedMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                    color = AccentTerracottaPrimary,
                    modifier = Modifier.padding(end = 4.dp).testTag("editor_rec_indicator")
                )
            }
            IconButton(
                onClick = {
                    if (uiState.isRecording) {
                        viewModel.stopRecording()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) viewModel.startRecording(context) else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier.size(36.dp).testTag("tool_voice_record")
            ) {
                Icon(
                    imageVector = if (uiState.isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    contentDescription = if (uiState.isRecording) "Stop recording" else "Record voice note",
                    tint = if (uiState.isRecording) AccentTerracottaPrimary else palette.secondaryInk,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = { showInsert3dSheet = true }, modifier = Modifier.size(36.dp).testTag("tool_insert_3d")) {
                Icon(Icons.Outlined.ViewInAr, contentDescription = "Insert 3D model", tint = palette.secondaryInk, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = { viewModel.saveNote() }, modifier = Modifier.size(36.dp).testTag("editor_save_button")) {
                Icon(Icons.Outlined.Save, contentDescription = "Save note package", tint = if (uiState.isSaving) palette.sageActive else palette.secondaryInk, modifier = Modifier.size(19.dp))
            }
            IconButton(
                onClick = {
                    scope.launch {
                        val file = viewModel.saveAndGetVlmFile()
                        if (file != null) onShareVlmFile(file)
                    }
                },
                modifier = Modifier.size(36.dp).testTag("editor_share_vlm_button")
            ) {
                Icon(Icons.Outlined.Share, contentDescription = "Share .vlm package", tint = palette.sageActive, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = { showTitleTemplateSheet = true }, modifier = Modifier.size(36.dp).testTag("editor_more_button")) {
                Icon(Icons.Outlined.Add, contentDescription = "More note options", tint = palette.secondaryInk, modifier = Modifier.size(19.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))

        // Row C — drawing tools + quick style (scrollable, ~46dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(editorBarColor)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ToolDockButton(
                selected = uiState.activeTool == CanvasTool.PEN,
                icon = Icons.Outlined.Edit,
                label = "Pen",
                onClick = {
                    if (uiState.activeTool == CanvasTool.PEN) showPenSettingsSheet = true else viewModel.selectTool(CanvasTool.PEN)
                },
                testTag = "tool_pen"
            )
            ToolDockButton(
                selected = uiState.activeTool == CanvasTool.HIGHLIGHTER,
                icon = Icons.Outlined.BorderColor,
                label = "Mark",
                onClick = { viewModel.selectTool(CanvasTool.HIGHLIGHTER) },
                testTag = "tool_highlighter"
            )
            ToolDockButton(
                selected = uiState.activeTool == CanvasTool.PEN && uiState.penStyle == VlmPenStyle.FOUNTAIN,
                icon = Icons.Outlined.Brush,
                label = "Fountain",
                onClick = { viewModel.setPenStyle(VlmPenStyle.FOUNTAIN) },
                testTag = "tool_fountain"
            )
            ToolDockButton(
                selected = uiState.activeTool == CanvasTool.ERASER,
                icon = Icons.Outlined.AutoFixHigh,
                label = "Erase",
                onClick = { viewModel.selectTool(CanvasTool.ERASER) },
                testTag = "tool_eraser"
            )
            ToolDockButton(
                selected = uiState.activeTool == CanvasTool.TAPE,
                icon = Icons.Outlined.VisibilityOff,
                label = "Tape",
                onClick = { viewModel.selectTool(CanvasTool.TAPE) },
                testTag = "tool_tape"
            )
            ToolDockButton(
                selected = showPenSettingsSheet,
                icon = Icons.Outlined.Brush,
                label = "Style",
                onClick = { showPenSettingsSheet = true },
                testTag = "tool_pen_style"
            )
            Box(Modifier.width(1.dp).height(24.dp).background(hairlineColor))
            listOf(3f, 5f, 12f, 20f).forEach { w ->
                val selected = uiState.strokeWidth == w
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.dp, if (selected) palette.sageBorder else Color.Transparent, CircleShape)
                        .clickable { viewModel.setStrokeWidth(w) }
                        .testTag("stroke_size_$w"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size((4f + w * 0.55f).dp.coerceAtMost(16.dp))
                            .clip(CircleShape)
                            .background(if (selected) palette.sageActive else palette.secondaryInk)
                    )
                }
            }
            val inkSwatches = listOf("#1E2325", "#5B7E6C", "#4C6478", "#B06756", "#A68449")
            inkSwatches.forEach { hex ->
                val isColorSelected = uiState.penColorHex.equals(hex, ignoreCase = true) &&
                    (uiState.activeTool == CanvasTool.PEN || uiState.activeTool == CanvasTool.HIGHLIGHTER)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(hex, Color(0xFF1E2325)))
                        .border(
                            width = if (isColorSelected) 2.dp else 1.dp,
                            color = if (isColorSelected) palette.primaryInk else palette.cardBorder,
                            shape = CircleShape
                        )
                        .clickable { viewModel.selectPenColor(hex) }
                        .testTag("ink_swatch_$hex")
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(hairlineColor))

        // Optional Voice / Status Banner
        val bannerText = permissionHintBanner ?: uiState.statusMessage
        AnimatedVisibility(visible = bannerText != null) {
            if (bannerText != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.sageBorder, RoundedCornerShape(14.dp))
                        .clickable {
                            permissionHintBanner = null
                            viewModel.clearStatusMessage()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.primaryInk,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss",
                            tint = palette.secondaryInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Edge-to-edge canvas viewport (no outer frame/padding waste)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(if (palette.isDark) Color(0xFF000000) else Color(0xFFE9EDF2))
        ) {
                // Interactive Archival Sheet Viewport
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RectangleShape)
                        .onSizeChanged { viewportSizePx = it },
                    contentAlignment = Alignment.Center
                ) {
                    val sheetAspect = uiState.page.width / uiState.page.height
                    val density = LocalDensity.current
                    val maxW = maxWidth
                    val maxH = maxHeight
                    // Fit size first; zoom scales the actual sheet box so pointer->page mapping
                    // (page.width / boxWidth) stays correct at any zoom without extra math.
                    val availW = maxW * 0.94f
                    val fitByHeight = availW / maxH > sheetAspect
                    val fitW = if (fitByHeight) maxH * sheetAspect else availW
                    val fitH = if (fitByHeight) maxH else availW / sheetAspect
                    val dispW = fitW * zoomScale
                    val dispH = fitH * zoomScale
                    val viewportWPx = with(density) { maxW.toPx() }
                    val viewportHPx = with(density) { maxH.toPx() }
                    val dispWPx = with(density) { dispW.toPx() }
                    val dispHPx = with(density) { dispH.toPx() }

                    Box(
                        modifier = Modifier
                            .width(dispW)
                            .height(dispH)
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    (((viewportWPx - dispWPx) / 2f) + panOffset.x).roundToInt(),
                                    (((viewportHPx - dispHPx) / 2f) + panOffset.y).roundToInt()
                                )
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFAF8F3))
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                            .pointerInput(uiState.activeTool, settings.palmRejection, settings.pressureCurve, zoomLocked) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    // B2 palm rejection by pointer type: pen/stylus (and mouse) always draw.
                                    // Stylus-Only ON: touch never starts a stroke — it only feeds pinch/pan
                                    // (this inherently rejects palms regardless of contact size).
                                    // Stylus-Only OFF: touch draws too (finger-drawing fallback).
                                    val canDraw = !settings.palmRejection ||
                                        down.type == PointerType.Stylus ||
                                        down.type == PointerType.Mouse
                                    val scaleX = uiState.page.width / size.width.toFloat().coerceAtLeast(1f)
                                    val scaleY = uiState.page.height / size.height.toFloat().coerceAtLeast(1f)
                                    val startX = down.position.x * scaleX
                                    val startY = down.position.y * scaleY
                                    var maxMove = 0f

                                    if (canDraw) {
                                        viewModel.beginStrokeOrAction(
                                            pageX = startX,
                                            pageY = startY,
                                            pressure = down.pressure,
                                            pressureCurve = settings.pressureCurve
                                        )
                                    }

                                    // B1 two-finger transform: pinch zoom (clamped 0.25x-5x of fit) + pan.
                                    // Second finger cancels the in-progress draft instead of committing it.
                                    var isTransforming = false
                                    var prevCentroid = down.position
                                    var prevPinchDist = 0f
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.isEmpty()) {
                                            event.changes.forEach { it.consume() }
                                            break
                                        }
                                        if (!zoomLocked && pressed.size >= 2 &&
                                            (down.type == PointerType.Touch || down.type == PointerType.Unknown)
                                        ) {
                                            var cx = 0f
                                            var cy = 0f
                                            pressed.forEach { cx += it.position.x; cy += it.position.y }
                                            val centroid = Offset(cx / pressed.size, cy / pressed.size)
                                            val pinchDist = hypot(
                                                pressed[0].position.x - pressed[1].position.x,
                                                pressed[0].position.y - pressed[1].position.y
                                            )
                                            if (!isTransforming) {
                                                isTransforming = true
                                                viewModel.cancelActiveStroke()
                                                prevCentroid = centroid
                                                prevPinchDist = pinchDist
                                            } else {
                                                // Anchored pinch: pan_new = pan_old + G_new - G_old * ratioEff.
                                                // Keeps the page point under the fingers stationary (no drift/runaway).
                                                val oldZoom = zoomScale
                                                if (prevPinchDist > 0f && pinchDist > 0f) {
                                                    zoomScale = (zoomScale * pinchDist / prevPinchDist).coerceIn(0.25f, 5f)
                                                }
                                                val ratioEff = if (oldZoom > 0f) zoomScale / oldZoom else 1f
                                                val anchoredX = centroid.x - prevCentroid.x * ratioEff
                                                val anchoredY = centroid.y - prevCentroid.y * ratioEff
                                                val vw = viewportSizePx.width.toFloat().coerceAtLeast(size.width.toFloat())
                                                val vh = viewportSizePx.height.toFloat().coerceAtLeast(size.height.toFloat())
                                                val maxPanX = (vw + size.width) / 2f
                                                val maxPanY = (vh + size.height) / 2f
                                                panOffset = Offset(
                                                    (panOffset.x + anchoredX).coerceIn(-maxPanX, maxPanY.coerceAtLeast(maxPanX)),
                                                    (panOffset.y + anchoredY).coerceIn(-maxPanY, maxPanY)
                                                )
                                                prevCentroid = centroid
                                                prevPinchDist = pinchDist
                                            }
                                            pressed.forEach { it.consume() }
                                            continue
                                        }
                                        if (isTransforming) {
                                            pressed.forEach { it.consume() }
                                            continue
                                        }
                                        if (!canDraw) {
                                            pressed.forEach { it.consume() }
                                            continue
                                        }
                                        // Consume/ignore any extra pointers (e.g. palm) while the pen stroke continues.
                                        pressed.filter { it.id != down.id }.forEach { it.consume() }
                                        val change = pressed.firstOrNull { it.id == down.id } ?: pressed.first()
                                        val px = change.position.x * scaleX
                                        val py = change.position.y * scaleY
                                        val dist = hypot(change.position.x - down.position.x, change.position.y - down.position.y)
                                        if (dist > maxMove) maxMove = dist
                                        viewModel.moveStrokeOrAction(
                                            pageX = px,
                                            pageY = py,
                                            pressure = change.pressure,
                                            pressureCurve = settings.pressureCurve
                                        )
                                        change.consume()
                                    }

                                    if (canDraw && !isTransforming && maxMove < with(density) { 10.dp.toPx() } &&
                                        uiState.activeTool != CanvasTool.ERASER
                                    ) {
                                        // Discard tiny accidental tap stroke and process tap (tape / audio-ink seek)
                                        viewModel.endStrokeOrAction()
                                        viewModel.onCanvasTap(startX, startY)
                                    } else if (canDraw && !isTransforming) {
                                        viewModel.endStrokeOrAction()
                                    }
                                }
                            }
                            .testTag("note_paper_canvas")
                    ) {
                        // Layer 1: Paper Ruling + Committed Strokes + Active Stroke + Smart Tape Masks
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sx = size.width / uiState.page.width
                            val sy = size.height / uiState.page.height

                            drawPaperTemplate(uiState.page.template, sx, sy, uiState.page.width, uiState.page.height, uiState.page.templateSpacing, palette.isDark)

                            uiState.page.strokes.forEach { stroke ->
                                drawVlmStroke(
                                    stroke = stroke,
                                    sx = sx,
                                    sy = sy,
                                    isDarkPaper = palette.isDark,
                                    isActivePlaybackMatch = uiState.playingAudioId != null &&
                                        stroke.audioRefId == uiState.playingAudioId &&
                                        (stroke.audioOffsetMs ?: 0L) <= uiState.playbackPositionMs + 400L
                                )
                            }

                            if (uiState.activeDraftPoints.size >= 2) {
                                val draftStroke = VlmStroke(
                                    id = "draft",
                                    points = uiState.activeDraftPoints,
                                    colorHex = uiState.penColorHex,
                                    strokeWidth = if (uiState.activeTool == CanvasTool.HIGHLIGHTER) {
                                        uiState.strokeWidth * 3.2f
                                    } else {
                                        uiState.strokeWidth
                                    },
                                    isHighlighter = uiState.activeTool == CanvasTool.HIGHLIGHTER,
                                    penStyle = if (uiState.activeTool == CanvasTool.HIGHLIGHTER) {
                                        VlmPenStyle.HIGHLIGHTER
                                    } else {
                                        uiState.penStyle
                                    }
                                )
                                drawVlmStroke(draftStroke, sx, sy, palette.isDark, isActivePlaybackMatch = false)
                            }

                            uiState.page.tapeMasks.forEach { mask ->
                                val left = mask.x * sx
                                val top = mask.y * sy
                                val w = mask.width * sx
                                val h = mask.height * sy
                                if (!mask.isRevealed) {
                                    drawRoundRect(
                                        color = Color(0xFF4C6478),
                                        topLeft = Offset(left, top),
                                        size = Size(w, h),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                    // Subtle diagonal active-recall stripe lines
                                    var stripeX = left + 10.dp.toPx()
                                    while (stripeX < left + w - 6.dp.toPx()) {
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.16f),
                                            start = Offset(stripeX, top + 4.dp.toPx()),
                                            end = Offset((stripeX - h * 0.4f).coerceAtLeast(left + 4.dp.toPx()), top + h - 4.dp.toPx()),
                                            strokeWidth = 1.5.dp.toPx()
                                        )
                                        stripeX += 14.dp.toPx()
                                    }
                                } else {
                                    drawRoundRect(
                                        color = Color(0xFF4C6478).copy(alpha = 0.14f),
                                        topLeft = Offset(left, top),
                                        size = Size(w, h),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                    )
                                    drawRoundRect(
                                        color = Color(0xFF4C6478).copy(alpha = 0.65f),
                                        topLeft = Offset(left, top),
                                        size = Size(w, h),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                        style = Stroke(
                                            width = 1.4.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                        )
                                    )
                                }
                            }

                            uiState.tapeDraftRect?.let { draft ->
                                drawRoundRect(
                                    color = Color(0xFF4C6478).copy(alpha = 0.45f),
                                    topLeft = Offset(draft.x * sx, draft.y * sy),
                                    size = Size(draft.width * sx, draft.height * sy),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )
                            }
                        }

                        // Layer 2: Embedded Interactive 3D (.glb) Cards positioned on page coordinates
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val sx = with(density) { maxWidth.toPx() } / uiState.page.width
                            val sy = with(density) { maxHeight.toPx() } / uiState.page.height

                            uiState.page.embeds.filterIsInstance<VlmEmbed.Model3dGlb>().forEach { glb ->
                                val mesh = uiState.loadedGlbMeshes[glb.id]
                                val cardWidthDp = with(density) { (glb.width * sx).toDp() }.coerceAtLeast(116.dp)
                                val cardHeightDp = with(density) { (glb.height * sy).toDp() }.coerceAtLeast(100.dp)
                                val offsetX = (glb.x * sx).roundToInt()
                                val offsetY = (glb.y * sy).roundToInt()

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF14161B).copy(alpha = 0.90f),
                                    modifier = Modifier
                                        .offset { IntOffset(offsetX, offsetY) }
                                        .width(cardWidthDp)
                                        .height(cardHeightDp)
                                        .border(1.dp, palette.sageBorder, RoundedCornerShape(12.dp))
                                        .pointerInput(glb.id, sx, sy) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                viewModel.moveGlbEmbed(
                                                    embedId = glb.id,
                                                    dxPage = dragAmount.x / sx.coerceAtLeast(0.01f),
                                                    dyPage = dragAmount.y / sy.coerceAtLeast(0.01f)
                                                )
                                            }
                                        }
                                        .clickable { viewModel.openGlbInspect(glb) }
                                        .testTag("canvas_glb_card_${glb.id}")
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
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(8.dp)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .background(Color.Black.copy(alpha = 0.55f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ViewInAr,
                                                contentDescription = null,
                                                tint = palette.sageActive,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = glb.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = VellumMonoFamily,
                                                    fontSize = 10.sp
                                                ),
                                                color = Color(0xFFF2F0EB),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Corner HUD: zoom pill top-left (tap % = Fit Width), page counter top-right.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 10.dp)
                            .testTag("zoom_pill")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0B0D11).copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, Color(0xFFFFFFFF).copy(alpha = 0.10f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
                            ) {
                                Text(
                                    text = "${(zoomScale * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily, fontSize = 12.sp),
                                    color = Color(0xFFF5F5F7),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            zoomScale = (maxW / fitW).coerceIn(0.25f, 5f)
                                            panOffset = Offset.Zero
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("zoom_fit_width")
                                )
                                IconButton(
                                    onClick = { zoomLocked = !zoomLocked },
                                    modifier = Modifier.size(28.dp).testTag("zoom_lock_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = if (zoomLocked) "Unlock zoom" else "Lock zoom",
                                        tint = if (zoomLocked) palette.sageActive else Color(0xFFD3D9E2),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                    val pageCount = uiState.manifest?.pageOrder?.size ?: 1
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp, top = 10.dp)
                            .testTag("page_counter_pill")
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0B0D11).copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, Color(0xFFFFFFFF).copy(alpha = 0.10f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "<",
                                    color = if (pageCount > 1) Color(0xFFF5F5F7) else Color(0xFF5A6270),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily)
                                )
                                Text(
                                    text = " 1/$pageCount ",
                                    color = Color(0xFFF5F5F7),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily, fontSize = 12.sp)
                                )
                                Text(
                                    text = ">",
                                    color = if (pageCount > 1) Color(0xFFF5F5F7) else Color(0xFF5A6270),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily)
                                )
                            }
                        }
                    }

                    // Floating audio: live recorder / saved clips as compact bottom-center pills (not full-width strips).
                    val audioEmbeds = uiState.page.embeds.filterIsInstance<VlmEmbed.AudioWaveform>()
                    if (uiState.isRecording || audioEmbeds.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (uiState.isRecording) {
                                LiveVoiceRecorderCard(
                                    elapsedMs = uiState.recordingElapsedMs,
                                    peaks = uiState.liveWaveformPeaks,
                                    onStop = viewModel::stopRecording
                                )
                            }
                            if (audioEmbeds.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    audioEmbeds.forEach { audio ->
                                        SavedAudioWaveformCard(
                                            embed = audio,
                                            isPlaying = uiState.playingAudioId == audio.id,
                                            playbackPosMs = if (uiState.playingAudioId == audio.id) uiState.playbackPositionMs else 0L,
                                            onTogglePlay = { viewModel.playOrPauseAudio(audio) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

        }
    }

    // Bottom Sheet: Edit Title & Paper Template
    if (showTitleTemplateSheet) {
        TitleAndTemplateBottomSheet(
            currentTitle = uiState.title,
            currentTemplate = uiState.page.template,
            currentSpacing = uiState.page.templateSpacing,
            currentWidth = uiState.page.width,
            currentHeight = uiState.page.height,
            onSave = { newTitle, newTemplate, newSpacing, newWidth, newHeight ->
                viewModel.updateTitle(newTitle)
                viewModel.setTemplate(newTemplate)
                viewModel.setTemplateSpacing(newSpacing)
                viewModel.setPageSize(newWidth, newHeight)
                viewModel.saveNote()
                showTitleTemplateSheet = false
            },
            onDismiss = { showTitleTemplateSheet = false }
        )
    }

    if (showPenSettingsSheet) {
        PenSettingsBottomSheet(
            currentStyle = uiState.penStyle,
            currentWidth = uiState.strokeWidth,
            palmRejection = settings.palmRejection,
            onSelectStyle = { viewModel.setPenStyle(it) },
            onWidthChange = { viewModel.setStrokeWidth(it) },
            onPalmRejectionChange = { onSetPalmRejection(it) },
            onDismiss = { showPenSettingsSheet = false }
        )
    }

    // Bottom Sheet: Insert 3D Model (.glb picker + bundled study models)
    if (showInsert3dSheet) {
        Insert3dModelBottomSheet(
            onPickDeviceGlb = {
                showInsert3dSheet = false
                glbPickerLauncher.launch(arrayOf("model/gltf-binary", "application/octet-stream", "*/*"))
            },
            onSelectPreset = { preset ->
                showInsert3dSheet = false
                viewModel.insertBundledGlb(preset)
            },
            onDismiss = { showInsert3dSheet = false }
        )
    }

    // Bottom Sheet: Interactive 3D Orbit Inspector
    val inspectGlb = uiState.selectedGlbEmbed
    if (inspectGlb != null) {
        val mesh = uiState.loadedGlbMeshes[inspectGlb.id]
        Inspect3dModelBottomSheet(
            embed = inspectGlb,
            mesh = mesh,
            onTransformChange = { yaw, pitch, zoom ->
                viewModel.updateGlbTransform(inspectGlb.id, yaw, pitch, zoom)
            },
            onRemove = {
                viewModel.removeGlbEmbed(inspectGlb.id)
            },
            onDismiss = {
                viewModel.saveNote()
                viewModel.closeGlbInspect()
            }
        )
    }
}

@Composable
private fun ToolDockButton(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    accentOverride: Color? = null
) {
    val palette = VellumTheme.palette
    val activeColor = accentOverride ?: palette.sageActive
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(42.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) activeColor.copy(alpha = 0.20f) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, activeColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else palette.secondaryInk,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) palette.primaryInk else palette.secondaryInk,
            maxLines = 1
        )
    }
}

@Composable
private fun LiveVoiceRecorderCard(
    elapsedMs: Long,
    peaks: List<Float>,
    onStop: () -> Unit
) {
    val palette = VellumTheme.palette
    val pulseTransition = rememberInfiniteTransition(label = "rec_pulse")
    val pulsePhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 900, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "rec_wave_phase"
    )
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 550, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "rec_dot_alpha"
    )
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(AccentTerracottaPrimary.copy(alpha = 0.16f))
            .border(1.dp, AccentTerracottaPrimary.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .clickable(onClick = onStop)
            .padding(horizontal = 12.dp)
            .testTag("live_voice_recorder_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(AccentTerracottaPrimary.copy(alpha = dotAlpha))
        )
        Icon(
            imageVector = Icons.Outlined.Stop,
            contentDescription = "Stop recording",
            tint = AccentTerracottaPrimary,
            modifier = Modifier.size(18.dp)
        )
        WaveformBars(
            peaks = peaks,
            progressFraction = 1f,
            activeColor = AccentTerracottaPrimary,
            inactiveColor = palette.cardBorder,
            modifier = Modifier.width(88.dp).height(22.dp),
            livePulsePhase = pulsePhase
        )
        Text(
            text = formatDurationMs(elapsedMs),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
            color = palette.primaryInk
        )
    }
}

@Composable
private fun SavedAudioWaveformCard(
    embed: VlmEmbed.AudioWaveform,
    isPlaying: Boolean,
    playbackPosMs: Long,
    onTogglePlay: () -> Unit
) {
    val palette = VellumTheme.palette
    val progress = if (embed.durationMs > 0L && isPlaying) {
        (playbackPosMs.toFloat() / embed.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isPlaying) palette.sageChipBg else palette.cardSurface)
            .border(
                width = 1.dp,
                color = if (isPlaying) palette.sageBorder else palette.cardBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onTogglePlay)
            .padding(horizontal = 12.dp)
            .testTag("audio_waveform_card_${embed.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
            contentDescription = stringResource(R.string.cd_voice_play),
            tint = palette.sageActive,
            modifier = Modifier.size(20.dp)
        )
        Icon(
            imageVector = Icons.Outlined.GraphicEq,
            contentDescription = null,
            tint = palette.secondaryInk,
            modifier = Modifier.size(16.dp)
        )
        WaveformBars(
            peaks = embed.waveformPeaks,
            progressFraction = progress,
            activeColor = palette.sageActive,
            inactiveColor = palette.mutedInk.copy(alpha = 0.55f),
            modifier = Modifier.width(86.dp).height(22.dp)
        )
        Text(
            text = formatDurationMs(if (isPlaying) playbackPosMs else embed.durationMs),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
            color = palette.primaryInk
        )
    }
}

@Composable
private fun WaveformBars(
    peaks: List<Float>,
    progressFraction: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
    livePulsePhase: Float = -1f
) {
    Canvas(modifier = modifier) {
        val sampleCount = 24
        val barWidth = (size.width / sampleCount) * 0.58f
        val step = size.width / sampleCount
        for (i in 0 until sampleCount) {
            val idx = if (peaks.isEmpty()) 0 else (i * peaks.size / sampleCount).coerceIn(0, peaks.lastIndex)
            val baseAmp = (peaks.getOrNull(idx) ?: 0.25f).coerceIn(0.15f, 1f)
            val amp = if (livePulsePhase >= 0f) {
                val wave = 0.78f + 0.22f * kotlin.math.sin((i + livePulsePhase * 24f) * 0.85f)
                (baseAmp * wave).coerceIn(0.12f, 1f)
            } else baseAmp
            val barH = size.height * amp
            val x = i * step
            val y = (size.height - barH) / 2f
            val isLit = (i.toFloat() / sampleCount) <= progressFraction
            drawRoundRect(
                color = if (isLit) activeColor else inactiveColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorBottomSheetShell(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = VellumTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bottomSheetSurface,
        contentColor = palette.primaryInk,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val r = 28.dp.toPx().coerceAtMost(size.width * 0.3f)
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.75f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(r, 1.dp.toPx()),
                        end = Offset((size.width - r).coerceAtLeast(r), 1.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (palette.isDark) Color.White.copy(alpha = 0.24f) else palette.cardBorder)
                )
            }
            content()
        }
    }
}

@Composable
private fun PenSettingsBottomSheet(
    currentStyle: VlmPenStyle,
    currentWidth: Float,
    palmRejection: Boolean,
    onSelectStyle: (VlmPenStyle) -> Unit,
    onWidthChange: (Float) -> Unit,
    onPalmRejectionChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val penStyles = listOf(
        VlmPenStyle.BALLPOINT to "Ballpoint",
        VlmPenStyle.FOUNTAIN to "Fountain",
        VlmPenStyle.PENCIL to "Pencil",
        VlmPenStyle.DASHED to "Dashed",
        VlmPenStyle.DOTTED to "Dotted"
    )
    EditorBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Pen Settings",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                color = palette.primaryInk
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Applies to the Pen tool. Use the Mark tool for the highlighter.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryInk
            )
            Spacer(modifier = Modifier.height(16.dp))
            penStyles.chunked(3).forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowStyles.forEach { (style, label) ->
                        val selected = currentStyle == style
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.sageChipBg else palette.cardSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.sageBorder else palette.cardBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectStyle(style) }
                                .testTag("pen_style_" + style.name.lowercase()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.primaryInk else palette.secondaryInk,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Stroke Width",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.secondaryInk,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = currentWidth.roundToInt().toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                    color = palette.primaryInk
                )
            }
            Slider(
                value = currentWidth,
                onValueChange = onWidthChange,
                valueRange = 2f..24f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.sageAccent,
                    activeTrackColor = palette.sageAccent,
                    inactiveTrackColor = palette.cardBorder
                ),
                modifier = Modifier.testTag("pen_width_slider")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Stylus Only (Palm Rejection)",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.primaryInk
                    )
                    Text(
                        text = "Pen draws; touch only pans and zooms. Off lets fingers draw.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryInk
                    )
                }
                Switch(
                    checked = palmRejection,
                    onCheckedChange = onPalmRejectionChange,
                    modifier = Modifier.testTag("palm_rejection_switch"),
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.sageAccent
                    )
                )
            }
        }
    }
}

@Composable
private fun TitleAndTemplateBottomSheet(
    currentTitle: String,
    currentTemplate: PageTemplate,
    currentSpacing: Float,
    currentWidth: Float,
    currentHeight: Float,
    onSave: (String, PageTemplate, Float, Float, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var titleInput by remember(currentTitle) { mutableStateOf(currentTitle) }
    var selectedTemplate by remember(currentTemplate) { mutableStateOf(currentTemplate) }
    var selectedSpacing by remember(currentSpacing) { mutableStateOf(currentSpacing) }
    var widthInput by remember(currentWidth) { mutableStateOf(currentWidth.roundToInt().toString()) }
    var heightInput by remember(currentHeight) { mutableStateOf(currentHeight.roundToInt().toString()) }
    val sizePresets = listOf(
        Triple("A4", 2100f, 2970f),
        Triple("A5", 1480f, 2100f),
        Triple("Letter", 2160f, 2790f),
        Triple("Square", 1400f, 1400f),
        Triple("16:9", 1920f, 1080f)
    )

    EditorBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Note Properties",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                color = palette.primaryInk
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                singleLine = true,
                label = { Text("Note Title") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.sageAccent,
                    unfocusedBorderColor = palette.cardBorder,
                    focusedTextColor = palette.primaryInk,
                    unfocusedTextColor = palette.primaryInk
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Paper Template",
                style = MaterialTheme.typography.labelLarge,
                color = palette.secondaryInk
            )
            Spacer(modifier = Modifier.height(10.dp))
            PageTemplate.entries.chunked(3).forEach { rowTemplates ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowTemplates.forEach { tmpl ->
                        val selected = selectedTemplate == tmpl
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) palette.sageChipBg else palette.cardSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) palette.sageBorder else palette.cardBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedTemplate = tmpl },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tmpl.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.primaryInk else palette.secondaryInk,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (selectedTemplate != PageTemplate.BLANK) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Line Spacing",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.secondaryInk,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = selectedSpacing.roundToInt().toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily),
                        color = palette.primaryInk
                    )
                }
                Slider(
                    value = selectedSpacing,
                    onValueChange = { selectedSpacing = it },
                    valueRange = 24f..96f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.sageAccent,
                        activeTrackColor = palette.sageAccent,
                        inactiveTrackColor = palette.cardBorder
                    ),
                    modifier = Modifier.testTag("template_spacing_slider")
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Page Size",
                style = MaterialTheme.typography.labelLarge,
                color = palette.secondaryInk
            )
            Spacer(modifier = Modifier.height(10.dp))
            sizePresets.chunked(3).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowPresets.forEach { (label, presetW, presetH) ->
                        val isActive = widthInput.toFloatOrNull() == presetW && heightInput.toFloatOrNull() == presetH
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) palette.sageChipBg else palette.cardSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (isActive) palette.sageBorder else palette.cardBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    widthInput = presetW.roundToInt().toString()
                                    heightInput = presetH.roundToInt().toString()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) palette.primaryInk else palette.secondaryInk
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = widthInput,
                    onValueChange = { widthInput = it },
                    singleLine = true,
                    label = { Text("Width") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.sageAccent,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.primaryInk,
                        unfocusedTextColor = palette.primaryInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("page_width_input")
                )
                OutlinedTextField(
                    value = heightInput,
                    onValueChange = { heightInput = it },
                    singleLine = true,
                    label = { Text("Height") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.sageAccent,
                        unfocusedBorderColor = palette.cardBorder,
                        focusedTextColor = palette.primaryInk,
                        unfocusedTextColor = palette.primaryInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("page_height_input")
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { val tmp = widthInput; widthInput = heightInput; heightInput = tmp },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp).testTag("page_swap_orientation")
            ) {
                Text("Swap Orientation", color = palette.primaryInk)
            }
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = {
                onSave(
                    titleInput,
                    selectedTemplate,
                    selectedSpacing,
                    widthInput.toFloatOrNull() ?: currentWidth,
                    heightInput.toFloatOrNull() ?: currentHeight
                )
            },
                enabled = titleInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Apply Changes", color = Color(0xFFF2F0EB))
            }
        }
    }
}

@Composable
private fun Insert3dModelBottomSheet(
    onPickDeviceGlb: () -> Unit,
    onSelectPreset: (BundledGlbPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    EditorBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Insert 3D Model (.glb)",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                color = palette.primaryInk
            )
            Text(
                text = "Import a .glb mesh from device storage or insert a bundled study model into this .vlm note.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryInk
            )

            OutlinedButton(
                onClick = onPickDeviceGlb,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_device_glb_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FileOpen,
                    contentDescription = null,
                    tint = palette.sageActive,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pick .glb File from Device", color = palette.primaryInk)
            }

            Text(
                text = "Bundled Study Models",
                style = MaterialTheme.typography.labelLarge,
                color = palette.secondaryInk,
                modifier = Modifier.padding(top = 4.dp)
            )

            BundledGlbPreset.entries.forEach { preset ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.cardSurface)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                        .clickable { onSelectPreset(preset) }
                        .padding(horizontal = 14.dp)
                        .testTag("insert_bundled_glb_${preset.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ViewInAr,
                        contentDescription = null,
                        tint = palette.sageActive,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.displayLabel,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryInk
                        )
                        Text(
                            text = preset.fileName,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = palette.mutedInk
                        )
                    }
                    Text(
                        text = "Insert",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.sageActive
                    )
                }
            }
        }
    }
}

@Composable
private fun Inspect3dModelBottomSheet(
    embed: VlmEmbed.Model3dGlb,
    mesh: GlbMeshData?,
    onTransformChange: (yaw: Float, pitch: Float, zoom: Float) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    EditorBottomSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = embed.label,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                        color = palette.primaryInk
                    )
                    Text(
                        text = "Drag to rotate · Yaw ${embed.yaw.roundToInt()}° · Pitch ${embed.pitch.roundToInt()}°",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                        color = palette.secondaryInk
                    )
                }
                IconButton(onClick = { onTransformChange(26f, -18f, 1f) }) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reset camera",
                        tint = palette.secondaryInk
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove 3D model",
                        tint = AccentTerracottaPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.recessedWell)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                    .pointerInput(embed.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onTransformChange(
                                embed.yaw + dragAmount.x * 0.45f,
                                embed.pitch + dragAmount.y * 0.45f,
                                embed.zoom
                            )
                        }
                    }
            ) {
                if (mesh != null) {
                    GlbCanvasRenderer(
                        mesh = mesh,
                        yawDegrees = embed.yaw,
                        pitchDegrees = embed.pitch,
                        zoom = embed.zoom,
                        accentColor = palette.sageActive,
                        isDarkPaper = palette.isDark,
                        modifier = Modifier.fillMaxSize().padding(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Zoom",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.secondaryInk,
                    modifier = Modifier.width(52.dp)
                )
                Slider(
                    value = embed.zoom,
                    onValueChange = { onTransformChange(embed.yaw, embed.pitch, it) },
                    valueRange = 0.6f..2.2f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.sageActive,
                        activeTrackColor = palette.sageAccent
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Save Angle to Page", color = Color(0xFFF2F0EB))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPaperTemplate(
    template: PageTemplate,
    sx: Float,
    sy: Float,
    pageW: Float,
    pageH: Float,
    spacing: Float,
    isDark: Boolean
) {
    // Theme-aware contrast on the cream paper surface (paper stays light in both themes for ink legibility).
    val lineColor = if (isDark) Color(0xFFCFC8B8) else Color(0xFFDFDBD0)
    val dotColor = if (isDark) Color(0xFFB7B09E) else Color(0xFFC8C3B6)
    val marginX = pageW * 0.042f
    val rightX = pageW * 0.958f
    val topY = pageH * 0.055f
    val bottomY = pageH * 0.966f
    val step = spacing.coerceIn(24f, 96f)
    fun ruledLines(fromX: Float, toX: Float, fromY: Float, toY: Float, stepY: Float, color: Color, widthDp: Float) {
        var y = fromY
        while (y < toY) {
            drawLine(color = color, start = Offset(fromX * sx, y * sy), end = Offset(toX * sx, y * sy), strokeWidth = widthDp.dp.toPx())
            y += stepY
        }
    }
    when (template) {
        PageTemplate.BLANK -> Unit
        PageTemplate.RULED -> {
            ruledLines(marginX + pageW * 0.054f, rightX, topY + step, bottomY, step, lineColor, 1f)
            drawLine(
                color = AccentTerracottaPrimary.copy(alpha = 0.28f),
                start = Offset(pageW * 0.096f * sx, pageH * 0.035f * sy),
                end = Offset(pageW * 0.096f * sx, bottomY * sy),
                strokeWidth = 1.2.dp.toPx()
            )
        }
        PageTemplate.NARROW_RULED -> {
            ruledLines(marginX + pageW * 0.054f, rightX, topY + step * 0.62f, bottomY, step * 0.62f, lineColor, 0.9f)
            drawLine(
                color = AccentTerracottaPrimary.copy(alpha = 0.28f),
                start = Offset(pageW * 0.096f * sx, pageH * 0.035f * sy),
                end = Offset(pageW * 0.096f * sx, bottomY * sy),
                strokeWidth = 1.2.dp.toPx()
            )
        }
        PageTemplate.GRID -> {
            var x = step
            while (x < rightX) {
                drawLine(
                    color = lineColor.copy(alpha = 0.72f),
                    start = Offset(x * sx, topY * sy),
                    end = Offset(x * sx, bottomY * sy),
                    strokeWidth = 0.8.dp.toPx()
                )
                x += step
            }
            ruledLines(marginX, rightX, step, bottomY, step, lineColor.copy(alpha = 0.72f), 0.8f)
        }
        PageTemplate.DOTTED -> {
            var x = pageW * 0.056f
            while (x < rightX) {
                var y = pageH * 0.06f
                while (y < bottomY) {
                    drawCircle(color = dotColor, radius = 1.6.dp.toPx(), center = Offset(x * sx, y * sy))
                    y += step
                }
                x += step
            }
        }
        PageTemplate.CORNELL -> {
            val headerY = pageH * 0.10f
            val cueX = pageW * 0.34f
            val summaryY = pageH * 0.82f
            val strong = lineColor.copy(alpha = 0.95f)
            // Header rule + cue column + summary box
            drawLine(color = strong, start = Offset(marginX * sx, headerY * sy), end = Offset(rightX * sx, headerY * sy), strokeWidth = 1.4.dp.toPx())
            drawLine(color = strong, start = Offset(cueX * sx, headerY * sy), end = Offset(cueX * sx, summaryY * sy), strokeWidth = 1.2.dp.toPx())
            drawLine(color = strong, start = Offset(marginX * sx, summaryY * sy), end = Offset(rightX * sx, summaryY * sy), strokeWidth = 1.4.dp.toPx())
            ruledLines(cueX + pageW * 0.02f, rightX, headerY + step, summaryY - step * 0.4f, step, lineColor, 1f)
            ruledLines(marginX, rightX, summaryY + step, bottomY, step, lineColor, 1f)
            // Cue-column dots aligned to note lines
            var cy = headerY + step
            while (cy < summaryY - step * 0.4f) {
                drawCircle(color = dotColor, radius = 1.6.dp.toPx(), center = Offset((marginX + pageW * 0.02f) * sx, cy * sy))
                cy += step
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVlmStroke(
    stroke: VlmStroke,
    sx: Float,
    sy: Float,
    isDarkPaper: Boolean = false,
    isActivePlaybackMatch: Boolean
) {
    if (stroke.points.size < 2) return
    val baseColor = parseHexColor(stroke.colorHex, Color(0xFF1E2325))
    val effectiveStyle = if (stroke.isHighlighter) VlmPenStyle.HIGHLIGHTER else stroke.penStyle
    val playbackColor = if (isActivePlaybackMatch) AccentSagePrimary else baseColor
    val baseW = stroke.strokeWidth * sx
    val avgPressure = stroke.points.map { it.pressure }.average().toFloat().coerceIn(0.4f, 1.4f)

    fun buildPath(): Path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x * sx, first.y * sy)
        for (i in 1 until stroke.points.size) {
            val pt = stroke.points[i]
            lineTo(pt.x * sx, pt.y * sy)
        }
    }

    when (effectiveStyle) {
        VlmPenStyle.FOUNTAIN -> {
            // Velocity + pressure sensitive tapered width, drawn segment-by-segment.
            for (i in 1 until stroke.points.size) {
                val p0 = stroke.points[i - 1]
                val p1 = stroke.points[i]
                val segLen = hypot(p1.x - p0.x, p1.y - p0.y)
                val speedThin = (segLen / 55f).coerceIn(0f, 0.85f)
                val segPressure = ((p0.pressure + p1.pressure) / 2f).coerceIn(0.35f, 1.4f)
                val widthFactor = (segPressure * (1.45f - speedThin)).coerceIn(0.3f, 1.7f)
                drawLine(
                    color = playbackColor,
                    start = Offset(p0.x * sx, p0.y * sy),
                    end = Offset(p1.x * sx, p1.y * sy),
                    strokeWidth = (baseW * widthFactor).coerceAtLeast(0.6.dp.toPx()),
                    cap = StrokeCap.Round
                )
            }
            // Round joints so tapered segments blend smoothly.
            stroke.points.forEach { pt ->
                drawCircle(
                    color = playbackColor,
                    radius = (baseW * pt.pressure.coerceIn(0.35f, 1.4f) * 0.55f).coerceAtLeast(0.5.dp.toPx()),
                    center = Offset(pt.x * sx, pt.y * sy)
                )
            }
        }
        VlmPenStyle.HIGHLIGHTER -> {
            drawPath(
                path = buildPath(),
                color = playbackColor,
                style = Stroke(width = baseW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                alpha = if (isDarkPaper) 0.30f else 0.38f,
                blendMode = if (isDarkPaper) androidx.compose.ui.graphics.BlendMode.SrcOver else androidx.compose.ui.graphics.BlendMode.Multiply
            )
        }
        VlmPenStyle.PENCIL -> {
            drawPath(
                path = buildPath(),
                color = playbackColor.copy(alpha = 0.16f),
                style = Stroke(width = baseW * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = buildPath(),
                color = playbackColor.copy(alpha = 0.55f),
                style = Stroke(
                    width = baseW * 0.75f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(baseW * 0.9f, baseW * 0.45f))
                )
            )
        }
        VlmPenStyle.DASHED -> {
            drawPath(
                path = buildPath(),
                color = playbackColor,
                style = Stroke(
                    width = baseW * avgPressure.coerceIn(0.85f, 1.15f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(baseW * 2.4f, baseW * 1.7f))
                )
            )
        }
        VlmPenStyle.DOTTED -> {
            drawPath(
                path = buildPath(),
                color = playbackColor,
                style = Stroke(
                    width = baseW * avgPressure.coerceIn(0.85f, 1.15f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, baseW * 1.9f))
                )
            )
        }
        VlmPenStyle.BALLPOINT -> {
            drawPath(
                path = buildPath(),
                color = playbackColor,
                style = Stroke(
                    width = baseW * avgPressure.coerceIn(0.85f, 1.15f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
    if (stroke.audioRefId != null) {
        val start = stroke.points.first()
        drawCircle(
            color = AccentTerracottaPrimary.copy(alpha = 0.8f),
            radius = 3.2.dp.toPx(),
            center = Offset(start.x * sx, start.y * sy)
        )
    }
}

private fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching { Color(hex.toColorInt()) }.getOrElse { fallback }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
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
