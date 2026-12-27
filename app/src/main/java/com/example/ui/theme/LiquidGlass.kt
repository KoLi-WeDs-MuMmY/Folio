package com.example.ui.theme

import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Shared liquid-morphism spring specs for smooth, visibly expanding interactions. */
object LiquidMotion {
    val expandSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = 240f
    )
    val morphCornerSpring = spring<Dp>(
        dampingRatio = 0.64f,
        stiffness = 260f
    )
    val softSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )
    val expandSizeSpring = spring<Dp>(
        dampingRatio = 0.66f,
        stiffness = 280f
    )
}

/**
 * Hardware-accelerated Gaussian blur for Android 12+ (API 31+) with zero-overhead fallback
 * on older devices or when system Power Saver is enabled.
 */
fun Modifier.liquidBlur(radiusDp: Dp = 18.dp): Modifier = composed {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || radiusDp <= 0.dp) return@composed this
    val context = LocalContext.current
    val powerSave = remember(context) {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }
    if (powerSave) return@composed this
    this.graphicsLayer {
        val r = radiusDp.toPx().coerceAtLeast(1f)
        renderEffect = RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }
}

/**
 * Reusable stylus & pointer hover animation modifier.
 * Gives pens, buttons, cards, folders, settings rows and popovers tactile spring scale,
 * elevation lift, and a subtle pointer-tracking glow sheen while hovering with a stylus or mouse.
 * Never consumes pointer events, so press/hold/drag gestures always fire reliably.
 */
fun Modifier.stylusHoverMotion(
    hoverScale: Float = 1.055f,
    hoverLiftDp: Dp = 3.dp,
    activeScale: Float = 1.0f,
    isActive: Boolean = false,
    onHoverChanged: ((Boolean) -> Unit)? = null
): Modifier = composed {
    val palette = VellumTheme.palette
    val isLiquid = palette.isLiquidGlass
    var hovered by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }
    var hoverPos by remember { mutableStateOf(Offset.Unspecified) }

    val activeHover = hovered && !isPressed
    val targetScale = when {
        activeHover && isLiquid -> hoverScale + 0.055f
        activeHover -> hoverScale
        isActive && isLiquid -> maxOf(activeScale, 1.09f)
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
            activeHover && isLiquid -> hoverLiftDp + 3.dp
            activeHover -> hoverLiftDp
            else -> 0.dp
        },
        animationSpec = LiquidMotion.expandSizeSpring,
        label = "stylus_hover_lift"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (activeHover) (if (isLiquid) 0.28f else 0.14f) else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "stylus_hover_glow"
    )

    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val pos = event.changes.firstOrNull()?.position ?: Offset.Unspecified
                    when (event.type) {
                        PointerEventType.Enter -> {
                            hovered = true
                            hoverPos = pos
                            onHoverChanged?.invoke(true)
                        }
                        PointerEventType.Move -> {
                            if (hovered && !isPressed) {
                                hoverPos = pos
                            }
                        }
                        PointerEventType.Press -> {
                            // Yield immediately so hold-and-move / drag gestures are never fought by hover lift.
                            isPressed = true
                        }
                        PointerEventType.Release -> {
                            isPressed = false
                        }
                        PointerEventType.Exit -> {
                            hovered = false
                            isPressed = false
                            hoverPos = Offset.Unspecified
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
        .drawWithContent {
            drawContent()
            if (glowAlpha > 0.01f && hoverPos != Offset.Unspecified) {
                val glowColor = if (isLiquid) Color(0xFF8EEAFF) else Color.White
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                        center = hoverPos,
                        radius = maxOf(size.width, size.height) * 0.72f
                    )
                )
            }
        }
}

/**
 * Applies translucent chromatic liquid-glass styling with specular rim lighting,
 * inner caustic glow, and elevated ambient bloom when the Liquid Glass theme is active.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape = RoundedCornerShape(26.dp),
    tintAlpha: Float = 0.24f,
    borderAlpha: Float = 0.50f,
    elevation: Dp = 18.dp
): Modifier = composed {
    val palette = VellumTheme.palette
    if (!palette.isLiquidGlass) return@composed this
    val glassFill = Brush.linearGradient(
        colors = listOf(
            Color(0xFF2D4078).copy(alpha = tintAlpha + 0.34f),
            Color(0xFF152042).copy(alpha = tintAlpha + 0.28f),
            Color(0xFF211640).copy(alpha = tintAlpha + 0.32f)
        )
    )
    val specularRim = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFFFFFF).copy(alpha = (borderAlpha + 0.26f).coerceAtMost(0.9f)),
            Color(0xFF7CE8FF).copy(alpha = (borderAlpha + 0.08f).coerceAtMost(0.85f)),
            Color(0xFFC57CFF).copy(alpha = borderAlpha * 0.90f),
            Color(0xFFFFFFFF).copy(alpha = 0.16f)
        )
    )
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = palette.liquidPrimary.copy(alpha = 0.48f),
            spotColor = palette.liquidSecondary.copy(alpha = 0.36f)
        )
        .clip(shape)
        .background(glassFill)
        .drawWithContent {
            drawContent()
            // Subtle top-left caustic sheen crest for optical glass depth.
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color(0xFF8EEAFF).copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.42f
                )
            )
        }
        .border(width = 1.4.dp, brush = specularRim, shape = shape)
}

/**
 * Animated liquid-glass aurora backdrop tuned for the Liquid Glass theme.
 * Automatically freezes into a static ultra-low-battery gradient when [paused] is true
 * or when Android Power Saver mode is active.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    paused: Boolean = false
) {
    val context = LocalContext.current
    val powerSave = remember(context) {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }
    val shouldFreeze = paused || powerSave

    val phase: Float
    val drift: Float
    if (shouldFreeze) {
        phase = 0.35f
        drift = 0.45f
    } else {
        val transition = rememberInfiniteTransition(label = "liquid_backdrop")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 30000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "liquid_phase"
        )
        val d by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 22000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "liquid_drift"
        )
        phase = p
        drift = d
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = Color(0xFF060812))
        drawLiquidBlob(
            center = Offset(size.width * (0.18f + 0.14f * phase), size.height * (0.20f + 0.08f * drift)),
            radius = size.minDimension * 0.62f,
            color = Color(0xFF3B6CFF).copy(alpha = 0.46f),
            highlight = Color(0xFF7B5CFF).copy(alpha = 0.34f)
        )
        drawLiquidBlob(
            center = Offset(size.width * (0.86f - 0.16f * drift), size.height * (0.28f + 0.12f * phase)),
            radius = size.minDimension * 0.54f,
            color = Color(0xFF18D2D8).copy(alpha = 0.36f),
            highlight = Color(0xFF69FFE0).copy(alpha = 0.25f)
        )
        drawLiquidBlob(
            center = Offset(size.width * (0.54f + 0.18f * drift), size.height * (0.82f - 0.10f * phase)),
            radius = size.minDimension * 0.64f,
            color = Color(0xFFB14CFF).copy(alpha = 0.36f),
            highlight = Color(0xFFFF6BC8).copy(alpha = 0.24f)
        )
        drawLiquidBlob(
            center = Offset(size.width * (0.12f + 0.10f * phase), size.height * (0.88f - 0.08f * drift)),
            radius = size.minDimension * 0.46f,
            color = Color(0xFF2E8BFF).copy(alpha = 0.30f),
            highlight = Color(0xFF7CF7FF).copy(alpha = 0.20f)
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
