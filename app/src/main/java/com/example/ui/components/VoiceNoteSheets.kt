package com.example.ui.components

import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.library.model.DocumentUiModel
import com.example.ui.theme.EditorialSerifFamily
import com.example.ui.theme.LocalVellumPalette
import com.example.ui.theme.VellumMonoFamily
import com.example.ui.theme.VellumSansFamily
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private fun formatDurationSeconds(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return "%d:%02d".format(safe / 60, safe % 60)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRecorderBottomSheet(
    targetFolderName: String,
    onDismiss: () -> Unit,
    onSaveRecording: (title: String, durationSeconds: Int, tempFile: File) -> Unit
) {
    val palette = LocalVellumPalette.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val defaultTitle = remember {
        val stamp = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date())
        "Voice Note $stamp"
    }
    var title by remember { mutableStateOf(defaultTitle) }
    var isRecording by remember { mutableStateOf(false) }
    var hasRecorded by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var liveAmplitude by remember { mutableFloatStateOf(0.10f) }
    val amplitudeBars = remember { mutableStateListOf<Float>().apply { repeat(36) { add(0.10f) } } }

    var recorderRef by remember { mutableStateOf<MediaRecorder?>(null) }
    val tempAudioFile = remember {
        File(context.cacheDir, "voice_draft_${System.currentTimeMillis()}.m4a")
    }

    fun releaseRecorderSafely(discardFile: Boolean) {
        recorderRef?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.reset() }
            runCatching { rec.release() }
        }
        recorderRef = null
        if (discardFile && tempAudioFile.exists()) {
            tempAudioFile.delete()
        }
    }

    fun startRecording() {
        errorMessage = null
        runCatching {
            if (tempAudioFile.exists()) tempAudioFile.delete()
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioSamplingRate(44100)
            recorder.setAudioEncodingBitRate(128000)
            recorder.setOutputFile(tempAudioFile.absolutePath)
            recorder.prepare()
            recorder.start()
            recorderRef = recorder
            isRecording = true
            hasRecorded = false
            elapsedSeconds = 0
            liveAmplitude = 0.12f
            amplitudeBars.clear()
            repeat(36) { amplitudeBars.add(0.10f) }
        }.onFailure { err ->
            releaseRecorderSafely(discardFile = true)
            isRecording = false
            errorMessage = err.localizedMessage ?: "Microphone unavailable on this device."
        }
    }

    fun stopRecording() {
        val active = recorderRef ?: return
        val stoppedOk = runCatching {
            active.stop()
            true
        }.getOrDefault(false)
        runCatching { active.reset() }
        runCatching { active.release() }
        recorderRef = null
        isRecording = false
        if (stoppedOk && tempAudioFile.exists() && tempAudioFile.length() > 0L) {
            hasRecorded = true
        } else {
            errorMessage = "Recording was too short. Please try again."
        }
    }

    LaunchedEffect(Unit) {
        startRecording()
    }

    LaunchedEffect(isRecording) {
        var elapsedMs = 0L
        var smoothed = 0.12f
        var pushCounter = 0
        while (isRecording) {
            delay(33L)
            elapsedMs += 33L
            val nextSec = (elapsedMs / 1000L).toInt()
            if (nextSec != elapsedSeconds) {
                elapsedSeconds = nextSec
            }
            val rawAmp = runCatching { recorderRef?.maxAmplitude ?: 0 }.getOrDefault(0)
            val target = (rawAmp / 16_000f).coerceIn(0.10f, 1f)
            smoothed = smoothed * 0.58f + target * 0.42f
            liveAmplitude = smoothed
            pushCounter++
            if (pushCounter >= 2) {
                pushCounter = 0
                if (amplitudeBars.size >= 36) amplitudeBars.removeAt(0)
                amplitudeBars.add(smoothed)
            }
        }
        liveAmplitude = 0.10f
    }

    DisposableEffect(Unit) {
        onDispose {
            releaseRecorderSafely(discardFile = !hasRecorded)
        }
    }

    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    ModalBottomSheet(
        onDismissRequest = {
            releaseRecorderSafely(discardFile = true)
            onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.bottomSheetSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.25.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, palette.specularTop, Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.cardBorder)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val recPulseTransition = rememberInfiniteTransition(label = "rec_icon_pulse")
                val haloScale by recPulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.24f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "rec_halo_scale"
                )
                val haloAlpha by recPulseTransition.animateFloat(
                    initialValue = 0.34f,
                    targetValue = 0.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "rec_halo_alpha"
                )
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRecording) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .graphicsLayer {
                                    scaleX = haloScale
                                    scaleY = haloScale
                                    alpha = haloAlpha
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.errorRed)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isRecording) palette.errorRed.copy(alpha = 0.16f)
                                else accent.copy(alpha = 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (isRecording) palette.errorRed else accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRecording) "Recording Voice Note" else "Save Voice Note",
                        fontFamily = EditorialSerifFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 22.sp,
                        color = onSurface
                    )
                    Text(
                        text = "Saving to $targetFolderName",
                        fontFamily = VellumSansFamily,
                        fontSize = 12.sp,
                        color = palette.secondaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        releaseRecorderSafely(discardFile = true)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("voice_recorder_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel recording",
                        tint = palette.secondaryInk
                    )
                }
            }

            // Title input well
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.recessedWell)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = onSurface,
                        fontFamily = VellumSansFamily
                    ),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_note_title_input")
                )
            }

            // Live waveform well
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.recessedWell)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = formatDurationSeconds(elapsedSeconds),
                    fontFamily = VellumMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    color = if (isRecording) palette.errorRed else onSurface
                )

                val barColor = if (isRecording) palette.errorRed else accent
                val secondaryWaveColor = if (isRecording) {
                    palette.errorRed.copy(alpha = 0.48f)
                } else {
                    accent.copy(alpha = 0.45f)
                }
                FluidVoiceWaveform(
                    peaks = amplitudeBars,
                    liveAmplitude = if (isRecording) liveAmplitude else 0.14f,
                    isLive = isRecording,
                    progressFraction = if (hasRecorded) 1f else 0f,
                    activeColor = barColor,
                    secondaryColor = secondaryWaveColor,
                    inactiveColor = palette.cardBorder,
                    barCount = 36,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                )

                Text(
                    text = when {
                        errorMessage != null -> errorMessage ?: ""
                        isRecording -> "Tap Stop when you finish speaking"
                        hasRecorded -> "Ready to save to your library"
                        else -> "Tap Record to begin"
                    },
                    fontFamily = VellumSansFamily,
                    fontSize = 12.sp,
                    color = if (errorMessage != null) palette.errorRed else palette.secondaryInk
                )
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRecording) {
                    OutlinedButton(
                        onClick = {
                            releaseRecorderSafely(discardFile = true)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("voice_recorder_cancel_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Discard", fontFamily = VellumSansFamily)
                    }
                    Button(
                        onClick = { stopRecording() },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("voice_recorder_stop_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.errorRed,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stop", fontFamily = VellumSansFamily, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { startRecording() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("voice_recorder_rerecord_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Re-record", fontFamily = VellumSansFamily)
                    }
                    Button(
                        onClick = {
                            if (hasRecorded && tempAudioFile.exists()) {
                                val finalTitle = title.trim().ifEmpty { defaultTitle }
                                val finalDuration = elapsedSeconds.coerceAtLeast(1)
                                hasRecorded = true
                                onSaveRecording(finalTitle, finalDuration, tempAudioFile)
                            }
                        },
                        enabled = hasRecorded && tempAudioFile.exists(),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("voice_recorder_save_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = Color(0xFFF5F5F7)
                        )
                    ) {
                        Text("Save Note", fontFamily = VellumSansFamily, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicePlayerBottomSheet(
    document: DocumentUiModel,
    audioFile: File,
    onDismiss: () -> Unit,
    onMoveToTrash: () -> Unit,
    onRename: (String) -> Unit = {}
) {
    val palette = LocalVellumPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var isRenaming by remember(document.id) { mutableStateOf(false) }
    var titleDraft by remember(document.id) { mutableStateOf(document.title) }

    DisposableEffect(audioFile.absolutePath) {
        val player = if (audioFile.exists() && audioFile.length() > 0L) {
            runCatching {
                MediaPlayer().apply {
                    setDataSource(audioFile.absolutePath)
                    prepare()
                    durationMs = duration.coerceAtLeast(0)
                    setOnCompletionListener {
                        isPlaying = false
                        positionMs = 0
                        runCatching { seekTo(0) }
                    }
                }
            }.onFailure {
                playbackError = "Unable to decode this audio file."
            }.getOrNull()
        } else {
            playbackError = "Audio file not found on device."
            null
        }
        mediaPlayer = player

        onDispose {
            player?.let { p ->
                runCatching { if (p.isPlaying) p.stop() }
                runCatching { p.release() }
            }
            mediaPlayer = null
        }
    }

    LaunchedEffect(isPlaying, mediaPlayer) {
        while (isPlaying) {
            val p = mediaPlayer
            if (p != null) {
                positionMs = runCatching { p.currentPosition }.getOrDefault(positionMs)
            }
            delay(40L)
        }
    }

    var sliderValue by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(positionMs, durationMs) {
        sliderValue = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    }

    val progressAnimated by animateFloatAsState(
        targetValue = sliderValue,
        animationSpec = tween(durationMillis = 60),
        label = "voice_progress"
    )
    val playbackPeaks = remember(document.id) {
        val seed = document.id.hashCode()
        List(36) { idx ->
            val t = idx / 35f
            val h1 = sin(t * PI * 4.0 + (seed and 7)).toFloat() * 0.5f + 0.5f
            val h2 = sin(t * PI * 9.0 + ((seed shr 3) and 7)).toFloat() * 0.5f + 0.5f
            (0.22f + 0.68f * (h1 * 0.62f + h2 * 0.38f)).coerceIn(0.18f, 0.96f)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.bottomSheetSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.25.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, palette.specularTop, Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.cardBorder)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (isRenaming) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BasicTextField(
                                value = titleDraft,
                                onValueChange = { titleDraft = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = EditorialSerifFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    color = onSurface
                                ),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.recessedWell)
                                    .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("voice_player_rename_input")
                            )
                            IconButton(
                                onClick = {
                                    val clean = titleDraft.trim()
                                    if (clean.isNotEmpty() && clean != document.title) {
                                        onRename(clean)
                                    }
                                    isRenaming = false
                                },
                                modifier = Modifier.testTag("voice_player_rename_save_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Save name",
                                    tint = accent
                                )
                            }
                        }
                    } else {
                        Text(
                            text = titleDraft.ifBlank { document.title },
                            fontFamily = EditorialSerifFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "Voice note · ${document.lastModifiedFormatted}",
                        fontFamily = VellumMonoFamily,
                        fontSize = 11.sp,
                        color = palette.secondaryInk
                    )
                }
                if (!isRenaming) {
                    IconButton(
                        onClick = { isRenaming = true },
                        modifier = Modifier.testTag("voice_player_rename_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename voice note",
                            tint = palette.secondaryInk
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("voice_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close player",
                        tint = palette.secondaryInk
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.recessedWell)
                    .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (playbackError != null) {
                    Text(
                        text = playbackError ?: "",
                        fontFamily = VellumSansFamily,
                        fontSize = 13.sp,
                        color = palette.errorRed
                    )
                } else {
                    FluidVoiceWaveform(
                        peaks = playbackPeaks,
                        liveAmplitude = if (isPlaying) 0.72f else 0.25f,
                        isLive = isPlaying,
                        progressFraction = progressAnimated,
                        activeColor = accent,
                        secondaryColor = accent.copy(alpha = 0.42f),
                        inactiveColor = palette.cardBorder,
                        barCount = 36,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )
                    Slider(
                        value = progressAnimated,
                        onValueChange = { fraction ->
                            val p = mediaPlayer ?: return@Slider
                            val targetMs = (fraction * durationMs).toInt()
                            positionMs = targetMs
                            runCatching { p.seekTo(targetMs) }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = palette.cardBorder
                        ),
                        modifier = Modifier.testTag("voice_player_scrubber")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDurationSeconds(positionMs / 1000),
                            fontFamily = VellumMonoFamily,
                            fontSize = 11.sp,
                            color = palette.secondaryInk
                        )
                        Text(
                            text = formatDurationSeconds(durationMs / 1000),
                            fontFamily = VellumMonoFamily,
                            fontSize = 11.sp,
                            color = palette.secondaryInk
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onMoveToTrash,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("voice_player_trash_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = palette.errorRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Trash", color = palette.errorRed, fontFamily = VellumSansFamily)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent)
                        .clickable(enabled = mediaPlayer != null) {
                            val p = mediaPlayer ?: return@clickable
                            if (isPlaying) {
                                runCatching { p.pause() }
                                isPlaying = false
                            } else {
                                runCatching { p.start() }
                                isPlaying = true
                            }
                        }
                        .testTag("voice_player_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color(0xFFF5F5F7),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isPlaying) "Pause" else "Play Recording",
                            color = Color(0xFFF5F5F7),
                            fontFamily = VellumSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
