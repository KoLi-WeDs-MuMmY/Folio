package com.example.feature.editor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.settings.LassoMode
import com.example.core.settings.LassoTypeFilters
import com.example.core.settings.PerToolSettings
import com.example.core.settings.TipShape
import com.example.core.vlm.VlmPenStyle
import com.example.core.vlm.VlmStroke
import com.example.core.vlm.VlmStrokePoint
import com.example.feature.editor.engine.drawStrokeToAndroidCanvas
import com.example.feature.editor.engine.parseHexColorSafe
import com.example.ui.components.FrostedAnchoredPopover
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Anchored per-pen configuration popover opened by tapping an already-selected pen icon.
 * Adjusting size, opacity, stabilization, pressure sensitivity, nib angle, or tip shape
 * affects ONLY this pen style (Requirement #8).
 */
@Composable
fun PenToolSettingsPopover(
    style: VlmPenStyle,
    label: String,
    settings: PerToolSettings,
    onUpdate: (PerToolSettings) -> Unit,
    onDismiss: () -> Unit,
    offset: IntOffset = IntOffset(0, 52)
) {
    val palette = VellumTheme.palette

    FrostedAnchoredPopover(
        onDismiss = onDismiss,
        accentColor = if (style == VlmPenStyle.CALLIGRAPHY) Color(0xFFD99B52) else palette.sageActive,
        offset = offset,
        widthDp = 290.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryInk
                )
                Text(
                    text = "${String.format("%.1f", settings.size)} pt",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
                    color = palette.sageActive
                )
            }

            // Live Stroke Preview Ribbon / Chisel Nib Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.recessedWell)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(40.dp)) {
                    // Render a real sample S-curve through the production ink engine so size, tip shape,
                    // nib angle, pressure taper, texture and colour match the actual page stroke.
                    val w = size.width
                    val h = size.height
                    val pad = w * 0.08f
                    val cy = h * 0.5f
                    val amp = h * 0.24f
                    val stepCount = 18
                    val pts = List(stepCount + 1) { i ->
                        val t = i.toFloat() / stepCount
                        val pressure = (0.22f + 0.86f * sin(t * PI.toFloat()).coerceAtLeast(0f)).coerceIn(0.18f, 1.15f)
                        VlmStrokePoint(
                            x = pad + (w - pad * 2f) * t,
                            y = cy + sin(t * PI.toFloat() * 2.1f) * amp,
                            pressure = pressure,
                            timeMs = (t * 420f).toLong()
                        )
                    }
                    val previewStroke = VlmStroke(
                        id = "preview",
                        points = pts,
                        colorHex = settings.colorHex,
                        strokeWidth = if (style == VlmPenStyle.HIGHLIGHTER) settings.size * 3.4f else settings.size,
                        isHighlighter = style == VlmPenStyle.HIGHLIGHTER,
                        penStyle = style,
                        nibAngleDeg = settings.nibAngleDeg,
                        opacity = settings.opacity,
                        tipShape = settings.tipShape
                    )
                    drawIntoCanvas { canvas ->
                        drawStrokeToAndroidCanvas(
                            canvas = canvas.nativeCanvas,
                            stroke = previewStroke,
                            sx = 1f,
                            sy = 1f,
                            isDarkPaper = palette.isDark
                        )
                    }
                }
            }

            // Size
            LabeledToolSlider("Size", "${String.format("%.1f", settings.size)}", settings.size, 1.5f..28f) {
                onUpdate(settings.copy(size = it))
            }
            // Opacity
            LabeledToolSlider("Opacity", "${(settings.opacity * 100).roundToInt()}%", settings.opacity, 0.15f..1f) {
                onUpdate(settings.copy(opacity = it))
            }
            // Stabilization (One-Euro Filter strength)
            LabeledToolSlider("Stabilization", "${(settings.stabilization * 100).roundToInt()}%", settings.stabilization, 0f..1f) {
                onUpdate(settings.copy(stabilization = it))
            }
            // Pressure Sensitivity
            LabeledToolSlider("Pressure Feel", "${(settings.pressureSensitivity * 100).roundToInt()}%", settings.pressureSensitivity, 0.3f..1.6f) {
                onUpdate(settings.copy(pressureSensitivity = it))
            }

            // Calligraphy Nib Angle
            if (style == VlmPenStyle.CALLIGRAPHY) {
                LabeledToolSlider("Nib Angle", "${settings.nibAngleDeg.roundToInt()}°", settings.nibAngleDeg, 0f..90f, Color(0xFFD99B52)) {
                    onUpdate(settings.copy(nibAngleDeg = it))
                }
            }

            // Tip Shape Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TipShape.entries.forEach { shape ->
                    val active = settings.tipShape == shape
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) palette.sageActive.copy(alpha = 0.24f) else palette.recessedWell,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .border(
                                width = if (active) 1.2.dp else 0.75.dp,
                                color = if (active) palette.sageActive else palette.cardBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onUpdate(settings.copy(tipShape = shape)) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = shape.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = if (active) palette.primaryInk else palette.secondaryInk
                            )
                        }
                    }
                }
            }

            // Per-Tool Color Presets
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                settings.colorPresets.take(6).forEach { hex ->
                    val c = parseHexColorSafe(hex, Color.Black)
                    val sel = settings.colorHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (sel) 2.2.dp else 1.dp,
                                color = if (sel) palette.sageActive else palette.cardBorder,
                                shape = CircleShape
                            )
                            .clickable { onUpdate(settings.copy(colorHex = hex)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LabeledToolSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color = VellumTheme.palette.sageActive,
    onChange: (Float) -> Unit
) {
    val palette = VellumTheme.palette
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = palette.secondaryInk)
            Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 10.sp), color = palette.primaryInk)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.height(26.dp)
        )
    }
}

