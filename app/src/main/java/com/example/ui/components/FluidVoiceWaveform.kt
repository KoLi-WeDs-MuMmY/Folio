package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.sin

/**
 * Silky 60 FPS mirrored voice waveform visualizer with spring-smoothed amplitude envelope
 * and harmonic traveling wave motion (zero choppy frame-jumping).
 */
@Composable
fun FluidVoiceWaveform(
    peaks: List<Float>,
    liveAmplitude: Float,
    isLive: Boolean,
    progressFraction: Float,
    activeColor: Color,
    secondaryColor: Color = activeColor.copy(alpha = 0.45f),
    inactiveColor: Color = Color.Gray.copy(alpha = 0.32f),
    barCount: Int = 32,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "fluid_voice_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fluid_wave_phase"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fluid_wave_glow"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = liveAmplitude.coerceIn(0.08f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "smooth_live_amp"
    )

    Canvas(modifier = modifier) {
        if (barCount <= 0) return@Canvas
        val slot = size.width / barCount
        val barW = (slot * 0.56f).coerceIn(2f, 8f)
        val centerY = size.height / 2f
        val maxH = size.height * 0.92f

        for (i in 0 until barCount) {
            val normPos = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            // Soft bell window so edges taper gracefully like studio audio meters
            val window = 0.25f + 0.75f * sin(normPos * PI).toFloat()

            val targetAmp = if (isLive) {
                val idx = if (peaks.isEmpty()) 0 else (normPos * peaks.lastIndex).toInt().coerceIn(0, peaks.lastIndex)
                val peak = peaks.getOrNull(idx) ?: smoothAmp
                val wave1 = sin(phase * 1.0f + normPos * 7.5f) * 0.5f + 0.5f
                val wave2 = sin(phase * 1.6f - normPos * 11f) * 0.5f + 0.5f
                val blended = (smoothAmp * 0.55f + peak * 0.45f) * (0.45f + 0.55f * (wave1 * 0.65f + wave2 * 0.35f))
                (blended * window).coerceIn(0.10f, 1f)
            } else {
                val idx = if (peaks.isEmpty()) 0 else (normPos * peaks.lastIndex).toInt().coerceIn(0, peaks.lastIndex)
                ((peaks.getOrNull(idx) ?: 0.16f) * (0.55f + 0.45f * window)).coerceIn(0.12f, 1f)
            }

            val barH = (maxH * targetAmp).coerceAtLeast(barW * 1.15f)
            val x = i * slot + (slot - barW) / 2f
            val y = centerY - barH / 2f
            val lit = isLive || normPos <= progressFraction

            if (lit && isLive) {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            activeColor.copy(alpha = 0.95f),
                            secondaryColor.copy(alpha = 0.75f * glowPulse + 0.2f),
                            activeColor.copy(alpha = 0.95f)
                        )
                    ),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            } else {
                drawRoundRect(
                    color = if (lit) activeColor else inactiveColor,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
    }
}
