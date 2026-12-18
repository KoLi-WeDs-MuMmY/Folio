package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LaunchWordmarkFamily
import com.example.ui.theme.VellumTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Full-screen Freenotes-inspired borderless launch animation:
 * 1. Draws the Vellum V-folio stroke & sage ribbon flourish directly on open canvas (zero borders).
 * 2. Glides and scales the emblem into the editorial Fraunces "Vellum" wordmark.
 * 3. Plays a synthesized offline sound effect (soft editorial chime & stroke draw).
 * 4. Fades out smoothly once the minimum beat completes AND WebView signals ready (max 3.0s).
 */
@Composable
fun VellumLaunchOverlay(
    isVisible: Boolean,
    isWebReady: Boolean,
    soundEnabled: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val context = LocalContext.current

    val strokeProgress = remember { Animatable(0f) }
    val ribbonProgress = remember { Animatable(0f) }
    val lockupMorph = remember { Animatable(0f) }
    val wordmarkProgress = remember { Animatable(0f) }
    val haloAlpha = remember { Animatable(0f) }

    var minBeatCompleted by remember { mutableStateOf(false) }
    var safetyTimeoutHit by remember { mutableStateOf(false) }
    var activeTrack by remember { mutableStateOf<AudioTrack?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                activeTrack?.stop()
                activeTrack?.release()
            }
            activeTrack = null
        }
    }

    LaunchedEffect(Unit) {
        // Synthesize and play editorial nib draw + harmonic chime on first frame
        if (soundEnabled && isDeviceRingerAudible(context)) {
            launch(Dispatchers.Default) {
                val track = createAndPlayEditorialLaunchSound()
                if (track != null) {
                    activeTrack = track
                }
            }
        }

        // Phase 1: Soft glow + borderless V-folio nib stroke reveal (0..560ms)
        launch {
            haloAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        strokeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 560,
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            )
        )

        // Phase 2: Sage bookmark ribbon accent stroke (360..760ms)
        launch {
            ribbonProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 360,
                    easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
                )
            )
        }

        delay(100)

        // Phase 3: Morph emblem left into the Fraunces "Vellum" wordmark (660..1360ms)
        launch {
            lockupMorph.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 560,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        }
        delay(80)
        wordmarkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 580,
                easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
            )
        )

        delay(260)
        minBeatCompleted = true
    }

    LaunchedEffect(Unit) {
        delay(3000)
        safetyTimeoutHit = true
    }

    LaunchedEffect(minBeatCompleted, isWebReady, safetyTimeoutHit) {
        if (isVisible && ((minBeatCompleted && isWebReady) || safetyTimeoutHit)) {
            onFinished()
        }
    }

    val appName = stringResource(R.string.app_name)
    val brandDesc = stringResource(R.string.cd_brand_logo)

    AnimatedVisibility(
        visible = isVisible,
        exit = fadeOut(animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)),
        modifier = modifier
            .fillMaxSize()
            .testTag("vellum_launch_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.rootBackdrop),
            contentAlignment = Alignment.Center
        ) {
            // Very soft borderless ambient aura behind mark (different intensity for AMOLED vs Light)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = haloAlpha.value }
            ) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val radius = size.minDimension * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = if (palette.isDark) {
                            listOf(
                                palette.sageActive.copy(alpha = 0.14f),
                                palette.sageAccent.copy(alpha = 0.04f),
                                Color.Transparent
                            )
                        } else {
                            listOf(
                                palette.sageAccent.copy(alpha = 0.10f),
                                Color.White.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        },
                        center = center,
                        radius = radius
                    ),
                    center = center,
                    radius = radius
                )
            }

            // Borderless emblem morphing cleanly into Fraunces "Vellum" wordmark
            val morph = lockupMorph.value
            val wordmarkAlpha = wordmarkProgress.value

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer {
                    // Gently recenter the mark while solo, then settle horizontally as wordmark arrives
                    translationX = (1f - morph) * 62.dp.toPx()
                }
            ) {
                val markSize = 68.dp
                val markScale = 1.24f - (0.34f * morph)

                Canvas(
                    modifier = Modifier
                        .size(markSize)
                        .graphicsLayer {
                            scaleX = markScale
                            scaleY = markScale
                        }
                        .semantics { contentDescription = brandDesc }
                ) {
                    val w = size.width
                    val h = size.height

                    // Delicate sage bookmark ribbon stroke (no surrounding box!)
                    val ribbonPath = Path().apply {
                        moveTo(w * 0.61f, h * 0.16f)
                        lineTo(w * 0.61f, h * 0.44f)
                        lineTo(w * 0.70f, h * 0.36f)
                        lineTo(w * 0.79f, h * 0.44f)
                        lineTo(w * 0.79f, h * 0.16f)
                    }
                    val ribbonMeasure = PathMeasure().apply { setPath(ribbonPath, false) }
                    val ribbonSegment = Path()
                    ribbonMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = ribbonMeasure.length * ribbonProgress.value,
                        destination = ribbonSegment,
                        startWithMoveTo = true
                    )
                    if (ribbonProgress.value > 0.01f) {
                        drawPath(
                            path = ribbonSegment,
                            color = palette.sageActive,
                            style = Stroke(
                                width = w * 0.068f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Primary calligraphic V-folio stroke (borderless, no card/outline)
                    val vPath = Path().apply {
                        moveTo(w * 0.18f, h * 0.24f)
                        quadraticTo(w * 0.35f, h * 0.56f, w * 0.50f, h * 0.80f)
                        quadraticTo(w * 0.63f, h * 0.58f, w * 0.76f, h * 0.28f)
                    }
                    val vMeasure = PathMeasure().apply { setPath(vPath, false) }
                    val vSegment = Path()
                    vMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = vMeasure.length * strokeProgress.value,
                        destination = vSegment,
                        startWithMoveTo = true
                    )
                    drawPath(
                        path = vSegment,
                        color = palette.primaryInk,
                        style = Stroke(
                            width = w * 0.105f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Fraunces editorial wordmark reveal
                Row(
                    modifier = Modifier.graphicsLayer {
                        alpha = wordmarkAlpha
                        translationX = (1f - morph) * (-18).dp.toPx()
                    }
                ) {
                    appName.forEachIndexed { idx, ch ->
                        val startFrac = (idx * 0.09f).coerceAtMost(0.6f)
                        val localT = ((wordmarkProgress.value - startFrac) / (1f - startFrac)).coerceIn(0f, 1f)
                        val easedT = 1f - (1f - localT) * (1f - localT)
                        Text(
                            text = ch.toString(),
                            fontFamily = LaunchWordmarkFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 40.sp,
                            letterSpacing = (-0.5).sp,
                            color = palette.primaryInk,
                            modifier = Modifier
                                .offset(y = (8f * (1f - easedT)).dp)
                                .graphicsLayer { alpha = easedT }
                        )
                    }
                }
            }
        }
    }
}

private fun isDeviceRingerAudible(context: Context): Boolean {
    return runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am == null || am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }.getOrDefault(false)
}

