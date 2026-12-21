package com.example.feature.editor.ui

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.vlm.VlmEmbed
import com.example.ui.components.FrostedFloatingDialog
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

/**
 * Interactive non-destructive image crop & rotate floating dialog for canvas image embeds.
 */
@Composable
fun ImageCropFloatingDialog(
    embed: VlmEmbed.ImageEmbed,
    bitmap: Bitmap?,
    onApply: (cropL: Float, cropT: Float, cropR: Float, cropB: Float, rotationDeg: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VellumTheme.palette
    var cropL by remember(embed.id) { mutableFloatStateOf(embed.cropLeft) }
    var cropT by remember(embed.id) { mutableFloatStateOf(embed.cropTop) }
    var cropR by remember(embed.id) { mutableFloatStateOf(embed.cropRight) }
    var cropB by remember(embed.id) { mutableFloatStateOf(embed.cropBottom) }
    var rot by remember(embed.id) { mutableFloatStateOf(embed.rotationDeg) }

    FrostedFloatingDialog(
        onDismiss = onDismiss,
        accentColor = Color(0xFF60A5FA),
        maxWidth = 480.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Crop & Rotate Image",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = EditorialSerifFamily),
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { rot = (rot + 90f) % 360f }) {
                    Icon(Icons.AutoMirrored.Outlined.RotateRight, "Rotate 90°", tint = palette.sageActive)
                }
                IconButton(onClick = {
                    cropL = 0f; cropT = 0f; cropR = 1f; cropB = 1f; rot = 0f
                }) {
                    Icon(Icons.Outlined.RestartAlt, "Reset", tint = palette.secondaryInk)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, "Close", tint = palette.secondaryInk)
                }
            }

            // Live crop frame preview
            if (bitmap != null) {
                val imgBmp = remember(bitmap) { bitmap.asImageBitmap() }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0A0C10))
                ) {
                    val dstW = size.width.toInt()
                    val dstH = size.height.toInt()
                    drawImage(imgBmp, dstSize = IntSize(dstW, dstH), alpha = 0.35f)

                    val sx = (cropL * imgBmp.width).toInt().coerceIn(0, imgBmp.width - 1)
                    val sy = (cropT * imgBmp.height).toInt().coerceIn(0, imgBmp.height - 1)
                    val sw = ((cropR - cropL) * imgBmp.width).toInt().coerceIn(1, imgBmp.width - sx)
                    val sh = ((cropB - cropT) * imgBmp.height).toInt().coerceIn(1, imgBmp.height - sy)

                    val dx = (cropL * size.width).toInt()
                    val dy = (cropT * size.height).toInt()
                    val dw = ((cropR - cropL) * size.width).toInt().coerceAtLeast(2)
                    val dh = ((cropB - cropT) * size.height).toInt().coerceAtLeast(2)

                    drawImage(
                        image = imgBmp,
                        srcOffset = IntOffset(sx, sy),
                        srcSize = IntSize(sw, sh),
                        dstOffset = IntOffset(dx, dy),
                        dstSize = IntSize(dw, dh)
                    )
                    drawRect(
                        color = Color(0xFF60A5FA),
                        topLeft = Offset(dx.toFloat(), dy.toFloat()),
                        size = Size(dw.toFloat(), dh.toFloat()),
                        style = Stroke(2.dp.toPx())
                    )
                    // Rule of thirds lines
                    val t1x = dx + dw / 3f; val t2x = dx + dw * 2f / 3f
                    val t1y = dy + dh / 3f; val t2y = dy + dh * 2f / 3f
                    drawLine(Color.White.copy(alpha = 0.4f), Offset(t1x, dy.toFloat()), Offset(t1x, (dy + dh).toFloat()), 1f)
                    drawLine(Color.White.copy(alpha = 0.4f), Offset(t2x, dy.toFloat()), Offset(t2x, (dy + dh).toFloat()), 1f)
                    drawLine(Color.White.copy(alpha = 0.4f), Offset(dx.toFloat(), t1y), Offset((dx + dw).toFloat(), t1y), 1f)
                    drawLine(Color.White.copy(alpha = 0.4f), Offset(dx.toFloat(), t2y), Offset((dx + dw).toFloat(), t2y), 1f)
                }
            }

            // Presets
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Free" to null, "Center 80%" to 0.10f, "Square" to -1f, "Banner" to -2f).forEach { (label, code) ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.cardSurface)
                            .border(1.dp, palette.cardBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                when (code) {
                                    0.10f -> { cropL = 0.1f; cropT = 0.1f; cropR = 0.9f; cropB = 0.9f }
                                    -1f -> { cropL = 0.12f; cropT = 0.08f; cropR = 0.88f; cropB = 0.92f }
                                    -2f -> { cropL = 0f; cropT = 0.25f; cropR = 1f; cropB = 0.75f }
                                    else -> { cropL = 0f; cropT = 0f; cropR = 1f; cropB = 1f }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = palette.primaryInk)
                    }
                }
            }

            CropSliderRow("Left ${(cropL * 100).toInt()}%", cropL, 0f..(cropR - 0.15f).coerceAtLeast(0.05f)) { cropL = it }
            CropSliderRow("Right ${(cropR * 100).toInt()}%", cropR, (cropL + 0.15f).coerceAtMost(0.95f)..1f) { cropR = it }
            CropSliderRow("Top ${(cropT * 100).toInt()}%", cropT, 0f..(cropB - 0.15f).coerceAtLeast(0.05f)) { cropT = it }
            CropSliderRow("Bottom ${(cropB * 100).toInt()}%", cropB, (cropT + 0.15f).coerceAtMost(0.95f)..1f) { cropB = it }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    onApply(cropL, cropT, cropR, cropB, rot)
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_image_crop_button")
            ) {
                Text("Apply Crop", color = Color.White)
            }
        }
    }
}

@Composable
private fun CropSliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val palette = VellumTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily),
            color = palette.secondaryInk,
            modifier = Modifier.width(86.dp)
        )
        Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
    }
}
