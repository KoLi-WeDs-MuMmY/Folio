package com.example.feature.editor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.editor.engine.parseHexColorSafe
import com.example.ui.components.FrostedAnchoredPopover
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

private fun colorToHsv(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    return hsv
}

private fun hsvToHex(h: Float, s: Float, v: Float): String {
    val argb = android.graphics.Color.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
    return "#%06X".format(0xFFFFFF and argb)
}

/**
 * Sleek anchored 2D Saturation/Brightness gradient square + Hue slider + Hex input
 * + recent swatches color picker popover (Requirement #9).
 */
@Composable
fun ColorGradientPickerPopover(
    currentHex: String,
    recentColors: List<String>,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit,
    offset: IntOffset = IntOffset(0, 52)
) {
    val palette = VellumTheme.palette
    val initialColor = remember(currentHex) { parseHexColorSafe(currentHex, Color(0xFF1E2325)) }
    val initHsv = remember(currentHex) { colorToHsv(initialColor) }

    var hue by remember(currentHex) { mutableFloatStateOf(initHsv[0]) }
    var sat by remember(currentHex) { mutableFloatStateOf(initHsv[1]) }
    var valB by remember(currentHex) { mutableFloatStateOf(initHsv[2]) }
    var hexText by remember(currentHex) { mutableStateOf(currentHex.uppercase()) }

    val previewHex = hsvToHex(hue, sat, valB)
    val previewColor = parseHexColorSafe(previewHex, initialColor)

    fun applyHsv(nh: Float = hue, ns: Float = sat, nv: Float = valB) {
        hue = nh.coerceIn(0f, 360f)
        sat = ns.coerceIn(0f, 1f)
        valB = nv.coerceIn(0f, 1f)
        val hx = hsvToHex(hue, sat, valB)
        hexText = hx
        onColorSelected(hx)
    }

    FrostedAnchoredPopover(
        onDismiss = onDismiss,
        accentColor = previewColor,
        alignment = Alignment.TopEnd,
        offset = offset,
        widthDp = 280.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header + Live Color Preview Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Ink Color",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryInk
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = previewColor,
                    modifier = Modifier
                        .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .testTag("color_picker_preview_pill")
                ) {
                    val isDark = (previewColor.red * 0.299f + previewColor.green * 0.587f + previewColor.blue * 0.114f) < 0.5f
                    Text(
                        text = previewHex,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 10.sp),
                        color = if (isDark) Color.White else Color(0xFF0F172A),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 2D Saturation / Brightness Gradient Square
            val pureHueColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            applyHsv(
                                ns = (pos.x / size.width.toFloat()).coerceIn(0f, 1f),
                                nv = 1f - (pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                            )
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            applyHsv(
                                ns = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                                nv = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                            )
                        }
                    }
                    .testTag("color_picker_sv_square")
            ) {
                drawRect(color = pureHueColor)
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color.White, Color.Transparent))
                )
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                )
                val cx = sat * size.width
                val cy = (1f - valB) * size.height
                drawCircle(Color.Black.copy(alpha = 0.55f), radius = 10.dp.toPx(), center = Offset(cx, cy), style = Stroke(3.dp.toPx()))
                drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
            }

            // Rainbow Hue Slider
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(999.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            applyHsv(nh = (pos.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            applyHsv(nh = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f) * 360f)
                        }
                    }
                    .testTag("color_picker_hue_slider")
            ) {
                val rainbow = listOf(
                    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(rainbow),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                val hx = (hue / 360f).coerceIn(0f, 1f) * size.width
                drawCircle(Color.White, radius = size.height * 0.48f, center = Offset(hx, size.height / 2f))
                drawCircle(Color.Black.copy(alpha = 0.35f), radius = size.height * 0.48f, center = Offset(hx, size.height / 2f), style = Stroke(1.5.dp.toPx()))
            }

            // Hex Input Row + Apply
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.recessedWell)
                        .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = hexText,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().take(7)
                            hexText = clean
                            if (clean.matches(Regex("^#[0-9A-F]{6}$"))) {
                                val c = parseHexColorSafe(clean, previewColor)
                                val hsv = colorToHsv(c)
                                hue = hsv[0]; sat = hsv[1]; valB = hsv[2]
                                onColorSelected(clean)
                            }
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = VellumMonoFamily,
                            color = palette.primaryInk
                        ),
                        cursorBrush = SolidColor(palette.sageActive),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (hexText.matches(Regex("^#[0-9A-F]{6}$"))) {
                                onColorSelected(hexText)
                                onDismiss()
                            }
                        }),
                        modifier = Modifier.fillMaxWidth().testTag("color_picker_hex_input")
                    )
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.sageAccent)
                        .clickable {
                            onColorSelected(previewHex)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Check, "Apply color", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            // Recent / Favorite Swatches Grid
            if (recentColors.isNotEmpty()) {
                Text(
                    text = "Recent & Saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryInk
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    recentColors.take(7).forEach { hex ->
                        val c = parseHexColorSafe(hex, Color.Black)
                        val selected = currentHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(26.dp)
                                .shadow(if (selected) 4.dp else 1.dp, CircleShape)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) palette.sageActive else palette.cardBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    val hsv = colorToHsv(c)
                                    hue = hsv[0]; sat = hsv[1]; valB = hsv[2]
                                    hexText = hex.uppercase()
                                    onColorSelected(hex)
                                }
                        )
                    }
                }
            }
        }
    }
}
