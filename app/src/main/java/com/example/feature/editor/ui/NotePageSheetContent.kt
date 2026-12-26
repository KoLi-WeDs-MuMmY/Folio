package com.example.feature.editor.ui

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.settings.LassoMode
import com.example.core.vlm.VlmBgFitMode
import com.example.core.vlm.VlmEmbed
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmTextBox
import com.example.feature.editor.engine.LiveInkController
import com.example.feature.editor.engine.MagicStrokeAnim
import com.example.feature.editor.engine.PageZoneCache
import com.example.feature.editor.engine.computeStrokesBounds
import com.example.feature.editor.engine.drawPageTemplateStyled
import com.example.feature.editor.engine.drawRealisticStroke
import com.example.feature.editor.engine.parseHexColorSafe
import com.example.feature.editor.viewmodel.NoteEditorUiState
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Computes combined bounding rect in page coordinates for all selected strokes, text boxes, tapes, and embeds. */
fun computeSelectionBounds(page: VlmPageJson, uiState: NoteEditorUiState): Rect? {
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var maxY = Float.MIN_VALUE
    var found = false

    fun expand(l: Float, t: Float, r: Float, b: Float) {
        found = true
        minX = min(minX, l)
        minY = min(minY, t)
        maxX = max(maxX, r)
        maxY = max(maxY, b)
    }

    computeStrokesBounds(page.strokes.filter { it.id in uiState.selectedStrokeIds })?.let {
        expand(it.left, it.top, it.right, it.bottom)
    }
    page.textBoxes.filter { it.id in uiState.selectedTextBoxIds }.forEach {
        expand(it.x, it.y, it.x + it.width, it.y + 64f)
    }
    page.tapeMasks.filter { it.id in uiState.selectedTapeIds }.forEach {
        expand(it.x, it.y, it.x + it.width, it.y + it.height)
    }
    page.embeds.filter { it.id in uiState.selectedEmbedIds }.forEach { e ->
        when (e) {
            is VlmEmbed.ImageEmbed -> expand(e.x, e.y, e.x + e.width, e.y + e.height)
            is VlmEmbed.AudioWaveform -> expand(e.x, e.y, e.x + e.width, e.y + 92f)
            is VlmEmbed.Model3dGlb -> expand(e.x, e.y, e.x + e.width, e.y + e.height)
            is VlmEmbed.WebClip -> expand(e.x, e.y, e.x + e.width, e.y + 72f)
            is VlmEmbed.VideoEmbed -> expand(e.x, e.y, e.x + e.width, e.y + e.height)
            is VlmEmbed.Unknown -> Unit
        }
    }
    return if (found) Rect(minX, minY, maxX, maxY) else null
}

