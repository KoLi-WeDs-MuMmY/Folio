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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.vlm.VlmEmbed
import com.example.ui.components.FluidVoiceWaveform
import com.example.ui.theme.AccentTerracottaPrimary
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumTheme

private fun formatAudioMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSec / 60L, totalSec % 60L)
}

/**
 * Persistent aesthetic inline voice card anchored directly on the canvas until explicitly deleted.
 * Features animated play/pause morph, breathing halo ring during playback, and silky 60 FPS waveform.
 */
@Composable
fun PersistentCanvasAudioCard(
    embed: VlmEmbed.AudioWaveform,
    isPlaying: Boolean,
    isSelected: Boolean,
    playbackPosMs: Long,
    scaleFactor: Float,
    onTogglePlay: () -> Unit,
    onMovePageDelta: (dxPage: Float, dyPage: Float) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VellumTheme.palette
    val pulse = rememberInfiniteTransition(label = "inline_audio_pulse_${embed.id}")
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

    Column(
        modifier = modifier
            .shadow(if (isPlaying) 14.dp else 8.dp, cardShape, ambientColor = accent.copy(alpha = 0.3f))
            .clip(cardShape)
            .background(bgBrush)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected || isPlaying) accent.copy(alpha = 0.72f) else palette.cardBorder,
                shape = cardShape
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("canvas_audio_card_${embed.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Drag grip to reposition anywhere on canvas
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pointerInput(embed.id, scaleFactor) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val sf = scaleFactor.coerceAtLeast(0.1f)
                            onMovePageDelta(drag.x / sf, drag.y / sf)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.DragIndicator, "Drag audio card", tint = palette.secondaryInk, modifier = Modifier.size(16.dp))
            }

            // Animated Play/Pause button with breathing halo when playing
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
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
                    Icon(Icons.Rounded.GraphicEq, null, tint = accent, modifier = Modifier.size(12.dp))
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

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_audio_card_${embed.id}")
            ) {
                Icon(Icons.Outlined.DeleteOutline, "Remove voice note", tint = AccentTerracottaPrimary, modifier = Modifier.size(16.dp))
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
                .padding(top = 4.dp, start = 6.dp, end = 6.dp)
                .height(26.dp)
        )
    }
}
