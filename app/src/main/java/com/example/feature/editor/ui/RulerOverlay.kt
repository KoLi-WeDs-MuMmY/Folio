package com.example.feature.editor.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.editor.engine.RulerState
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Interactive translucent architectural ruler overlay positioned in page coordinates.
 * Drag body to move, drag rotate knob to spin (with magnetic snaps at 0°, 45°, 90°, -45°).
 */
@Composable
fun InteractiveRulerOverlay(
    ruler: RulerState,
    sx: Float,
    sy: Float,
    onMove: (dxPage: Float, dyPage: Float) -> Unit,
    onRotate: (newAngleDeg: Float) -> Unit,
    onClose: () -> Unit
) {
    if (!ruler.visible) return
    val density = LocalDensity.current
    val palette = VellumTheme.palette

    val wDp = with(density) { (ruler.length * sx).toDp() }.coerceAtLeast(180.dp)
    val hDp = with(density) { (ruler.thickness * sy).toDp() }.coerceAtLeast(48.dp)
    val leftPx = ((ruler.centerX - ruler.length / 2f) * sx).roundToInt()
    val topPx = ((ruler.centerY - ruler.thickness / 2f) * sy).roundToInt()

    val snapAngles = listOf(0f, 45f, 90f, -45f, -90f, 180f)
    val displayAngle = ((ruler.angleDeg % 360f) + 360f) % 360f

    Box(
        modifier = Modifier
            .offset { IntOffset(leftPx, topPx) }
            .width(wDp)
            .height(hDp)
            .graphicsLayer {
                rotationZ = ruler.angleDeg
            }
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (palette.isDark) Color(0xFF1E242E).copy(alpha = 0.78f)
                else Color(0xFFF3F6FA).copy(alpha = 0.84f)
            )
            .border(1.2.dp, palette.sageActive.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
            .pointerInput(sx, sy) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onMove(dragAmount.x / sx.coerceAtLeast(0.05f), dragAmount.y / sy.coerceAtLeast(0.05f))
                }
            }
            .testTag("canvas_ruler_overlay")
    ) {
        // Fine millimeter & centimeter tick marks along top and bottom writing edges
        Canvas(modifier = Modifier.fillMaxSize()) {
            val tickColor = if (palette.isDark) Color(0xFFDCE3EC).copy(alpha = 0.65f) else Color(0xFF28313E).copy(alpha = 0.65f)
            val stepPx = 10.dp.toPx()
            var x = stepPx
            var idx = 1
            while (x < size.width - stepPx * 0.5f) {
                val major = idx % 5 == 0
                val len = if (major) 12.dp.toPx() else 6.dp.toPx()
                drawLine(tickColor, Offset(x, 0f), Offset(x, len), strokeWidth = if (major) 1.5f else 1f)
                drawLine(tickColor, Offset(x, size.height), Offset(x, size.height - len), strokeWidth = if (major) 1.5f else 1f)
                x += stepPx
                idx++
            }
            // Center guide rule
            drawLine(
                color = palette.sageActive.copy(alpha = 0.35f),
                start = Offset(12.dp.toPx(), size.height / 2f),
                end = Offset(size.width - 12.dp.toPx(), size.height / 2f),
                strokeWidth = 1f
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Rotate handle
            Surface(
                shape = CircleShape,
                color = palette.sageChipBg,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(30.dp)
                    .pointerInput(ruler.angleDeg) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            var next = ruler.angleDeg + (dragAmount.y + dragAmount.x * 0.4f) * 0.35f
                            snapAngles.forEach { target ->
                                if (abs(next - target) < 3.5f) next = target
                            }
                            onRotate(next)
                        }
                    }
                    .testTag("ruler_rotate_handle")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.RotateRight,
                        contentDescription = "Rotate ruler",
                        tint = palette.sageActive,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (palette.isDark) Color(0xFF0E1116).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.92f)
            ) {
                Text(
                    text = "${displayAngle.roundToInt()}°",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 11.sp),
                    color = palette.primaryInk,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("ruler_close_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Hide ruler",
                    tint = palette.secondaryInk,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
