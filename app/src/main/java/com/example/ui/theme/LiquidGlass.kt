package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.settings.AppThemeStyle

/** Shared liquid-morphism spring specs for big, visibly expanding interactions. */
object LiquidMotion {
    val expandSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 260f
    )
    val softSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )
    val expandSizeSpring = spring<Dp>(
        dampingRatio = 0.68f,
        stiffness = 300f
    )
}

/**
 * Reusable stylus & pointer hover animation modifier.
 * Gives pens, buttons, cards, folders, settings rows and popovers tactile spring scale,
 * elevation lift and subtle glow rim while hovering with a stylus or mouse.
 */
fun Modifier.stylusHoverMotion(
    hoverScale: Float = 1.055f,
    hoverLiftDp: Dp = 3.dp,
    activeScale: Float = 1.0f,
    isActive: Boolean = false,
    onHoverChanged: ((Boolean) -> Unit)? = null
): Modifier = composed {
    val isLiquid = VellumTheme.palette.isLiquidGlass
    var hovered by remember { mutableStateOf(false) }
    val targetScale = when {
        hovered && isLiquid -> hoverScale + 0.045f
        hovered -> hoverScale
        isActive && isLiquid -> maxOf(activeScale, 1.08f)
        isActive -> activeScale
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (isLiquid) LiquidMotion.expandSpring else LiquidMotion.softSpring,
        label = "stylus_hover_scale"
    )
    val lift by animateDpAsState(
        targetValue = when {
            hovered && isLiquid -> hoverLiftDp + 2.dp
            hovered -> hoverLiftDp
            else -> 0.dp
        },
        animationSpec = LiquidMotion.expandSizeSpring,
        label = "stylus_hover_lift"
    )
    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Enter -> {
                            hovered = true
                            onHoverChanged?.invoke(true)
                        }
                        PointerEventType.Exit -> {
                            hovered = false
                            onHoverChanged?.invoke(false)
                        }
                        else -> Unit
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = -lift.toPx()
        }
}

/**
 * Applies translucent chromatic liquid-glass styling with specular rim lighting and
 * subtle hover expansion when the Liquid Glass theme is active.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(24.dp),
    tintAlpha: Float = 0.22f,
    borderAlpha: Float = 0.42f,
    elevation: Dp = 14.dp
): Modifier = composed {
    val palette = VellumTheme.palette
    if (!palette.isLiquidGlass) return@composed this
    val glassFill = Brush.linearGradient(
        colors = listOf(
            Color(0xFF283766).copy(alpha = tintAlpha + 0.36f),
            Color(0xFF141D3B).copy(alpha = tintAlpha + 0.30f),
            Color(0xFF1B1538).copy(alpha = tintAlpha + 0.34f)
        )
    )
    val specularRim = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFFFFF).copy(alpha = borderAlpha + 0.16f),
            Color(0xFF7CE8FF).copy(alpha = borderAlpha),
            Color(0xFFC57CFF).copy(alpha = borderAlpha * 0.85f),
            Color(0xFFFFFFFF).copy(alpha = 0.14f)
        )
    )
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = palette.liquidPrimary.copy(alpha = 0.38f),
            spotColor = palette.liquidSecondary.copy(alpha = 0.28f)
        )
        .clip(shape)
        .background(glassFill)
        .border(width = 1.25.dp, brush = specularRim, shape = shape)
}

/**
 * Animated liquid-glass aurora backdrop tuned for the Liquid Glass theme.
 * Four slow, softly blended caustic blobs drift behind translucent surfaces.
 */
@Composable
fun LiquidGlassBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "liquid_backdrop")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liquid_phase"
    )
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liquid_drift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = Color(0xFF07080F))
        drawLiquidBlob(
            center = Offset(size.width * (0.18f + 0.14f * phase), size.height * (0.22f + 0.08f * drift)),
            radius = size.minDimension * 0.58f,
            color = Color(0xFF3B6CFF).copy(alpha = 0.42f),
            highlight = Color(0xFF7B5CFF).copy(alpha = 0.30f)
        )
        drawLiquidBlob(
            center = Offset(size.width * (0.86f - 0.16f * drift), size.height * (0.30f + 0.12f * phase)),
            radius = size.minDimension * 0.50f,
            color = Color(0xFF18C8C8).copy(alpha = 0.32f),
            highlight = Color(0xFF69FFE0).copy(alpha = 0.22f)
        )
        drawLiquidBlob(
            center = Offset(size.width * (0.54f + 0.18f * drift), size.height * (0.82f - 0.10f * phase)),
            radius = size.minDimension * 0.62f,
            color = Color(0xFFB14CFF).copy(alpha = 0.32f),
            highlight = Color(0xFFFF6BC8).copy(alpha = 0.22f)
        )
        drawLiquidBlob(
            center = Offset(size.width * (0.12f + 0.10f * phase), size.height * (0.88f - 0.08f * drift)),
            radius = size.minDimension * 0.42f,
            color = Color(0xFF2E8BFF).copy(alpha = 0.28f),
            highlight = Color(0xFF7CF7FF).copy(alpha = 0.18f)
        )
    }
}

private fun DrawScope.drawLiquidBlob(
    center: Offset,
    radius: Float,
    color: Color,
    highlight: Color
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight, color, Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}
