package com.mynotes.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mynotes.app.audio.PlayerUiState
import com.mynotes.app.audio.RecorderUiState
import com.mynotes.app.audio.RecordingPhase
import com.mynotes.app.data.model.NoteUtils
import com.mynotes.app.data.model.VoiceRecording
import com.mynotes.app.ui.theme.LocalAppPalette
import com.mynotes.app.ui.theme.appStrings

@Composable
fun LiveRecorderPanel(
    state: RecorderUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStopAndSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    val isPaused = state.phase == RecordingPhase.PAUSED
    val indicatorColor by animateColorAsState(
        targetValue = if (isPaused) Color(0xFFFFB74D) else palette.danger,
        label = "rec_indicator"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = palette.surface2,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                    Text(
                        text = if (isPaused) s.recordingPaused else s.recordingNow,
                        color = palette.ink,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
                Text(
                    text = NoteUtils.formatDuration(state.elapsedMs),
                    color = palette.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            // Live waveform visualization
            WaveformBars(
                amplitudes = if (state.amplitudes.isEmpty()) List(32) { 0.12f } else state.amplitudes,
                progress = 1f,
                activeColor = if (isPaused) palette.muted else palette.accent,
                inactiveColor = palette.line,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Rounded.Close, contentDescription = s.recCancel, tint = palette.danger)
                }
                FilledIconButton(
                    onClick = if (isPaused) onResume else onPause,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = palette.surface,
                        contentColor = palette.ink
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.Mic else Icons.Rounded.Pause,
                        contentDescription = if (isPaused) s.recResume else s.recPause
                    )
                }
                FilledIconButton(
                    onClick = onStopAndSave,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = palette.accent,
                        contentColor = Color(0xFF002022)
                    ),
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = s.recSave)
                }
            }
        }
    }
}

@Composable
fun VoiceRecordingCard(
    recording: VoiceRecording,
    playerState: PlayerUiState,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val s = appStrings()
    val isActive = playerState.activeRecordingId == recording.id
    val isPlaying = isActive && playerState.isPlaying
    val totalMs = if (isActive && playerState.durationMs > 0L) playerState.durationMs else recording.durationMs.coerceAtLeast(1L)
    val posMs = if (isActive) playerState.positionMs else 0L
    val progress = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = palette.surface.copy(alpha = 0.92f)
    ) {
        Column(
            modifier = Modifier
                .border(
                    1.dp,
                    if (isActive) palette.accent.copy(alpha = 0.65f) else palette.line,
                    RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledIconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = palette.accent,
                        contentColor = Color(0xFF002022)
                    )
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = recording.name.ifBlank { s.voiceBtn },
                            color = palette.ink,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (isActive && posMs > 0L) {
                            "${NoteUtils.formatDuration(posMs)} / ${NoteUtils.formatDuration(totalMs)}"
                        } else {
                            NoteUtils.formatDuration(recording.durationMs)
                        },
                        color = palette.muted,
                        fontSize = 12.sp
                    )
                }

                IconButton(onClick = onRename, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = s.recRename, tint = palette.muted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Delete, contentDescription = s.recDelete, tint = palette.danger, modifier = Modifier.size(18.dp))
                }
            }

            val bars = if (recording.waveform.isEmpty()) {
                List(34) { idx -> 0.25f + ((idx * 13) % 9) * 0.08f }
            } else {
                recording.waveform
            }
            WaveformBars(
                amplitudes = bars,
                progress = progress,
                activeColor = palette.accent,
                inactiveColor = palette.line,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(recording.id) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onSeek(frac)
                        }
                    }
            )
        }
    }
}

@Composable
fun WaveformBars(
    amplitudes: List<Float>,
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val count = amplitudes.size.coerceAtLeast(1)
        val gap = 3.dp.toPx()
        val totalGap = gap * (count - 1)
        val barWidth = ((size.width - totalGap) / count).coerceAtLeast(2.dp.toPx())
        val midY = size.height / 2f

        amplitudes.forEachIndexed { index, raw ->
            val amp = raw.coerceIn(0.1f, 1f)
            val barH = (size.height * amp).coerceAtLeast(4.dp.toPx())
            val x = index * (barWidth + gap)
            val barFrac = index.toFloat() / count.toFloat()
            drawRoundRect(
                color = if (barFrac <= progress) activeColor else inactiveColor,
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