/**
 * Synthesizes an offline 16-bit mono PCM sound matching the user's choice:
 * - Soft nib/paper stroke draw sweep (0..460ms)
 * - Warm editorial two-note harmonic chime (E5 + B5, 430..1450ms)
 */
private suspend fun createAndPlayEditorialLaunchSound(): AudioTrack? = withContext(Dispatchers.Default) {
    runCatching {
        val sampleRate = 44100
        val durationSec = 1.48
        val numSamples = (sampleRate * durationSec).toInt()
        val samples = ShortArray(numSamples)

        var lpState = 0.0
        val rng = Random(42)
        val e5 = 659.25
        val b5 = 987.77

        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            var mix = 0.0

            // 1. Velvet stroke draw sweep (0.02s .. 0.50s)
            if (t in 0.02..0.50) {
                val u = (t - 0.02) / 0.48
                val env = sin(PI * u) * sin(PI * u)
                val white = rng.nextDouble(-1.0, 1.0)
                // Gentle dynamic low-pass sweep mimicking nib gliding on archival paper
                val cutoff = 0.055 + 0.08 * sin(PI * u)
                lpState += cutoff * (white - lpState)
                mix += lpState * env * 0.24
            }

            // 2. Soft editorial chime: E5 bloom (0.42s .. 1.45s)
            if (t >= 0.42) {
                val dt = t - 0.42
                val attack = (dt / 0.028).coerceAtMost(1.0)
                val decay = exp(-dt * 3.1)
                val fundamental = sin(2.0 * PI * e5 * dt)
                val overtone = sin(2.0 * PI * (e5 * 2.0) * dt) * 0.16 * exp(-dt * 5.0)
                mix += (fundamental + overtone) * attack * decay * 0.26
            }

            // 3. Harmonic fifth: B5 shimmer (0.58s .. 1.48s)
            if (t >= 0.58) {
                val dt = t - 0.58
                val attack = (dt / 0.032).coerceAtMost(1.0)
                val decay = exp(-dt * 2.7)
                val fundamental = sin(2.0 * PI * b5 * dt)
                val overtone = sin(2.0 * PI * (b5 * 2.0) * dt) * 0.12 * exp(-dt * 5.5)
                mix += (fundamental + overtone) * attack * decay * 0.18
            }

            val clamped = mix.coerceIn(-0.92, 0.92)
            samples[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val audioFormat = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val bufferBytes = samples.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(audioAttrs)
            .setAudioFormat(audioFormat)
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(samples, 0, samples.size)
        track.setVolume(0.72f)
        track.play()
        track
    }.getOrNull()
}
