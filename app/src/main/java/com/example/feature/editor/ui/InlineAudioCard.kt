package com.example.feature.editor.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.vlm.VlmEmbed
import com.example.ui.components.FluidVoiceWaveform
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

private fun formatAudioMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

/**
 * Clean persistent inline voice card anchored directly on canvas:
 * - Zero always-visible Edit/Delete chrome.
 * - Tap directly plays or pauses audio.
 * - Long-press or Lasso selects it to reveal contextual actions + diagonal corner resize handle!
 * - Zero idle animation loops when paused (battery efficiency).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PersistentCanvasAudioCard(
    embed: VlmEmbed.AudioWaveform,
    isPlaying: Boolean,
    isSelected: Boolean,
    playbackPosMs: Long,
    onTogglePlay: () -> Unit,
    onLongPressSelect: () -> Unit,
    onResizeDelta: ((Float) -> Unit)? = null,
    onResizeEnded: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val cardShape = RoundedCornerShape(18.dp)
    val accent = if (isPlaying) Color(0xFF34D399) else palette.sageActive
    val progress = if (embed.durationMs > 0L) (playbackPosMs.toFloat() / embed.durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val bgBrush = if (palette.isDark) {
        Brush.linearGradient(
            listOf(Color(0xFF1A222B).copy(alpha = 0.94f), Color(0xFF10151C).copy(alpha = 0.96f))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFFFDFEFF).copy(alpha = 0.94f), Color(0xFFEEF4F1).copy(alpha = 0.95f))
        )
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(if (isPlaying || isSelected) 12.dp else 6.dp, cardShape, ambientColor = accent.copy(alpha = 0.28f))
                .clip(cardShape)
                .background(bgBrush)
                .border(
                    width = if (isSelected) 2.2.dp else 1.dp,
                    color = if (isSelected || isPlaying) accent.copy(alpha = 0.78f) else palette.cardBorder,
                    shape = cardShape
                )
                .combinedClickable(
                    onClick = onTogglePlay,
                    onLongClick = onLongPressSelect
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("canvas_audio_card_${embed.id}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier.size(34.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isPlaying) {
                        ActiveAudioHalo(accent = accent)
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                            label = "audio_play_pause_morph"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause audio" else "Play audio",
                                tint = Color(0xFF0A1410),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = accent, modifier = Modifier.size(13.dp))
                        Text(
                            text = embed.title,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = if (isPlaying) "${formatAudioMs(playbackPosMs)} / ${formatAudioMs(embed.durationMs)}"
                        else formatAudioMs(embed.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = VellumMonoFamily, fontSize = 10.sp),
                        color = if (isPlaying) accent else palette.secondaryInk
                    )
                }
            }

            FluidVoiceWaveform(
                peaks = embed.waveformPeaks.ifEmpty { listOf(0.25f, 0.5f, 0.35f, 0.72f, 0.45f, 0.6f, 0.3f) },
                liveAmplitude = if (isPlaying) 0.78f else 0.2f,
                isLive = isPlaying,
                progressFraction = progress,
                activeColor = accent,
                secondaryColor = accent.copy(alpha = 0.45f),
                inactiveColor = palette.cardBorder.copy(alpha = 0.7f),
                barCount = 30,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .height(24.dp)
            )
        }

        // Diagonal resize corner grip shown ONLY when selected (and also resizable via Lasso!)
        if (isSelected && onResizeDelta != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .pointerInput(embed.id) {
                        detectDragGestures(
                            onDragEnd = { onResizeEnded?.invoke() },
                            onDragCancel = { onResizeEnded?.invoke() }
                        ) { change, drag ->
                            change.consume()
                            onResizeDelta(drag.x)
                        }
                    }
                    .testTag("audio_resize_handle_${embed.id}"),
                contentAlignment = Alignment.BottomEnd
            ) {
                Canvas(
                    modifier = Modifier
                        .padding(5.dp)
                        .size(10.dp)
                ) {
                    drawLine(accent, Offset(0f, size.height), Offset(size.width, 0f), 2.4f, StrokeCap.Round)
                    drawLine(accent, Offset(size.width * 0.48f, size.height), Offset(size.width, size.height * 0.48f), 2.4f, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun ActiveAudioHalo(accent: Color) {
    val pulse = rememberInfiniteTransition(label = "inline_audio_pulse")
    val haloScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "audio_halo_scale"
    )
    val haloAlpha by pulse.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "audio_halo_alpha"
    )
    Box(
        modifier = Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = haloScale
                scaleY = haloScale
                alpha = haloAlpha
            }
            .clip(CircleShape)
            .background(accent)
    )
}
