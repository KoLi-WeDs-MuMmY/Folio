package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ui.theme.VellumTheme

/**
 * Centered frosted-glass floating dialog window replacing bottom popups across Vellum.
 * Uses rich liquid-glass gradients, colored accent rim glow, and spring entrance motion.
 */
@Composable
fun FrostedFloatingDialog(
    onDismiss: () -> Unit,
    accentColor: Color = VellumTheme.palette.sageActive,
    maxWidth: Dp = 540.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = VellumTheme.palette
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.93f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "floating_dialog_scale"
    )
    val alphaAnim by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "floating_dialog_alpha"
    )

    val shape = RoundedCornerShape(26.dp)
    val bgBrush = if (palette.isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF1A202B).copy(alpha = 0.95f),
                Color(0xFF11151D).copy(alpha = 0.96f),
                Color(0xFF0C0F15).copy(alpha = 0.98f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFFFFFFF).copy(alpha = 0.94f),
                Color(0xFFF3F6FB).copy(alpha = 0.95f),
                Color(0xFFECF1F8).copy(alpha = 0.96f)
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = alphaAnim
                    }
                    .shadow(
                        elevation = if (palette.isDark) 28.dp else 18.dp,
                        shape = shape,
                        ambientColor = accentColor.copy(alpha = if (palette.isDark) 0.25f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.72f else 0.18f)
                    )
                    .clip(shape)
                    .background(bgBrush)
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            if (palette.isDark) {
                                listOf(
                                    accentColor.copy(alpha = 0.42f),
                                    Color.White.copy(alpha = 0.10f),
                                    Color.White.copy(alpha = 0.05f)
                                )
                            } else {
                                listOf(
                                    accentColor.copy(alpha = 0.28f),
                                    Color(0xFF0F172A).copy(alpha = 0.08f)
                                )
                            }
                        ),
                        shape = shape
                    )
                    .drawWithContent {
                        drawContent()
                        if (palette.isDark) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        accentColor.copy(alpha = 0.58f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(28.dp.toPx(), 1.dp.toPx()),
                                end = Offset(size.width - 28.dp.toPx(), 1.dp.toPx()),
                                strokeWidth = 1.4.dp.toPx()
                            )
                        }
                    }
                    .padding(top = 18.dp)
            ) {
                content()
            }
        }
    }
}

/**
 * Compact anchored frosted floating popover card placed near a tapped toolbar control.
 */
@Composable
fun FrostedAnchoredPopover(
    onDismiss: () -> Unit,
    accentColor: Color = VellumTheme.palette.sageActive,
    offset: IntOffset = IntOffset(0, 12),
    alignment: Alignment = Alignment.TopCenter,
    widthDp: Dp = 280.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = VellumTheme.palette
    val shape = RoundedCornerShape(20.dp)
    val bgBrush = if (palette.isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF1D2430).copy(alpha = 0.96f),
                Color(0xFF12161E).copy(alpha = 0.97f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFFFFFFF).copy(alpha = 0.95f),
                Color(0xFFF2F6FC).copy(alpha = 0.96f)
            )
        )
    }

    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 210.dp, max = widthDp)
                .shadow(
                    elevation = if (palette.isDark) 24.dp else 14.dp,
                    shape = shape,
                    ambientColor = accentColor.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.7f else 0.16f)
                )
                .clip(shape)
                .background(bgBrush)
                .border(
                    width = 1.dp,
                    color = if (palette.isDark) accentColor.copy(alpha = 0.34f) else Color(0xFF0F172A).copy(alpha = 0.10f),
                    shape = shape
                )
                .padding(14.dp)
        ) {
            content()
        }
    }
}
