package com.example.feature.editor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.database.CustomTemplateEntity
import com.example.core.database.PageTemplate
import com.example.core.vlm.VlmBgFitMode
import com.example.core.vlm.VlmLayer
import com.example.core.vlm.VlmLineStyle
import com.example.core.vlm.VlmPackageManager
import com.example.core.vlm.VlmPageJson
import com.example.core.vlm.VlmTemplateConfig
import com.example.core.vlm.VlmTextBox
import com.example.feature.editor.engine.drawPageTemplateStyled
import com.example.feature.editor.engine.drawRealisticStroke
import com.example.feature.editor.engine.parseHexColorSafe
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import java.util.UUID

@Composable
fun StudioSheetShell(
    onDismiss: () -> Unit,
    accentColor: Color = VellumTheme.palette.sageActive,
    content: @Composable () -> Unit
) {
    com.example.ui.components.FrostedFloatingDialog(
        onDismiss = onDismiss,
        accentColor = accentColor,
        maxWidth = 560.dp
    ) {
        content()
    }
}

@Composable
fun PageThumbnailsBottomSheet(
    pages: List<VlmPageJson>,
    currentIndex: Int,
    loadedBitmaps: Map<String, android.graphics.Bitmap> = emptyMap(),
    onSelectPage: (Int) -> Unit,
    onAddPage: () -> Unit,
    onDuplicatePage: (Int) -> Unit,
    onDeletePage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    StudioSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pages (${pages.size})",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onAddPage,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(44.dp).testTag("thumbnails_add_page_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Page")
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(320.dp)
            ) {
                itemsIndexed(pages) { idx, page ->
                    val active = idx == currentIndex
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.77f)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) palette.sageActive else palette.cardBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onSelectPage(idx)
                                    onDismiss()
                                }
                                .testTag("page_thumb_$idx")
                        ) {
                            val bgBmp = page.bgImageAsset?.let { loadedBitmaps[it] }
                            if (bgBmp != null) {
                                val cs = when (page.templateConfig?.bgFitMode ?: VlmBgFitMode.COVER) {
                                    VlmBgFitMode.COVER -> androidx.compose.ui.layout.ContentScale.Crop
                                    VlmBgFitMode.CONTAIN -> androidx.compose.ui.layout.ContentScale.Fit
                                    VlmBgFitMode.STRETCH -> androidx.compose.ui.layout.ContentScale.FillBounds
                                }
                                androidx.compose.foundation.Image(
                                    bitmap = bgBmp.asImageBitmap(),
                                    contentDescription = "Page background preview",
                                    contentScale = cs,
                                    alpha = (page.templateConfig?.bgOpacity ?: 1f).coerceIn(0.15f, 1f),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sx = size.width / page.width
                                val sy = size.height / page.height
                                if (bgBmp == null) {
                                    drawPageTemplateStyled(page, sx, sy)
                                }
                                page.strokes.forEach { s ->
                                    drawRealisticStroke(s, sx, sy)
                                }
                            }
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onDuplicatePage(idx) }) {
                                Icon(Icons.Outlined.ContentCopy, "Duplicate page", tint = palette.secondaryInk, modifier = Modifier.size(16.dp))
                            }
                            if (pages.size > 1) {
                                IconButton(onClick = { onDeletePage(idx) }) {
                                    Icon(Icons.Outlined.DeleteOutline, "Delete page", tint = AccentTerracottaPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LayersPanelBottomSheet(
    layers: List<VlmLayer>,
    activeLayerId: String,
    onSelectLayer: (String) -> Unit,
    onAddLayer: () -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onChangeOpacity: (String, Float) -> Unit,
    onMoveLayer: (String, Int) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    StudioSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Layers (${layers.size})",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onAddLayer,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("layers_add_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Layer")
                }
            }

            layers.asReversed().forEachIndexed { revIdx, layer ->
                val actualIdx = layers.lastIndex - revIdx
                val active = layer.id == activeLayerId
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) palette.sageChipBg else palette.cardSurface)
                        .border(1.dp, if (active) palette.sageBorder else palette.cardBorder, RoundedCornerShape(14.dp))
                        .clickable { onSelectLayer(layer.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("layer_row_${layer.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = layer.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryInk,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onToggleVisibility(layer.id) }) {
                            Icon(
                                if (layer.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = "Toggle layer visibility",
                                tint = if (layer.visible) palette.sageActive else palette.mutedInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onToggleLock(layer.id) }) {
                            Icon(
                                if (layer.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = "Toggle layer lock",
                                tint = if (layer.locked) AccentTerracottaPrimary else palette.secondaryInk,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (actualIdx < layers.lastIndex) {
                            IconButton(onClick = { onMoveLayer(layer.id, 1) }) {
                                Icon(Icons.Outlined.ArrowUpward, "Move layer up", tint = palette.secondaryInk, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (actualIdx > 0) {
                            IconButton(onClick = { onMoveLayer(layer.id, -1) }) {
                                Icon(Icons.Outlined.ArrowDownward, "Move layer down", tint = palette.secondaryInk, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (layers.size > 1) {
                            IconButton(onClick = { onDeleteLayer(layer.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Delete layer", tint = AccentTerracottaPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Opacity ${(layer.opacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                            color = palette.secondaryInk,
                            modifier = Modifier.width(88.dp)
                        )
                        Slider(
                            value = layer.opacity,
                            onValueChange = { onChangeOpacity(layer.id, it) },
                            valueRange = 0.1f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.sageActive,
                                activeTrackColor = palette.sageAccent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TemplateBuilderBottomSheet(
    currentTitle: String,
    currentPage: VlmPageJson,
    customTemplates: List<CustomTemplateEntity>,
    onApplyBuiltIn: (
        title: String,
        template: PageTemplate,
        spacing: Float,
        paperHex: String,
        lineHex: String,
        lineOpacity: Float,
        showMargin: Boolean,
        templateConfig: VlmTemplateConfig
    ) -> Unit,
    onApplyCustom: (CustomTemplateEntity) -> Unit,
    onSaveCustom: (CustomTemplateEntity) -> Unit,
    onDeleteCustom: (String) -> Unit,
    onImportBackgroundImage: () -> Unit,
    onClearBackgroundImage: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val initCfg = currentPage.templateConfig ?: VlmTemplateConfig(
        spacingX = currentPage.templateSpacing,
        spacingY = currentPage.templateSpacing
    )

    var titleText by remember(currentTitle) { mutableStateOf(currentTitle) }
    var templateName by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(currentPage.template) }
    var paperHex by remember { mutableStateOf(currentPage.paperColorHex) }
    var lineHex by remember { mutableStateOf(currentPage.lineColorHex ?: "#CFC8B8") }
    var lineOpacity by remember { mutableFloatStateOf(currentPage.lineOpacity) }
    var showMargin by remember { mutableStateOf(currentPage.showMargin) }

    // Noteshelf-style pixel-by-pixel template configuration
    var columns by remember { mutableIntStateOf(initCfg.columns) }
    var rows by remember { mutableIntStateOf(initCfg.rows) }
    var spacingX by remember { mutableFloatStateOf(initCfg.spacingX) }
    var spacingY by remember { mutableFloatStateOf(initCfg.spacingY) }
    var strokeThicknessPx by remember { mutableFloatStateOf(initCfg.strokeThicknessPx) }
    var dotRadiusPx by remember { mutableFloatStateOf(initCfg.dotRadiusPx) }
    var marginTop by remember { mutableFloatStateOf(initCfg.marginTop) }
    var marginBottom by remember { mutableFloatStateOf(initCfg.marginBottom) }
    var marginLeft by remember { mutableFloatStateOf(initCfg.marginLeft) }
    var marginRight by remember { mutableFloatStateOf(initCfg.marginRight) }
    var headerHeight by remember { mutableFloatStateOf(initCfg.headerHeight) }
    var lineStyle by remember { mutableStateOf(initCfg.lineStyle) }
    var accentEveryN by remember { mutableIntStateOf(initCfg.accentEveryN) }
    var accentColorHex by remember { mutableStateOf(initCfg.accentColorHex) }
    var bgFitMode by remember { mutableStateOf(initCfg.bgFitMode) }
    var bgOpacity by remember { mutableFloatStateOf(initCfg.bgOpacity) }

    val currentConfig = remember(
        columns, rows, spacingX, spacingY, strokeThicknessPx, dotRadiusPx,
        marginTop, marginBottom, marginLeft, marginRight, headerHeight,
        lineStyle, accentEveryN, accentColorHex, bgFitMode, bgOpacity
    ) {
        VlmTemplateConfig(
            columns = columns,
            rows = rows,
            spacingX = spacingX,
            spacingY = spacingY,
            strokeThicknessPx = strokeThicknessPx,
            dotRadiusPx = dotRadiusPx,
            marginTop = marginTop,
            marginBottom = marginBottom,
            marginLeft = marginLeft,
            marginRight = marginRight,
            headerHeight = headerHeight,
            lineStyle = lineStyle,
            accentEveryN = accentEveryN,
            accentColorHex = accentColorHex,
            bgFitMode = bgFitMode,
            bgOpacity = bgOpacity
        )
    }

    val paperSwatches = listOf(
        "#FAF8F3" to "Cream",
        "#FFFFFF" to "Pure",
        "#F3EFE6" to "Linen",
        "#EBF1EE" to "Sage",
        "#EBF0F6" to "Ice",
        "#1E222A" to "Night",
        "#101216" to "AMOLED"
    )
    val lineSwatches = listOf("#CFC8B8", "#94A3B8", "#7EB396", "#4A6B8A", "#B06756", "#374151", "#60A5FA")

    val previewPage = remember(selectedTemplate, paperHex, lineHex, lineOpacity, showMargin, currentConfig) {
        VlmPageJson(
            width = 1000f,
            height = 1294f,
            template = selectedTemplate,
            templateSpacing = currentConfig.spacingY,
            paperColorHex = paperHex,
            lineColorHex = lineHex,
            lineOpacity = lineOpacity,
            showMargin = showMargin,
            templateConfig = currentConfig
        )
    }

    StudioSheetShell(onDismiss = onDismiss, accentColor = Color(0xFF7EB396)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Noteshelf Template Studio",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                color = palette.primaryInk
            )

            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = { Text("Note Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("template_title_input")
            )

            // Live Pixel Preview + Background Import
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(108.dp)
                        .aspectRatio(0.77f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.5.dp, palette.sageBorder, RoundedCornerShape(12.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sx = size.width / previewPage.width
                        val sy = size.height / previewPage.height
                        drawPageTemplateStyled(previewPage, sx, sy)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onImportBackgroundImage,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("template_import_image_button")
                    ) {
                        Icon(Icons.Outlined.Image, null, tint = palette.sageActive, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Import Background", color = palette.primaryInk, maxLines = 1)
                    }
                    if (currentPage.bgImageAsset != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VlmBgFitMode.entries.forEach { mode ->
                                val active = bgFitMode == mode
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) palette.sageChipBg else palette.cardSurface)
                                        .border(1.dp, if (active) palette.sageBorder else palette.cardBorder, RoundedCornerShape(8.dp))
                                        .clickable { bgFitMode = mode }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = palette.primaryInk)
                                }
                            }
                        }
                        TemplateSliderRow("BG Opacity ${(bgOpacity * 100).toInt()}%", bgOpacity, 0.15f..1f) { bgOpacity = it }
                        OutlinedButton(
                            onClick = onClearBackgroundImage,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Text("Remove Background Image", color = AccentTerracottaPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            // Saved Custom Templates
            if (customTemplates.isNotEmpty()) {
                Text("Saved Presets", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    customTemplates.forEach { tpl ->
                        Column(
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.cardSurface)
                                .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { onApplyCustom(tpl) }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(parseHexColorSafe(tpl.paperColorHex, Color(0xFFFAF8F3)))
                                    .border(0.8.dp, palette.cardBorder, RoundedCornerShape(6.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.primaryInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete template",
                                    tint = AccentTerracottaPrimary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(14.dp)
                                        .clickable { onDeleteCustom(tpl.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Ruling Pattern Selector
            Text("Base Pattern", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PageTemplate.entries.forEach { tpl ->
                    val active = selectedTemplate == tpl
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) palette.sageChipBg else palette.cardSurface)
                            .border(1.dp, if (active) palette.sageBorder else palette.cardBorder, RoundedCornerShape(10.dp))
                            .clickable { selectedTemplate = tpl }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tpl.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) palette.primaryInk else palette.secondaryInk
                        )
                    }
                }
            }

            // Exact Grid / Dot Count (0 = Auto)
            Text("Exact Grid / Line Count (0 = Auto)", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
            TemplateSliderRow(
                label = if (columns == 0) "Columns Auto" else "Columns $columns",
                value = columns.toFloat(),
                range = 0f..40f
            ) { columns = it.toInt().let { v -> if (v in 1..3) 4 else v } }
            TemplateSliderRow(
                label = if (rows == 0) "Rows Auto" else "Rows $rows",
                value = rows.toFloat(),
                range = 0f..60f
            ) { rows = it.toInt().let { v -> if (v in 1..3) 4 else v } }

            // Independent X/Y Spacing in px
            Text("Pixel Spacing & Stroke Geometry", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
            TemplateSliderRow("Spacing X ${spacingX.toInt()}px", spacingX, 14f..120f) { spacingX = it }
            TemplateSliderRow("Spacing Y ${spacingY.toInt()}px", spacingY, 14f..120f) { spacingY = it }
            TemplateSliderRow("Line Thick ${"%.1f".format(strokeThicknessPx)}px", strokeThicknessPx, 0.5f..5f) { strokeThicknessPx = it }
            TemplateSliderRow("Dot Radius ${"%.1f".format(dotRadiusPx)}px", dotRadiusPx, 0.8f..6f) { dotRadiusPx = it }
            TemplateSliderRow("Opacity ${(lineOpacity * 100).toInt()}%", lineOpacity, 0.12f..1f) { lineOpacity = it }

            // Line Style (Solid / Dashed / Dotted) & Major Accent every Nth line
            Text("Line Style & Major Accent", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VlmLineStyle.entries.forEach { st ->
                    val active = lineStyle == st
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) palette.sageChipBg else palette.cardSurface)
                            .border(1.dp, if (active) palette.sageBorder else palette.cardBorder, RoundedCornerShape(10.dp))
                            .clickable { lineStyle = st }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(st.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = palette.primaryInk)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Accent Nth:", style = MaterialTheme.typography.labelSmall, color = palette.secondaryInk)
                listOf(0, 2, 4, 5, 8, 10).forEach { n ->
                    val active = accentEveryN == n
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) palette.sageChipBg else palette.cardSurface)
                            .border(1.dp, if (active) palette.sageBorder else palette.cardBorder, RoundedCornerShape(8.dp))
                            .clickable { accentEveryN = n }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(if (n == 0) "Off" else "$n", style = MaterialTheme.typography.labelSmall, color = palette.primaryInk)
                    }
                }
            }

            // Individual Margins & Header Zone (in px)
            Text("Margins & Header Zone (px)", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
            TemplateSliderRow("Top ${marginTop.toInt()}px", marginTop, 0f..220f) { marginTop = it }
            TemplateSliderRow("Bottom ${marginBottom.toInt()}px", marginBottom, 0f..220f) { marginBottom = it }
            TemplateSliderRow("Left ${marginLeft.toInt()}px", marginLeft, 0f..200f) { marginLeft = it }
            TemplateSliderRow("Right ${marginRight.toInt()}px", marginRight, 0f..200f) { marginRight = it }
            TemplateSliderRow("Header ${headerHeight.toInt()}px", headerHeight, 0f..240f) { headerHeight = it }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Show Margin Line", style = MaterialTheme.typography.labelLarge, color = palette.primaryInk, modifier = Modifier.weight(1f))
                Switch(checked = showMargin, onCheckedChange = { showMargin = it })
            }

            // Paper Color Swatches
            Text("Paper Color", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                paperSwatches.forEach { (hex, _) ->
                    val active = paperHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(parseHexColorSafe(hex, Color.White))
                            .border(if (active) 2.5.dp else 1.dp, if (active) palette.sageActive else palette.cardBorder, CircleShape)
                            .clickable { paperHex = hex },
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) Icon(Icons.Outlined.Check, null, tint = palette.sageActive, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Line Color Swatches
            Text("Line & Accent Color", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                lineSwatches.forEach { hex ->
                    val active = lineHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(parseHexColorSafe(hex, Color.Gray))
                            .border(if (active) 2.5.dp else 1.dp, if (active) palette.sageActive else palette.cardBorder, CircleShape)
                            .clickable {
                                lineHex = hex
                                accentColorHex = hex
                            }
                    )
                }
            }

            // Save Custom Template Row
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it },
                    placeholder = { Text("Save preset name...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = {
                        val name = templateName.trim().ifBlank { "My ${selectedTemplate.name.lowercase()}" }
                        onSaveCustom(
                            CustomTemplateEntity(
                                id = UUID.randomUUID().toString(),
                                name = name,
                                baseTemplate = selectedTemplate,
                                paperColorHex = paperHex,
                                lineColorHex = lineHex,
                                lineOpacity = lineOpacity,
                                spacing = spacingY,
                                showMargin = showMargin,
                                advancedConfigJson = VlmPackageManager.serializeTemplateConfig(currentConfig)
                            )
                        )
                        templateName = ""
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(52.dp).testTag("save_custom_template_button")
                ) {
                    Text("Save")
                }
            }

            Button(
                onClick = {
                    onApplyBuiltIn(titleText, selectedTemplate, spacingY, paperHex, lineHex, lineOpacity, showMargin, currentConfig)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_template_button")
            ) {
                Text("Apply Template to Page", color = Color(0xFFF5F5F7))
            }
        }
    }
}

@Composable
private fun TemplateSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val palette = VellumTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
            color = palette.secondaryInk,
            modifier = Modifier.width(120.dp)
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = palette.sageActive, activeTrackColor = palette.sageAccent),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun TextBoxEditorBottomSheet(
    existing: VlmTextBox?,
    defaultColorHex: String,
    onSave: (text: String, fontSizeSp: Float, isBold: Boolean, colorHex: String, bgTintHex: String?) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var text by remember { mutableStateOf(existing?.text ?: "") }
    var fontSize by remember { mutableFloatStateOf(existing?.fontSizeSp ?: 20f) }
    var isBold by remember { mutableStateOf(existing?.isBold ?: false) }
    var colorHex by remember { mutableStateOf(existing?.colorHex ?: defaultColorHex) }
    var highlightTint by remember { mutableStateOf(existing?.bgTintHex) }

    val colors = listOf("#1E2325", "#2C4D3E", "#4A6B8A", "#B06756", "#D99B52", "#FFFFFF")
    val tints = listOf(null to "None", "#FEF9C3" to "Yellow", "#DCFCE7" to "Sage", "#DBEAFE" to "Sky")

    StudioSheetShell(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (existing == null) "Add Text Box" else "Edit Text Box",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.DeleteOutline, "Delete text box", tint = AccentTerracottaPrimary)
                    }
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Type note text...") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("textbox_input")
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Size ${fontSize.toInt()}sp", style = MaterialTheme.typography.labelMedium.copy(fontFamily = VellumMonoFamily), color = palette.secondaryInk)
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 12f..40f, modifier = Modifier.weight(1f))
                IconButton(onClick = { isBold = !isBold }) {
                    Icon(
                        Icons.Outlined.FormatBold,
                        "Toggle bold",
                        tint = if (isBold) palette.sageActive else palette.secondaryInk
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                colors.forEach { hex ->
                    val active = colorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(parseHexColorSafe(hex, Color.Black))
                            .border(if (active) 2.5.dp else 1.dp, if (active) palette.sageActive else palette.cardBorder, CircleShape)
                            .clickable { colorHex = hex }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tints.forEach { (hex, label) ->
                    val active = highlightTint == hex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hex != null) parseHexColorSafe(hex, Color.Transparent) else palette.cardSurface)
                            .border(if (active) 2.dp else 1.dp, if (active) palette.sageActive else palette.cardBorder, RoundedCornerShape(10.dp))
                            .clickable { highlightTint = hex }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (hex != null) Color(0xFF1F2937) else palette.primaryInk)
                    }
                }
            }
            Button(
                onClick = {
                    if (text.isNotBlank()) onSave(text.trim(), fontSize, isBold, colorHex, highlightTint)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.sageAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("textbox_save_button")
            ) {
                Text("Save Text Box", color = Color(0xFFF5F5F7))
            }
        }
    }
}