/**
 * Production multi-layer Vellum note page sheet:
 * - Layer 0: Template ruling or custom background image
 * - Layer 1 (BASE / DRY): 2x3 (6-zone) offscreen bitmap tile cache with viewport culling
 * - Layer 2 (CONTENT): Clean Image embeds (drag-isolated, no direct buttons), Text boxes,
 *   clean Voice Note cards (tap plays, long-press selects), Web clips, 3D GLB models
 * - Layer 3 (LIVE / WET): Zero-recomposition overlay reading [LiveInkController] directly for
 *   active wet stroke, velocity-predicted tip, Magic Pen fades, lasso loop/box, & marching ants!
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotePageSheetContent(
    page: VlmPageJson,
    isActivePage: Boolean,
    pageIndex: Int,
    fitWPx: Float,
    fitHPx: Float,
    uiState: NoteEditorUiState,
    zoneCache: PageZoneCache,
    liveInk: LiveInkController,
    visiblePageRect: RectF?,
    marchingAntsPhase: Float,
    magicNowMs: Long,
    onObjectGestureActiveChanged: (Boolean) -> Unit,
    onSelectSingleEmbed: (String) -> Unit,
    onSelectSingleTextBox: (String) -> Unit,
    onMoveSelectionStart: () -> Unit,
    onMoveSelection: (dxPage: Float, dyPage: Float) -> Unit,
    isLassoResizeActive: Boolean = false,
    onScaleSelectionFromAnchor: (factor: Float, anchorX: Float, anchorY: Float) -> Unit = { _, _, _ -> },
    onMoveImage: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onMoveTextBox: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onResizeTextBox: (id: String, dxPage: Float) -> Unit = { _, _ -> },
    onUpdateInlineText: (id: String, text: String) -> Unit = { _, _ -> },
    onStartInlineEditTextBox: (id: String) -> Unit = {},
    onCommitInlineTextBox: () -> Unit = {},
    onDeleteTextBox: (id: String) -> Unit = {},
    onUpdateTextBoxStyle: (id: String, fontSizeSp: Float?, isBold: Boolean?) -> Unit = { _, _, _ -> },
    onEditTextBox: (VlmTextBox) -> Unit,
    onToggleAudio: (VlmEmbed.AudioWaveform) -> Unit,
    onResizeAudio: (id: String, dxPage: Float) -> Unit = { _, _ -> },
    onOpenWebClip: (url: String) -> Unit,
    onMoveWebClip: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onMoveGlb: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onResizeGlb: (id: String, dxPage: Float, dyPage: Float) -> Unit = { _, _, _ -> },
    onInspectGlb: (VlmEmbed.Model3dGlb) -> Unit,
    resolveVideoFile: (assetFile: String) -> java.io.File? = { null },
    onMoveVideo: (id: String, dxPage: Float, dyPage: Float) -> Unit = { _, _, _ -> },
    onResizeVideo: (id: String, dxPage: Float, dyPage: Float) -> Unit = { _, _, _ -> },
    onDeleteVideo: (id: String) -> Unit = {},
    onMoveRuler: (dxPage: Float, dyPage: Float) -> Unit,
    onRotateRuler: (Float) -> Unit,
    onCloseRuler: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val density = LocalDensity.current
    val sx = fitWPx / page.width.coerceAtLeast(1f)
    val sy = fitHPx / page.height.coerceAtLeast(1f)
    val isDarkPaper = parseHexColorSafe(page.paperColorHex, Color(0xFFFAF8F3)).let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.45f
    }

    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .width(with(density) { fitWPx.toDp() })
            .height(with(density) { fitHPx.toDp() })
            .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.42f))
            .clip(shape)
            .testTag("note_paper_canvas_$pageIndex")
    ) {
        // Layer 0: Custom Background Image with fit mode + opacity
        page.bgImageAsset?.let { asset ->
            uiState.loadedBitmaps[asset]?.let { bmp ->
                val contentScale = when (page.templateConfig?.bgFitMode ?: VlmBgFitMode.COVER) {
                    VlmBgFitMode.COVER -> ContentScale.Crop
                    VlmBgFitMode.CONTAIN -> ContentScale.Fit
                    VlmBgFitMode.STRETCH -> ContentScale.FillBounds
                }
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Page background",
                    contentScale = contentScale,
                    alpha = (page.templateConfig?.bgOpacity ?: 1f).coerceIn(0.15f, 1f),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Layer 1 (BASE / DRY): Template ruling + 6-Zone Cached Dry Ink Bitmaps + Tape Masks
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (page.bgImageAsset == null || uiState.loadedBitmaps[page.bgImageAsset] == null) {
                drawPageTemplateStyled(page, sx, sy)
            }

            // Blit ONLY visible cached dry zone bitmaps!
            drawIntoCanvas { canvas ->
                zoneCache.drawVisibleZones(
                    targetCanvas = canvas.nativeCanvas,
                    page = page,
                    destWidthPx = size.width,
                    destHeightPx = size.height,
                    visiblePageRect = visiblePageRect,
                    selectedIds = if (isActivePage) uiState.selectedStrokeIds else emptySet(),
                    playingAudioId = uiState.playingAudioId,
                    playbackPosMs = uiState.playbackPositionMs,
                    isDarkPaper = isDarkPaper
                )
            }

            // Smart Active-Recall Tape masks
            page.tapeMasks.forEach { mask ->
                val left = mask.x * sx
                val top = mask.y * sy
                val w = mask.width * sx
                val h = mask.height * sy
                val selected = isActivePage && mask.id in uiState.selectedTapeIds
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
                }
                if (selected || mask.isRevealed) {
                    drawRoundRect(
                        color = if (selected) palette.sageActive else Color(0xFF4C6478).copy(alpha = 0.65f),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(
                            if (selected) 2.dp.toPx() else 1.3.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), if (selected) marchingAntsPhase else 0f)
                        )
                    )
                }
            }
        }

        // Layer 2: Embedded Images (Clean: NO always-visible buttons! Drag-isolated! Long-press/Lasso selects)
        page.embeds.filterIsInstance<VlmEmbed.ImageEmbed>().forEach { img ->
            val bmp = uiState.loadedBitmaps[img.assetFile] ?: return@forEach
            val selected = isActivePage && img.id in uiState.selectedEmbedIds
            CroppedImageCard(
                img = img,
                bitmap = bmp,
                sx = sx,
                sy = sy,
                isSelected = selected,
                onGestureActiveChanged = onObjectGestureActiveChanged,
                onLongPressSelect = { onSelectSingleEmbed(img.id) },
                onMove = { dx, dy -> onMoveImage(img.id, dx, dy) }
            )
        }

        // Layer 3: Text Boxes (Inline editing directly on canvas + antenna move handle + diagonal resize!)
        page.textBoxes.forEach { tb ->
            val bg = tb.bgTintHex?.let { parseHexColorSafe(it, Color.Transparent) } ?: Color.Transparent
            val selected = isActivePage && tb.id in uiState.selectedTextBoxIds
            val isInlineEditing = isActivePage && uiState.activeInlineTextBoxId == tb.id
            val minDpW = with(density) { (tb.fontSizeSp * 2.2f * sx).toDp() }.coerceAtLeast(52.dp)
            val boxWidthDp = with(density) { (tb.width * sx).toDp() }.coerceAtLeast(minDpW)
            val accent = Color(0xFF3B82F6)

            Box(
                modifier = Modifier
                    .offset { IntOffset((tb.x * sx).roundToInt(), (tb.y * sy).roundToInt()) }
                    .width(boxWidthDp)
                    .graphicsLayer { rotationZ = tb.rotationDeg }
            ) {
                if (isInlineEditing) {
                    // Sleek Antenna + Double-Bar Move Handle centered directly ABOVE the box!
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-34).dp)
                            .minimumInteractiveComponentSize()
                            .width(56.dp)
                            .height(34.dp)
                            .pointerInput(tb.id, sx, sy) {
                                detectDragGestures(
                                    onDragStart = { onObjectGestureActiveChanged(true) },
                                    onDragEnd = { onObjectGestureActiveChanged(false) },
                                    onDragCancel = { onObjectGestureActiveChanged(false) },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        onMoveTextBox(tb.id, drag.x / sx, drag.y / sy)
                                    }
                                )
                            }
                            .testTag("textbox_move_antenna_${tb.id}"),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            // Double-bar grip pill
                            Box(
                                modifier = Modifier
                                    .shadow(6.dp, RoundedCornerShape(999.dp))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (palette.isDark) Color(0xFF1A222E) else Color.White)
                                    .border(1.2.dp, accent, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.5.dp)) {
                                    Box(Modifier.width(18.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(accent))
                                    Box(Modifier.width(18.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(accent))
                                }
                            }
                            // Antenna stem
                            Box(Modifier.width(2.dp).height(11.dp).background(accent))
                        }
                    }
                }

                // Text box body (inline BasicTextField when editing, crisp static Text otherwise)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isInlineEditing && bg == Color.Transparent) (if (isDarkPaper) Color.Black.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.72f)) else bg)
                        .then(
                            when {
                                isInlineEditing -> Modifier.border(1.6.dp, accent, RoundedCornerShape(8.dp))
                                selected -> Modifier.border(1.6.dp, palette.sageActive, RoundedCornerShape(8.dp))
                                else -> Modifier
                            }
                        )
                        .then(
                            if (!isInlineEditing) {
                                Modifier
                                    .pointerInput(tb.id, sx, sy) {
                                        detectDragGestures(
                                            onDragStart = { onObjectGestureActiveChanged(true) },
                                            onDragEnd = { onObjectGestureActiveChanged(false) },
                                            onDragCancel = { onObjectGestureActiveChanged(false) },
                                            onDrag = { change, drag ->
                                                change.consume()
                                                onMoveTextBox(tb.id, drag.x / sx, drag.y / sy)
                                            }
                                        )
                                    }
                                    .combinedClickable(
                                        onClick = { onStartInlineEditTextBox(tb.id) },
                                        onLongClick = { onSelectSingleTextBox(tb.id) }
                                    )
                            } else Modifier
                        )
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    if (isInlineEditing) {
                        BasicTextField(
                            value = tb.text,
                            onValueChange = { onUpdateInlineText(tb.id, it) },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = parseHexColorSafe(tb.colorHex, if (isDarkPaper) Color(0xFFF3F4F6) else Color(0xFF1E2325)),
                                fontSize = (tb.fontSizeSp * sx).coerceIn(11f, 44f).sp,
                                fontWeight = if (tb.isBold) FontWeight.Bold else FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("inline_textbox_input_${tb.id}"),
                            decorationBox = { inner ->
                                Box {
                                    if (tb.text.isEmpty()) {
                                        Text(
                                            text = "Type here…",
                                            color = palette.secondaryInk.copy(alpha = 0.55f),
                                            fontSize = (tb.fontSizeSp * sx).coerceIn(11f, 44f).sp
                                        )
                                    }
                                    inner()
                                }
                            }
                        )
                    } else {
                        Text(
                            text = tb.text.ifBlank { "Text" },
                            color = parseHexColorSafe(tb.colorHex, Color(0xFF1E2325)),
                            fontSize = (tb.fontSizeSp * sx).coerceIn(10f, 44f).sp,
                            fontWeight = if (tb.isBold) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                if (isInlineEditing) {
                    // Bottom-right diagonal resize corner handle (works outside Lasso!)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 12.dp, y = 12.dp)
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (palette.isDark) Color(0xFF1A222E) else Color.White)
                            .border(1.4.dp, accent, CircleShape)
                            .pointerInput(tb.id, sx) {
                                detectDragGestures(
                                    onDragStart = { onObjectGestureActiveChanged(true) },
                                    onDragEnd = { onObjectGestureActiveChanged(false) },
                                    onDragCancel = { onObjectGestureActiveChanged(false) },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        onResizeTextBox(tb.id, drag.x / sx)
                                    }
                                )
                            }
                            .testTag("textbox_resize_handle_${tb.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(11.dp)) {
                            drawLine(accent, Offset(1f, size.height - 1f), Offset(size.width - 1f, 1f), 2.2f, StrokeCap.Round)
                            drawLine(accent, Offset(size.width * 0.45f, size.height - 1f), Offset(size.width - 1f, size.height * 0.45f), 2f, StrokeCap.Round)
                        }
                    }

                    // Compact quick formatting bar directly beneath active inline text box
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (palette.isDark) Color(0xFF1A222E).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.98f),
                        shadowElevation = 8.dp,
                        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(y = 38.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "A-",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primaryInk,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onUpdateTextBoxStyle(tb.id, tb.fontSizeSp - 2f, null) }
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                            Text(
                                text = "A+",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primaryInk,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onUpdateTextBoxStyle(tb.id, tb.fontSizeSp + 2f, null) }
                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                            Icon(
                                imageVector = Icons.Outlined.FormatBold,
                                contentDescription = "Bold",
                                tint = if (tb.isBold) accent else palette.secondaryInk,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onUpdateTextBoxStyle(tb.id, null, !tb.isBold) }
                                    .padding(5.dp)
                                    .size(16.dp)
                            )
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete text box",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onDeleteTextBox(tb.id) }
                                    .padding(5.dp)
                                    .size(16.dp)
                            )
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Done editing",
                                tint = Color(0xFF10B981),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onCommitInlineTextBox)
                                    .padding(5.dp)
                                    .size(17.dp)
                            )
                        }
                    }
                }
            }
        }

        // Layer 4: Clean Persistent Inline Voice Note Cards (Tap plays directly; Long-press/Lasso selects + resizes!)
        page.embeds.filterIsInstance<VlmEmbed.AudioWaveform>().forEach { audio ->
            val cardW = with(density) { (audio.width * sx).toDp() }.coerceIn(190.dp, 420.dp)
            val clampedX = audio.x.coerceIn(12f, (page.width - audio.width - 12f).coerceAtLeast(12f))
            val clampedY = audio.y.coerceIn(12f, (page.height - 96f).coerceAtLeast(12f))
            val isPlaying = uiState.playingAudioId == audio.id
            val isAudioSelected = isActivePage && audio.id in uiState.selectedEmbedIds
            PersistentCanvasAudioCard(
                embed = audio,
                isPlaying = isPlaying,
                isSelected = isAudioSelected,
                playbackPosMs = if (isPlaying) uiState.playbackPositionMs else 0L,
                onTogglePlay = { onToggleAudio(audio) },
                onLongPressSelect = { onSelectSingleEmbed(audio.id) },
                onResizeDelta = if (isAudioSelected) { dxPx -> onResizeAudio(audio.id, dxPx / sx) } else null,
                modifier = Modifier
                    .offset { IntOffset((clampedX * sx).roundToInt(), (clampedY * sy).roundToInt()) }
                    .width(cardW)
            )
        }

        // Layer 5: Web Clip Cards (clean: tap opens browser, long-press selects)
        page.embeds.filterIsInstance<VlmEmbed.WebClip>().forEach { clip ->
            val cardW = with(density) { (clip.width * sx).toDp() }.coerceIn(170.dp, 300.dp)
            val selected = isActivePage && clip.id in uiState.selectedEmbedIds
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (palette.isDark) Color(0xFF161D29).copy(alpha = 0.94f) else Color(0xFFF4F8FF).copy(alpha = 0.96f),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color(0xFF60A5FA) else Color(0xFF60A5FA).copy(alpha = 0.45f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .offset { IntOffset((clip.x * sx).roundToInt(), (clip.y * sy).roundToInt()) }
                    .width(cardW)
                    .pointerInput(clip.id, sx, sy) {
                        detectDragGestures(
                            onDragStart = { onObjectGestureActiveChanged(true) },
                            onDragEnd = { onObjectGestureActiveChanged(false) },
                            onDragCancel = { onObjectGestureActiveChanged(false) },
                            onDrag = { change, drag ->
                                change.consume()
                                onMoveWebClip(clip.id, drag.x / sx, drag.y / sy)
                            }
                        )
                    }
                    .combinedClickable(
                        onClick = { onOpenWebClip(clip.url) },
                        onLongClick = { onSelectSingleEmbed(clip.id) }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Public, null, tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(clip.title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = palette.primaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(clip.url.removePrefix("https://").removePrefix("http://"), style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 9.sp), color = Color(0xFF60A5FA), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Layer 6: Bounded Interactive 3D (.glb) Cards
        page.embeds.filterIsInstance<VlmEmbed.Model3dGlb>().forEach { glb ->
            val mesh = uiState.loadedGlbMeshes[glb.id]
            val selected = isActivePage && glb.id in uiState.selectedEmbedIds
            val cardW = with(density) { (glb.width.coerceAtMost(page.width * 0.45f) * sx).toDp() }.coerceAtLeast(104.dp)
            val cardH = with(density) { (glb.height.coerceAtMost(page.height * 0.35f) * sy).toDp() }.coerceAtLeast(88.dp)
            val clampedX = glb.x.coerceIn(12f, (page.width - glb.width - 12f).coerceAtLeast(12f))
            val clampedY = glb.y.coerceIn(12f, (page.height - glb.height - 12f).coerceAtLeast(12f))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF141820).copy(alpha = 0.92f),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.sageActive else palette.sageBorder),
                modifier = Modifier
                    .offset { IntOffset((clampedX * sx).roundToInt(), (clampedY * sy).roundToInt()) }
                    .width(cardW)
                    .height(cardH)
                    .pointerInput(glb.id, sx, sy) {
                        detectDragGestures(
                            onDragStart = { onObjectGestureActiveChanged(true) },
                            onDragEnd = { onObjectGestureActiveChanged(false) },
                            onDragCancel = { onObjectGestureActiveChanged(false) },
                            onDrag = { change, drag ->
                                change.consume()
                                onMoveGlb(glb.id, drag.x / sx, drag.y / sy)
                            }
                        )
                    }
                    .combinedClickable(
                        onClick = { onInspectGlb(glb) },
                        onLongClick = { onSelectSingleEmbed(glb.id) }
                    )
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
                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(start = 6.dp, end = 24.dp, top = 3.dp, bottom = 3.dp)
                    )
                    // Corner resize grip for 3D models
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .pointerInput(glb.id, sx, sy) {
                                detectDragGestures(
                                    onDragStart = { onObjectGestureActiveChanged(true) },
                                    onDragEnd = { onObjectGestureActiveChanged(false) },
                                    onDragCancel = { onObjectGestureActiveChanged(false) }
                                ) { change, drag ->
                                    change.consume()
                                    onResizeGlb(glb.id, drag.x / sx, drag.y / sy)
                                }
                            },
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Text("⤢", color = palette.sageActive, fontSize = 11.sp, modifier = Modifier.padding(end = 3.dp, bottom = 1.dp))
                    }
                }
            }
        }

        // Layer 6b: Bounded Interactive Video Cards (drag, resize, delete & tap-to-play)
        page.embeds.filterIsInstance<VlmEmbed.VideoEmbed>().forEach { vid ->
            val selected = isActivePage && vid.id in uiState.selectedEmbedIds
            val cardW = with(density) { (vid.width.coerceAtMost(page.width * 0.72f) * sx).toDp() }.coerceAtLeast(132.dp)
            val cardH = with(density) { (vid.height.coerceAtMost(page.height * 0.52f) * sy).toDp() }.coerceAtLeast(92.dp)
            val clampedX = vid.x.coerceIn(12f, (page.width - vid.width - 12f).coerceAtLeast(12f))
            val clampedY = vid.y.coerceIn(12f, (page.height - vid.height - 12f).coerceAtLeast(12f))
            val durationLabel = remember(vid.durationMs) {
                val totalSec = (vid.durationMs / 1000L).coerceAtLeast(0L)
                "%d:%02d".format(totalSec / 60L, totalSec % 60L)
            }
            var showPlayerDialog by remember(vid.id) { mutableStateOf(false) }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF101622).copy(alpha = 0.95f),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) palette.sageActive else Color(0xFF60A5FA).copy(alpha = 0.45f)),
                modifier = Modifier
                    .offset { IntOffset((clampedX * sx).roundToInt(), (clampedY * sy).roundToInt()) }
                    .width(cardW)
                    .height(cardH)
                    .pointerInput(vid.id, sx, sy) {
                        detectDragGestures(
                            onDragStart = { onObjectGestureActiveChanged(true) },
                            onDragEnd = { onObjectGestureActiveChanged(false) },
                            onDragCancel = { onObjectGestureActiveChanged(false) }
                        ) { change, drag ->
                            change.consume()
                            onMoveVideo(vid.id, drag.x / sx, drag.y / sy)
                        }
                    }
                    .combinedClickable(
                        onClick = { showPlayerDialog = true },
                        onLongClick = { onSelectSingleEmbed(vid.id) }
                    )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Center play badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF3B82F6).copy(alpha = 0.88f),
                        modifier = Modifier.align(Alignment.Center).size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("▶", color = Color.White, fontSize = 14.sp)
                        }
                    }
                    // Top-right delete chip
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .clickable { onDeleteVideo(vid.id) }
                    ) {
                        Text("✕", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    // Bottom bar with title + duration + resize handle
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(start = 8.dp, end = 24.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = vid.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (vid.durationMs > 0L) {
                            Text(
                                text = durationLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 9.sp),
                                color = Color(0xFF93C5FD),
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                    // Corner resize grip
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .pointerInput(vid.id, sx, sy) {
                                detectDragGestures(
                                    onDragStart = { onObjectGestureActiveChanged(true) },
                                    onDragEnd = { onObjectGestureActiveChanged(false) },
                                    onDragCancel = { onObjectGestureActiveChanged(false) }
                                ) { change, drag ->
                                    change.consume()
                                    onResizeVideo(vid.id, drag.x / sx, drag.y / sy)
                                }
                            },
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Text("⤢", color = Color(0xFF93C5FD), fontSize = 11.sp, modifier = Modifier.padding(end = 3.dp, bottom = 1.dp))
                    }
                }
            }

            if (showPlayerDialog) {
                val videoFile = remember(vid.assetFile) { resolveVideoFile(vid.assetFile) }
                androidx.compose.ui.window.Dialog(onDismissRequest = { showPlayerDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF0C1018),
                        border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(vid.title, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Close", color = Color(0xFF93C5FD), modifier = Modifier.clickable { showPlayerDialog = false }.padding(6.dp))
                            }
                            if (videoFile != null && videoFile.exists()) {
                                androidx.compose.ui.viewinterop.AndroidView(
                                    factory = { ctx ->
                                        android.widget.VideoView(ctx).apply {
                                            val controller = android.widget.MediaController(ctx)
                                            controller.setAnchorView(this)
                                            setMediaController(controller)
                                            setVideoPath(videoFile.absolutePath)
                                            setOnPreparedListener { start() }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(260.dp)
                                )
                            } else {
                                Text("Video file not found in package.", color = Color(0xFF94A3B8), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Layer 7 (LIVE / WET OVERLAY): Reads LiveInkController.drawVersion directly so drawing
        // NEVER recomposes the page, toolbar, or cards! (Requirement #1)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tick = liveInk.drawVersion.intValue
            val isLivePage = liveInk.activePageIndex == pageIndex

            // Active Magic Pen fading strokes
            if (isLivePage && liveInk.magicStrokes.isNotEmpty()) {
                for (anim in liveInk.magicStrokes) {
                    val alpha = if (anim.endedAtMs == null) 1f else {
                        val age = (magicNowMs - anim.endedAtMs).coerceAtLeast(0L)
                        if (age <= MagicStrokeAnim.HOLD_MS) 1f
                        else (1f - (age - MagicStrokeAnim.HOLD_MS).toFloat() / MagicStrokeAnim.FADE_MS).coerceIn(0f, 1f)
                    }
                    if (alpha > 0.01f) {
                        drawRealisticStroke(anim.stroke, sx, sy, layerOpacity = alpha, isDarkPaper = isDarkPaper)
                    }
                }
            }

            // Active wet draft stroke + lightweight one-frame velocity-predicted tip segment
            if (isLivePage && liveInk.draftPoints.isNotEmpty() && tick >= 0) {
                val predicted = liveInk.predictedTip
                val pts = if (predicted != null && !liveInk.isLineHoldMode) {
                    liveInk.draftPoints + predicted
                } else {
                    liveInk.draftPoints
                }
                val draft = VlmStroke(
                    id = "draft",
                    points = pts,
                    colorHex = liveInk.draftColorHex,
                    strokeWidth = if (liveInk.draftIsHighlighter) liveInk.draftWidth * 3.4f else liveInk.draftWidth,
                    isHighlighter = liveInk.draftIsHighlighter,
                    penStyle = liveInk.draftStyle,
                    nibAngleDeg = liveInk.draftNibAngleDeg,
                    opacity = liveInk.draftOpacity,
                    tipShape = liveInk.draftTipShape
                )
                drawRealisticStroke(draft, sx, sy, isDarkPaper = isDarkPaper)

                if (liveInk.isLineHoldMode && liveInk.draftPoints.size == 2) {
                    liveInk.draftPoints.forEach { ep ->
                        drawCircle(
                            color = Color(0xFF60A5FA),
                            radius = 6.dp.toPx(),
                            center = Offset(ep.x * sx, ep.y * sy),
                            style = Stroke(2.dp.toPx())
                        )
                    }
                }
            }

            // Active tape draft rectangle
            if (isLivePage) {
                liveInk.tapeDraftRect?.let { draft ->
                    drawRoundRect(
                        color = Color(0xFF4C6478).copy(alpha = 0.45f),
                        topLeft = Offset(draft.x * sx, draft.y * sy),
                        size = Size(draft.width * sx, draft.height * sy),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }

                // Active Lasso Loop (Freedom Polygon or Boxed Rectangle!)
                if (liveInk.lassoPoints.size >= 2) {
                    if (liveInk.lassoMode == LassoMode.BOXED) {
                        val p0 = liveInk.lassoPoints.first()
                        val p1 = liveInk.lassoPoints.last()
                        val l = min(p0.x, p1.x) * sx
                        val t = min(p0.y, p1.y) * sy
                        val w = kotlin.math.abs(p1.x - p0.x) * sx
                        val h = kotlin.math.abs(p1.y - p0.y) * sy
                        drawRoundRect(
                            color = palette.sageActive.copy(alpha = 0.12f),
                            topLeft = Offset(l, t),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            color = palette.sageActive,
                            topLeft = Offset(l, t),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f)))
                        )
                    } else {
                        val p = Path().apply {
                            moveTo(liveInk.lassoPoints.first().x * sx, liveInk.lassoPoints.first().y * sy)
                            for (i in 1 until liveInk.lassoPoints.size) {
                                lineTo(liveInk.lassoPoints[i].x * sx, liveInk.lassoPoints[i].y * sy)
                            }
                        }
                        drawPath(
                            path = p,
                            color = palette.sageActive,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
                            )
                        )
                    }
                }
            }

            // Animated Lasso Marching Ants around active selection
            if (isActivePage && uiState.hasSelection) {
                computeSelectionBounds(page, uiState)?.let { b ->
                    val l = (b.left - 12f) * sx
                    val t = (b.top - 12f) * sy
                    val w = (b.width + 24f) * sx
                    val h = (b.height + 24f) * sy
                    drawRoundRect(
                        color = palette.sageActive.copy(alpha = 0.08f),
                        topLeft = Offset(l, t),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                    drawRoundRect(
                        color = palette.sageActive,
                        topLeft = Offset(l, t),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(
                            1.8.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), marchingAntsPhase)
                        )
                    )
                }
            }
        }

        // Layer 8: Multi-object free dragging box + live diagonal Resize corner handle!
        if (isActivePage && uiState.hasSelection && uiState.activeInlineTextBoxId == null) {
            val bounds = remember(page, uiState.selectedStrokeIds, uiState.selectedEmbedIds, uiState.selectedTextBoxIds, uiState.selectedTapeIds) {
                computeSelectionBounds(page, uiState)
            }
            if (bounds != null) {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(((bounds.left - 12f) * sx).roundToInt(), ((bounds.top - 12f) * sy).roundToInt())
                        }
                        .width(with(density) { ((bounds.width + 24f) * sx).toDp() }.coerceAtLeast(48.dp))
                        .height(with(density) { ((bounds.height + 24f) * sy).toDp() }.coerceAtLeast(48.dp))
                        .pointerInput(sx, sy) {
                            detectDragGestures(
                                onDragStart = {
                                    onObjectGestureActiveChanged(true)
                                    onMoveSelectionStart()
                                },
                                onDragEnd = { onObjectGestureActiveChanged(false) },
                                onDragCancel = { onObjectGestureActiveChanged(false) },
                                onDrag = { change, drag ->
                                    change.consume()
                                    onMoveSelection(drag.x / sx, drag.y / sy)
                                }
                            )
                        }
                ) {
                    if (isLassoResizeActive) {
                        // Diagonal corner drag resize handle anchored at bottom-right of selection box
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 14.dp, y = 14.dp)
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color(0xFF3B82F6))
                                .border(2.dp, Color.White, CircleShape)
                                .pointerInput(sx, sy, bounds.left, bounds.top) {
                                    detectDragGestures(
                                        onDragStart = {
                                            onObjectGestureActiveChanged(true)
                                            onMoveSelectionStart()
                                        },
                                        onDragEnd = { onObjectGestureActiveChanged(false) },
                                        onDragCancel = { onObjectGestureActiveChanged(false) },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            val curDiag = kotlin.math.hypot(bounds.width.coerceAtLeast(40f), bounds.height.coerceAtLeast(40f))
                                            val dDiag = (drag.x / sx * 0.72f + drag.y / sy * 0.72f)
                                            val factor = ((curDiag + dDiag) / curDiag).coerceIn(0.90f, 1.12f)
                                            onScaleSelectionFromAnchor(factor, bounds.left, bounds.top)
                                        }
                                    )
                                }
                                .testTag("lasso_resize_corner_handle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(13.dp)) {
                                drawLine(Color.White, Offset(1f, size.height - 1f), Offset(size.width - 1f, 1f), 2.4f, StrokeCap.Round)
                                drawLine(Color.White, Offset(size.width * 0.45f, size.height - 1f), Offset(size.width - 1f, size.height * 0.45f), 2.2f, StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }

        // Layer 9: Interactive On-Canvas Ruler (only on active page)
        if (isActivePage) {
            InteractiveRulerOverlay(
                ruler = uiState.ruler,
                sx = sx,
                sy = sy,
                onMove = onMoveRuler,
                onRotate = onRotateRuler,
                onClose = onCloseRuler
            )
        }
    }
}

/**
 * Clean image embed card with ZERO always-visible Crop/Delete buttons (Requirement #11)
 * and full drag isolation locking parent page panning/scrolling (Requirement #12).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CroppedImageCard(
    img: VlmEmbed.ImageEmbed,
    bitmap: Bitmap,
    sx: Float,
    sy: Float,
    isSelected: Boolean,
    onGestureActiveChanged: (Boolean) -> Unit,
    onLongPressSelect: () -> Unit,
    onMove: (Float, Float) -> Unit
) {
    val palette = VellumTheme.palette
    val density = LocalDensity.current
    val imgBmp = remember(bitmap) { bitmap.asImageBitmap() }

    Box(
        modifier = Modifier
            .offset { IntOffset((img.x * sx).roundToInt(), (img.y * sy).roundToInt()) }
            .width(with(density) { (img.width * sx).toDp() })
            .height(with(density) { (img.height * sy).toDp() })
            .graphicsLayer { rotationZ = img.rotationDeg }
            .clip(RoundedCornerShape(8.dp))
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = if (isSelected) palette.sageActive else palette.cardBorder.copy(alpha = 0.55f),
                shape = RoundedCornerShape(8.dp)
            )
            .pointerInput(img.id, sx, sy) {
                detectDragGestures(
                    onDragStart = { onGestureActiveChanged(true) },
                    onDragEnd = { onGestureActiveChanged(false) },
                    onDragCancel = { onGestureActiveChanged(false) },
                    onDrag = { change, drag ->
                        change.consume()
                        onMove(drag.x / sx, drag.y / sy)
                    }
                )
            }
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPressSelect
            )
            .testTag("canvas_image_card_${img.id}")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cl = img.cropLeft.coerceIn(0f, 0.9f)
            val ct = img.cropTop.coerceIn(0f, 0.9f)
            val cr = img.cropRight.coerceIn(cl + 0.08f, 1f)
            val cb = img.cropBottom.coerceIn(ct + 0.08f, 1f)
            val srcX = (cl * imgBmp.width).toInt().coerceIn(0, imgBmp.width - 1)
            val srcY = (ct * imgBmp.height).toInt().coerceIn(0, imgBmp.height - 1)
            val srcW = ((cr - cl) * imgBmp.width).toInt().coerceIn(1, imgBmp.width - srcX)
            val srcH = ((cb - ct) * imgBmp.height).toInt().coerceIn(1, imgBmp.height - srcY)
            drawImage(
                image = imgBmp,
                srcOffset = IntOffset(srcX, srcY),
                srcSize = IntSize(srcW, srcH),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
            )
        }
    }
}
