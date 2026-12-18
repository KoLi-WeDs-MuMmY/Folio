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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.vlm.VlmStroke
import com.example.feature.editor.viewmodel.CanvasTool
import com.example.feature.editor.viewmodel.NoteEditorUiState
import com.example.feature.editor.viewmodel.NoteEditorViewModel
import com.example.ui.components.FloatingIslandSurface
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
    onShareVlmFile: (File) -> Unit,
    onNavigateBack: () -> Unit
) {
    val palette = VellumTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showTitleTemplateSheet by remember { mutableStateOf(false) }
    var showInsert3dSheet by remember { mutableStateOf(false) }
    var permissionHintBanner by remember { mutableStateOf<String?>(null) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.rootBackdrop)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
            .testTag("note_canvas_screen_root"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Floating Top Bar Island (R=24.dp)
        FloatingIslandSurface(
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = exitAndSave,
                    modifier = Modifier.testTag("editor_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_library),
                        tint = palette.primaryInk
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showTitleTemplateSheet = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("editor_title_button")
                ) {
                    Text(
                        text = uiState.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${uiState.page.template.name.lowercase().replaceFirstChar { it.uppercase() }} Paper · Tap to edit",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                        color = palette.secondaryInk,
                        maxLines = 1
                    )
                }

                if (uiState.isRecording) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AccentTerracottaPrimary.copy(alpha = 0.22f),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .border(1.dp, AccentTerracottaPrimary, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = "REC ${formatDurationMs(uiState.recordingElapsedMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = AccentTerracottaPrimary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = viewModel::undoLast,
                    modifier = Modifier.testTag("editor_undo_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo stroke",
                        tint = palette.secondaryInk
                    )
                }

                IconButton(
                    onClick = { viewModel.saveNote() },
                    modifier = Modifier.testTag("editor_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = "Save note package",
                        tint = if (uiState.isSaving) palette.sageActive else palette.secondaryInk
                    )
                }

                IconButton(
                    onClick = {
                        scope.launch {
                            val file = viewModel.saveAndGetVlmFile()
                            if (file != null) onShareVlmFile(file)
                        }
                    },
                    modifier = Modifier.testTag("editor_share_vlm_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share .vlm package",
                        tint = palette.sageActive
                    )
                }
            }
        }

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

        // Detached Main Paper Canvas Island (R=24.dp)
        FloatingIslandSurface(
            cornerRadius = 24.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Interactive Archival Sheet Viewport
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val sheetAspect = uiState.page.width / uiState.page.height
                    val density = LocalDensity.current
                    val maxW = maxWidth
                    val maxH = maxHeight
                    val sheetModifier = if (maxW / maxH > sheetAspect) {
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(sheetAspect)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(sheetAspect)
                    }

                    Box(
                        modifier = sheetModifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFAF8F3))
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                            .pointerInput(uiState.activeTool, settings.palmRejection, settings.pressureCurve) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    // Palm rejection ignores non-stylus multi-touch if enabled when stylus is preferred
                                    if (settings.palmRejection && down.type == PointerType.Unknown) {
                                        return@awaitEachGesture
                                    }
                                    val scaleX = uiState.page.width / size.width.toFloat().coerceAtLeast(1f)
                                    val scaleY = uiState.page.height / size.height.toFloat().coerceAtLeast(1f)
                                    val startX = down.position.x * scaleX
                                    val startY = down.position.y * scaleY
                                    var maxMove = 0f

                                    viewModel.beginStrokeOrAction(
                                        pageX = startX,
                                        pageY = startY,
                                        pressure = down.pressure,
                                        pressureCurve = settings.pressureCurve
                                    )

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                            ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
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

                                    if (maxMove < with(density) { 10.dp.toPx() } &&
                                        uiState.activeTool != CanvasTool.ERASER
                                    ) {
                                        // Discard tiny accidental tap stroke and process tap (tape / audio-ink seek)
                                        viewModel.endStrokeOrAction()
                                        viewModel.onCanvasTap(startX, startY)
                                    } else {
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

                            drawPaperTemplate(uiState.page.template, sx, sy)

                            uiState.page.strokes.forEach { stroke ->
                                drawVlmStroke(
                                    stroke = stroke,
                                    sx = sx,
                                    sy = sy,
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
                                    isHighlighter = uiState.activeTool == CanvasTool.HIGHLIGHTER
                                )
                                drawVlmStroke(draftStroke, sx, sy, isActivePlaybackMatch = false)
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
                }

                // Visual Voice Notes Strip (Live Recorder Waveform OR Saved AUDIO_WAVEFORM Cards)
                val audioEmbeds = uiState.page.embeds.filterIsInstance<VlmEmbed.AudioWaveform>()
                if (uiState.isRecording || audioEmbeds.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.isRecording) {
                            LiveVoiceRecorderCard(
                                elapsedMs = uiState.recordingElapsedMs,
                                peaks = uiState.liveWaveformPeaks,
                                onStop = viewModel::stopRecording
                            )
                        }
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

        // Detached Floating Tool Dock Island (R=28.dp)
        FloatingIslandSurface(
            cornerRadius = 28.dp,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(if (uiState.isToolbarCollapsed) 48.dp else 66.dp)
        ) {
            if (uiState.isToolbarCollapsed) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { viewModel.toggleToolbarCollapsed() }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${uiState.activeTool.label} active · Tap to expand dock",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.secondaryInk
                    )
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Expand toolbar",
                        tint = palette.sageActive,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToolDockButton(
                        selected = uiState.activeTool == CanvasTool.PEN,
                        icon = Icons.Outlined.Edit,
                        label = "Pen",
                        onClick = { viewModel.selectTool(CanvasTool.PEN) },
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

                    // Ink swatches
                    val inkSwatches = listOf("#1E2325", "#5B7E6C", "#4C6478", "#B06756", "#A68449")
                    inkSwatches.forEach { hex ->
                        val isColorSelected = uiState.penColorHex.equals(hex, ignoreCase = true) &&
                            (uiState.activeTool == CanvasTool.PEN || uiState.activeTool == CanvasTool.HIGHLIGHTER)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex, Color(0xFF1E2325)))
                                .border(
                                    width = if (isColorSelected) 2.5.dp else 1.dp,
                                    color = if (isColorSelected) palette.primaryInk else palette.cardBorder,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.selectPenColor(hex) }
                                .testTag("ink_swatch_$hex")
                        )
                    }

                    // Voice Note Record Toggle
                    ToolDockButton(
                        selected = uiState.isRecording,
                        icon = if (uiState.isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                        label = if (uiState.isRecording) "Stop" else "Voice",
                        accentOverride = if (uiState.isRecording) AccentTerracottaPrimary else null,
                        onClick = {
                            if (uiState.isRecording) {
                                viewModel.stopRecording()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    viewModel.startRecording(context)
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        testTag = "tool_voice_record"
                    )

                    // Insert 3D Model (.glb)
                    ToolDockButton(
                        selected = false,
                        icon = Icons.Outlined.ViewInAr,
                        label = "3D",
                        onClick = { showInsert3dSheet = true },
                        testTag = "tool_insert_3d"
                    )

                    if (settings.autoCollapseToolbar) {
                        IconButton(onClick = viewModel::toggleToolbarCollapsed) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = "Collapse dock",
                                tint = palette.secondaryInk,
                                modifier = Modifier.size(18.dp)
                            )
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
            onSave = { newTitle, newTemplate ->
                viewModel.updateTitle(newTitle)
                viewModel.setTemplate(newTemplate)
                viewModel.saveNote()
                showTitleTemplateSheet = false
            },
            onDismiss = { showTitleTemplateSheet = false }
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
            .height(50.dp)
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
            modifier = Modifier.width(88.dp).height(22.dp)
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
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sampleCount = 24
        val barWidth = (size.width / sampleCount) * 0.58f
        val step = size.width / sampleCount
        for (i in 0 until sampleCount) {
            val idx = if (peaks.isEmpty()) 0 else (i * peaks.size / sampleCount).coerceIn(0, peaks.lastIndex)
            val amp = (peaks.getOrNull(idx) ?: 0.25f).coerceIn(0.15f, 1f)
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
private fun TitleAndTemplateBottomSheet(
    currentTitle: String,
    currentTemplate: PageTemplate,
    onSave: (String, PageTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var titleInput by remember(currentTitle) { mutableStateOf(currentTitle) }
    var selectedTemplate by remember(currentTemplate) { mutableStateOf(currentTemplate) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PageTemplate.entries.forEach { tmpl ->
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
                            text = tmpl.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) palette.primaryInk else palette.secondaryInk
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = { onSave(titleInput, selectedTemplate) },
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
    sy: Float
) {
    val lineColor = Color(0xFFDFDBD0)
    when (template) {
        PageTemplate.BLANK -> Unit
        PageTemplate.RULED -> {
            var y = 80f
            while (y < 1120f) {
                drawLine(
                    color = lineColor,
                    start = Offset(42f * sx, y * sy),
                    end = Offset(958f * sx, y * sy),
                    strokeWidth = 1.dp.toPx()
                )
                y += 44f
            }
            drawLine(
                color = AccentTerracottaPrimary.copy(alpha = 0.28f),
                start = Offset(96f * sx, 40f * sy),
                end = Offset(96f * sx, 1110f * sy),
                strokeWidth = 1.2.dp.toPx()
            )
        }
        PageTemplate.GRID -> {
            val step = 44f
            var x = step
            while (x < 980f) {
                drawLine(
                    color = lineColor.copy(alpha = 0.72f),
                    start = Offset(x * sx, 36f * sy),
                    end = Offset(x * sx, 1114f * sy),
                    strokeWidth = 0.8.dp.toPx()
                )
                x += step
            }
            var y = step
            while (y < 1120f) {
                drawLine(
                    color = lineColor.copy(alpha = 0.72f),
                    start = Offset(36f * sx, y * sy),
                    end = Offset(964f * sx, y * sy),
                    strokeWidth = 0.8.dp.toPx()
                )
                y += step
            }
        }
        PageTemplate.DOTTED -> {
            var x = 56f
            while (x < 960f) {
                var y = 64f
                while (y < 1100f) {
                    drawCircle(
                        color = Color(0xFFC8C3B6),
                        radius = 1.6.dp.toPx(),
                        center = Offset(x * sx, y * sy)
                    )
                    y += 42f
                }
                x += 42f
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawVlmStroke(
    stroke: VlmStroke,
    sx: Float,
    sy: Float,
    isActivePlaybackMatch: Boolean
) {
    if (stroke.points.size < 2) return
    val baseColor = parseHexColor(stroke.colorHex, Color(0xFF1E2325))
    val drawColor = when {
        stroke.isHighlighter -> baseColor.copy(alpha = 0.32f)
        isActivePlaybackMatch -> AccentSagePrimary
        else -> baseColor
    }
    val path = Path().apply {
        val first = stroke.points.first()
        moveTo(first.x * sx, first.y * sy)
        for (i in 1 until stroke.points.size) {
            val pt = stroke.points[i]
            lineTo(pt.x * sx, pt.y * sy)
        }
    }
    val avgPressure = stroke.points.map { it.pressure }.average().toFloat().coerceIn(0.4f, 1.4f)
    drawPath(
        path = path,
        color = drawColor,
        style = Stroke(
            width = stroke.strokeWidth * sx * avgPressure,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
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