/**
 * Anchored Lasso Mode (Freedom / Boxed) + 6 Independent Type Filters popover (Requirement #10).
 */
@Composable
fun LassoSettingsPopover(
    mode: LassoMode,
    filters: LassoTypeFilters,
    onModeChange: (LassoMode) -> Unit,
    onFiltersChange: (LassoTypeFilters) -> Unit,
    onDismiss: () -> Unit,
    offset: IntOffset = IntOffset(0, 52)
) {
    val palette = VellumTheme.palette
    FrostedAnchoredPopover(
        onDismiss = onDismiss,
        accentColor = palette.sageActive,
        offset = offset,
        widthDp = 264.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Lasso Selection",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = palette.primaryInk
            )

            // Freedom vs Boxed Segmented Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.recessedWell)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(12.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LassoMode.entries.forEach { m ->
                    val active = mode == m
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (active) palette.sageAccent else Color.Transparent)
                            .clickable { onModeChange(m) }
                            .padding(vertical = 8.dp)
                            .testTag("lasso_mode_${m.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (active) Color.White else palette.secondaryInk
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Text("Selectable Object Types", style = MaterialTheme.typography.labelSmall, color = palette.secondaryInk)

            FilterToggleRow("Handwrite", filters.handwrite) { onFiltersChange(filters.copy(handwrite = it)) }
            FilterToggleRow("Highlighter", filters.highlighter) { onFiltersChange(filters.copy(highlighter = it)) }
            FilterToggleRow("Text Boxes", filters.text) { onFiltersChange(filters.copy(text = it)) }
            FilterToggleRow("Images", filters.image) { onFiltersChange(filters.copy(image = it)) }
            FilterToggleRow("Voice Notes", filters.voiceNote) { onFiltersChange(filters.copy(voiceNote = it)) }
            FilterToggleRow("Smart Tape", filters.tape) { onFiltersChange(filters.copy(tape = it)) }
        }
    }
}

@Composable
private fun FilterToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = VellumTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.primaryInk)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = palette.sageAccent
            )
        )
    }
}
