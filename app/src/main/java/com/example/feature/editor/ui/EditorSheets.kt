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

private enum class TemplateStudioTab(val label: String) {
    PALETTES("Palettes"),
    SIZE("Size"),
    PATTERN("Pattern"),
    IMAGE("Image")
}

private data class PaperPalettePreset(
    val name: String,
    val template: PageTemplate,
    val paperHex: String,
    val lineHex: String,
    val spacing: Float,
    val opacity: Float,
    val showMargin: Boolean = false
)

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
    onApplyPageSize: (Float, Float) -> Unit = { _, _ -> },
    onToggleOrientation: () -> Unit = {},
    onSetCanvasMode: (com.example.core.vlm.VlmCanvasMode) -> Unit = {},
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val initCfg = currentPage.templateConfig ?: VlmTemplateConfig(
        spacingX = currentPage.templateSpacing,
        spacingY = currentPage.templateSpacing
    )

    var activeTab by remember { mutableStateOf(TemplateStudioTab.PALETTES) }
    var titleText by remember(currentTitle) { mutableStateOf(currentTitle) }
    var templateName by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf(currentPage.template) }
    var paperHex by remember { mutableStateOf(currentPage.paperColorHex) }
    var lineHex by remember { mutableStateOf(currentPage.lineColorHex ?: "#CFC8B8") }
    var lineOpacity by remember { mutableFloatStateOf(currentPage.lineOpacity) }
    var showMargin by remember { mutableStateOf(currentPage.showMargin) }

    // Page pixel dimensions
    var pageWText by remember(currentPage.width) { mutableStateOf(currentPage.width.toInt().toString()) }
    var pageHText by remember(currentPage.height) { mutableStateOf(currentPage.height.toInt().toString()) }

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

    val curatedPalettes = remember {
        listOf(
            PaperPalettePreset("Ruled Cream", PageTemplate.RULED, "#FAF8F3", "#CFC8B8", 42f, 0.72f, true),
            PaperPalettePreset("Grid White", PageTemplate.GRID, "#FFFFFF", "#CBD5E1", 34f, 0.65f),
            PaperPalettePreset("Dot Journal", PageTemplate.DOTTED, "#F7F4ED", "#94A3B8", 36f, 0.78f),
            PaperPalettePreset("Cornell Study", PageTemplate.CORNELL, "#FAF8F3", "#BFC8C0", 40f, 0.75f, true),
            PaperPalettePreset("Blank Pure", PageTemplate.BLANK, "#FFFFFF", "#CBD5E1", 40f, 0.5f),
            PaperPalettePreset("Sage Linen", PageTemplate.RULED, "#EBF1EE", "#7EB396", 44f, 0.55f, true),
            PaperPalettePreset("Night Dots", PageTemplate.DOTTED, "#1E222A", "#60A5FA", 36f, 0.52f),
            PaperPalettePreset("AMOLED Grid", PageTemplate.GRID, "#0D1014", "#374151", 38f, 0.68f)
        )
    }

    val paperSwatches = listOf("#FAF8F3", "#FFFFFF", "#F3EFE6", "#EBF1EE", "#EBF0F6", "#FEF9E7", "#1E222A", "#0D1014")
    val lineSwatches = listOf("#CFC8B8", "#94A3B8", "#7EB396", "#4A6B8A", "#B06756", "#374151", "#60A5FA")

    val previewPage = remember(selectedTemplate, paperHex, lineHex, lineOpacity, showMargin, currentConfig, currentPage.width, currentPage.height) {
        VlmPageJson(
            width = currentPage.width,
            height = currentPage.height,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Template Studio",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${currentPage.width.toInt()}×${currentPage.height.toInt()} px",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                    color = palette.sageActive
                )
            }

            // Clean 4-Section Drill-Down Sub-Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.recessedWell)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TemplateStudioTab.entries.forEach { tab ->
                    val active = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) palette.sageAccent else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 8.dp)
                            .testTag("template_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (active) Color.White else palette.secondaryInk,
                            maxLines = 1
                        )
                    }
                }
            }

            // Live Compact Preview Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val previewAspect = (previewPage.width / previewPage.height.coerceAtLeast(1f)).coerceIn(0.55f, 1.8f)
                Box(
                    modifier = Modifier
                        .height(74.dp)
                        .aspectRatio(previewAspect)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, palette.sageBorder, RoundedCornerShape(10.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPageTemplateStyled(previewPage, size.width / previewPage.width, size.height / previewPage.height)
                    }
                }
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("template_title_input")
                )
            }

            // Sub-section Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    TemplateStudioTab.PALETTES -> {
                        Text("Curated Paper Palettes", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            curatedPalettes.forEach { preset ->
                                val isMatch = selectedTemplate == preset.template && paperHex.equals(preset.paperHex, true)
                                val cardPreview = remember(preset) {
                                    VlmPageJson(
                                        width = 400f,
                                        height = 520f,
                                        template = preset.template,
                                        templateSpacing = preset.spacing,
                                        paperColorHex = preset.paperHex,
                                        lineColorHex = preset.lineHex,
                                        lineOpacity = preset.opacity,
                                        showMargin = preset.showMargin
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isMatch) palette.sageChipBg else palette.cardSurface)
                                        .border(if (isMatch) 2.dp else 1.dp, if (isMatch) palette.sageActive else palette.cardBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedTemplate = preset.template
                                            paperHex = preset.paperHex
                                            lineHex = preset.lineHex
                                            spacingX = preset.spacing
                                            spacingY = preset.spacing
                                            lineOpacity = preset.opacity
                                            showMargin = preset.showMargin
                                        }
                                        .padding(7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(78.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .border(0.75.dp, palette.cardBorder, RoundedCornerShape(7.dp))
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawPageTemplateStyled(cardPreview, size.width / 400f, size.height / 520f)
                                        }
                                    }
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primaryInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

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
                                        .height(38.dp)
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

                        if (customTemplates.isNotEmpty()) {
                            Text("Your Saved Presets", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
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
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(parseHexColorSafe(tpl.paperColorHex, Color(0xFFFAF8F3)))
                                                .border(0.8.dp, palette.cardBorder, RoundedCornerShape(6.dp))
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(tpl.name, style = MaterialTheme.typography.labelSmall, color = palette.primaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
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
                    }

                    TemplateStudioTab.SIZE -> {
                        val isInfinite = currentPage.canvasMode == com.example.core.vlm.VlmCanvasMode.INFINITE
                        Text("Canvas Mode", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onSetCanvasMode(com.example.core.vlm.VlmCanvasMode.PAGED) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (!isInfinite) palette.sageChipBg else Color.Transparent
                                ),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("template_mode_paged_button")
                            ) {
                                Text("Paged Sheet", color = if (!isInfinite) palette.sageActive else palette.secondaryInk)
                            }
                            OutlinedButton(
                                onClick = { onSetCanvasMode(com.example.core.vlm.VlmCanvasMode.INFINITE) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isInfinite) palette.sageChipBg else Color.Transparent
                                ),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("template_mode_infinite_button")
                            ) {
                                Text("∞ Infinite Canvas", color = if (isInfinite) palette.sageActive else palette.secondaryInk)
                            }
                        }

                        val isLandscape = currentPage.width > currentPage.height
                        OutlinedButton(
                            onClick = {
                                onToggleOrientation()
                                val tmp = pageWText
                                pageWText = pageHText
                                pageHText = tmp
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("template_flip_orientation_button")
                        ) {
                            Text(
                                text = if (isLandscape) "Flip to Portrait (${currentPage.height.toInt()} × ${currentPage.width.toInt()} px)"
                                else "Flip to Landscape (${currentPage.height.toInt()} × ${currentPage.width.toInt()} px)",
                                color = palette.sageActive
                            )
                        }

                        Text("Exact Pixel Dimensions", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = pageWText,
                                onValueChange = { pageWText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Width (px)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Text("×", color = palette.secondaryInk)
                            OutlinedTextField(
                                value = pageHText,
                                onValueChange = { pageHText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Height (px)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                val w = pageWText.toFloatOrNull() ?: currentPage.width
                                val h = pageHText.toFloatOrNull() ?: currentPage.height
                                onApplyPageSize(w, h)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("template_apply_size_button")
                        ) {
                            Text("Apply Pixel Size", color = Color.White)
                        }

                        Text("Standard Paper Presets", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        listOf(
                            Triple("A4 Portrait", 1000f, 1414f),
                            Triple("A4 Landscape", 1414f, 1000f),
                            Triple("US Letter", 1000f, 1294f),
                            Triple("Tablet 4:3", 1200f, 900f),
                            Triple("Widescreen 16:9", 1600f, 900f),
                            Triple("Square Canvas", 1080f, 1080f)
                        ).forEach { (label, w, h) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.cardSurface)
                                    .border(0.8.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        pageWText = w.toInt().toString()
                                        pageHText = h.toInt().toString()
                                        onApplyPageSize(w, h)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.primaryInk, modifier = Modifier.weight(1f))
                                Text("${w.toInt()} × ${h.toInt()} px", style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily), color = palette.secondaryInk)
                            }
                        }
                    }

                    TemplateStudioTab.PATTERN -> {
                        Text("Grid / Line Count (0 = Auto)", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        TemplateSliderRow(if (columns == 0) "Columns Auto" else "Columns $columns", columns.toFloat(), 0f..40f) {
                            columns = it.toInt().let { v -> if (v in 1..3) 4 else v }
                        }
                        TemplateSliderRow(if (rows == 0) "Rows Auto" else "Rows $rows", rows.toFloat(), 0f..60f) {
                            rows = it.toInt().let { v -> if (v in 1..3) 4 else v }
                        }
                        Text("Pixel Spacing & Thickness", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        TemplateSliderRow("Spacing X ${spacingX.toInt()}px", spacingX, 14f..120f) { spacingX = it }
                        TemplateSliderRow("Spacing Y ${spacingY.toInt()}px", spacingY, 14f..120f) { spacingY = it }
                        TemplateSliderRow("Line Thick ${"%.1f".format(strokeThicknessPx)}px", strokeThicknessPx, 0.5f..5f) { strokeThicknessPx = it }
                        TemplateSliderRow("Dot Radius ${"%.1f".format(dotRadiusPx)}px", dotRadiusPx, 0.8f..6f) { dotRadiusPx = it }
                        TemplateSliderRow("Opacity ${(lineOpacity * 100).toInt()}%", lineOpacity, 0.12f..1f) { lineOpacity = it }

                        Text("Line Style & Accent Every Nth", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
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

                        Text("Paper Color", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            paperSwatches.forEach { hex ->
                                val active = paperHex.equals(hex, true)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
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

                        Text("Line & Accent Color", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            lineSwatches.forEach { hex ->
                                val active = lineHex.equals(hex, true)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColorSafe(hex, Color.Gray))
                                        .border(if (active) 2.5.dp else 1.dp, if (active) palette.sageActive else palette.cardBorder, CircleShape)
                                        .clickable { lineHex = hex; accentColorHex = hex }
                                )
                            }
                        }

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
                    }

                    TemplateStudioTab.IMAGE -> {
                        Text(
                            text = "Import any size image as a page template. The page automatically resizes to match the image's natural pixel dimensions and sits beneath your ink.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryInk
                        )
                        Button(
                            onClick = onImportBackgroundImage,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("template_import_image_button")
                        ) {
                            Icon(Icons.Outlined.Image, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choose Any-Size Image Template", color = Color.White)
                        }
                        if (currentPage.bgImageAsset != null) {
                            Text("Fit Mode", style = MaterialTheme.typography.labelLarge, color = palette.secondaryInk)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VlmBgFitMode.entries.forEach { mode ->
                                    val active = bgFitMode == mode
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (active) palette.sageChipBg else palette.cardSurface)
                                            .border(1.dp, if (active) palette.sageBorder else palette.cardBorder, RoundedCornerShape(8.dp))
                                            .clickable { bgFitMode = mode }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = palette.primaryInk)
                                    }
                                }
                            }
                            TemplateSliderRow("BG Opacity ${(bgOpacity * 100).toInt()}%", bgOpacity, 0.15f..1f) { bgOpacity = it }
                            OutlinedButton(
                                onClick = onClearBackgroundImage,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(44.dp)
                            ) {
                                Text("Remove Template Image", color = AccentTerracottaPrimary)
                            }
                        }
                    }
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

/**
 * Floating Recordings Manager opened when tapping the Mic icon in the toolbar.
 * Lists every voice recording in the note with play/pause, jump-to-page, delete, and Record New.
 */
@Composable
fun RecordingsManagerDialog(
    pages: List<VlmPageJson>,
    playingAudioId: String?,
    isRecording: Boolean,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onTogglePlay: (com.example.core.vlm.VlmEmbed.AudioWaveform) -> Unit,
    onJumpTo: (String) -> Unit,
    onDelete: (id: String, pageIndex: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    val items = remember(pages) {
        buildList {
            pages.forEachIndexed { idx, pg ->
                pg.embeds.filterIsInstance<com.example.core.vlm.VlmEmbed.AudioWaveform>().forEach { audio ->
                    add(idx to audio)
                }
            }
        }
    }

    StudioSheetShell(onDismiss = onDismiss, accentColor = AccentTerracottaPrimary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Voice Recordings (${items.size})",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (isRecording) onStopRecording() else {
                            onDismiss()
                            onStartRecording()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) Color(0xFFEF4444) else palette.sageAccent),
                    modifier = Modifier.height(44.dp).testTag("recordings_manager_record_button")
                ) {
                    Text(if (isRecording) "Stop" else "Record New", color = Color.White)
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = "No voice notes yet. Tap Record New, or long-press anywhere on the canvas to pin a recording right at that spot.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryInk,
                    modifier = Modifier.padding(vertical = 22.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items.forEach { (pageIdx, audio) ->
                        val isPlaying = playingAudioId == audio.id
                        val totalSec = (audio.durationMs / 1000L).coerceAtLeast(0L)
                        val durLabel = "%d:%02d".format(totalSec / 60L, totalSec % 60L)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isPlaying) palette.sageChipBg else palette.cardSurface)
                                .border(1.dp, if (isPlaying) palette.sageActive else palette.cardBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    onJumpTo(audio.id)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying) Color(0xFF10B981) else palette.sageAccent)
                                    .clickable { onTogglePlay(audio) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (isPlaying) "II" else "▶", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(audio.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = palette.primaryInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Page ${pageIdx + 1} · $durLabel", style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily), color = palette.secondaryInk)
                            }
                            IconButton(onClick = { onDelete(audio.id, pageIdx) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Delete recording", tint = AccentTerracottaPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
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
