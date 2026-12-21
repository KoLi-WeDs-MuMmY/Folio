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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
    onMoveImage: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onMoveTextBox: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onEditTextBox: (VlmTextBox) -> Unit,
    onToggleAudio: (VlmEmbed.AudioWaveform) -> Unit,
    onOpenWebClip: (url: String) -> Unit,
    onMoveWebClip: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onMoveGlb: (id: String, dxPage: Float, dyPage: Float) -> Unit,
    onInspectGlb: (VlmEmbed.Model3dGlb) -> Unit,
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

        // Layer 3: Text Boxes (Drag-isolated + Long-press selects + Tap edits)
        page.textBoxes.forEach { tb ->
            val bg = tb.bgTintHex?.let { parseHexColorSafe(it, Color.Transparent) } ?: Color.Transparent
            val selected = isActivePage && tb.id in uiState.selectedTextBoxIds
            Box(
                modifier = Modifier
                    .offset { IntOffset((tb.x * sx).roundToInt(), (tb.y * sy).roundToInt()) }
                    .width(with(density) { (tb.width * sx).toDp() }.coerceAtLeast(100.dp))
                    .graphicsLayer { rotationZ = tb.rotationDeg }
                    .clip(RoundedCornerShape(6.dp))
                    .background(bg)
                    .then(
                        if (selected) Modifier.border(1.8.dp, palette.sageActive, RoundedCornerShape(6.dp))
                        else Modifier
                    )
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
                        onClick = { onEditTextBox(tb) },
                        onLongClick = { onSelectSingleTextBox(tb.id) }
                    )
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

        // Layer 4: Clean Persistent Inline Voice Note Cards (Tap plays directly; Long-press/Lasso selects!)
        page.embeds.filterIsInstance<VlmEmbed.AudioWaveform>().forEach { audio ->
            val cardW = with(density) { (audio.width * sx).toDp() }.coerceIn(210.dp, 360.dp)
            val clampedX = audio.x.coerceIn(12f, (page.width - audio.width - 12f).coerceAtLeast(12f))
            val clampedY = audio.y.coerceIn(12f, (page.height - 96f).coerceAtLeast(12f))
            val isPlaying = uiState.playingAudioId == audio.id
            PersistentCanvasAudioCard(
                embed = audio,
                isPlaying = isPlaying,
                isSelected = isActivePage && audio.id in uiState.selectedEmbedIds,
                playbackPosMs = if (isPlaying) uiState.playbackPositionMs else 0L,
                onTogglePlay = { onToggleAudio(audio) },
                onLongPressSelect = { onSelectSingleEmbed(audio.id) },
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
                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 3.dp)
                    )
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
                    opacity = liveInk.draftOpacity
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

        // Layer 8: Multi-object free dragging handle directly over selection box
        if (isActivePage && uiState.hasSelection) {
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
                )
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
