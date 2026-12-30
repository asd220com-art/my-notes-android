package com.mynotes.app.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import com.mynotes.app.data.model.VoiceRecording
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class RecordingPhase {
    IDLE,
    RECORDING,
    PAUSED
}

data class RecorderUiState(
    val phase: RecordingPhase = RecordingPhase.IDLE,
    val elapsedMs: Long = 0L,
    val amplitudes: List<Float> = emptyList(),
    val error: String? = null
)

data class PlayerUiState(
    val activeRecordingId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class VoiceAudioManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var recorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var recordTimerJob: Job? = null
    private var recordStartEpochMs: Long = 0L
    private var accumulatedMs: Long = 0L
    private val recordedSamples = mutableListOf<Float>()

    private var player: MediaPlayer? = null
    private var playerTimerJob: Job? = null

    private val _recorderState = MutableStateFlow(RecorderUiState())
    val recorderState: StateFlow<RecorderUiState> = _recorderState.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val audioDir: File
        get() = File(context.filesDir, "audio").apply { if (!exists()) mkdirs() }

    fun startRecording(): Boolean {
        stopPlayback()
        releaseRecorder()

        return try {
            val fileName = "rec_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a"
            val outputFile = File(audioDir, fileName)
            currentOutputFile = outputFile
            recordedSamples.clear()
            accumulatedMs = 0L

            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outputFile.absolutePath)
                prepare()
                start()
            }

            recorder = mediaRecorder
            recordStartEpochMs = System.currentTimeMillis()
            _recorderState.value = RecorderUiState(
                phase = RecordingPhase.RECORDING,
                elapsedMs = 0L,
                amplitudes = emptyList()
            )
            startRecordTicker()
            true
        } catch (e: Exception) {
            releaseRecorder()
            currentOutputFile?.delete()
            currentOutputFile = null
            _recorderState.value = RecorderUiState(
                phase = RecordingPhase.IDLE,
                error = e.localizedMessage ?: "Recording failed"
            )
            false
        }
    }

    fun pauseRecording() {
        val rec = recorder ?: return
        if (_recorderState.value.phase != RecordingPhase.RECORDING) return
        try {
            rec.pause()
            accumulatedMs += (System.currentTimeMillis() - recordStartEpochMs).coerceAtLeast(0L)
            recordTimerJob?.cancel()
            _recorderState.value = _recorderState.value.copy(
                phase = RecordingPhase.PAUSED,
                elapsedMs = accumulatedMs
            )
        } catch (e: Exception) {
            _recorderState.value = _recorderState.value.copy(error = e.localizedMessage)
        }
    }

    fun resumeRecording() {
        val rec = recorder ?: return
        if (_recorderState.value.phase != RecordingPhase.PAUSED) return
        try {
            rec.resume()
            recordStartEpochMs = System.currentTimeMillis()
            _recorderState.value = _recorderState.value.copy(
                phase = RecordingPhase.RECORDING,
                error = null
            )
            startRecordTicker()
        } catch (e: Exception) {
            _recorderState.value = _recorderState.value.copy(error = e.localizedMessage)
        }
    }

    fun stopAndSaveRecording(defaultName: String): VoiceRecording? {
        val rec = recorder ?: return null
        val file = currentOutputFile ?: return null
        val phase = _recorderState.value.phase
        val duration = if (phase == RecordingPhase.RECORDING) {
            accumulatedMs + (System.currentTimeMillis() - recordStartEpochMs).coerceAtLeast(0L)
        } else {
            accumulatedMs
        }

        recordTimerJob?.cancel()
        runCatching { rec.stop() }
        releaseRecorder()

        val finalWaveform = downsampleWaveform(recordedSamples, targetBars = 40)
        _recorderState.value = RecorderUiState(phase = RecordingPhase.IDLE)
        currentOutputFile = null

        return if (file.exists() && file.length() > 0L) {
            VoiceRecording(
                id = UUID.randomUUID().toString(),
                name = defaultName,
                filePath = file.absolutePath,
                durationMs = duration.coerceAtLeast(500L),
                createdAt = System.currentTimeMillis(),
                waveform = finalWaveform
            )
        } else {
            file.delete()
            null
        }
    }

    fun cancelRecording() {
        recordTimerJob?.cancel()
        releaseRecorder()
        currentOutputFile?.delete()
        currentOutputFile = null
        recordedSamples.clear()
        _recorderState.value = RecorderUiState(phase = RecordingPhase.IDLE)
    }

    private fun startRecordTicker() {
        recordTimerJob?.cancel()
        recordTimerJob = scope.launch {
            while (_recorderState.value.phase == RecordingPhase.RECORDING) {
                val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = (amp / 22000f).coerceIn(0.08f, 1.0f)
                recordedSamples.add(normalized)
                val elapsed = accumulatedMs + (System.currentTimeMillis() - recordStartEpochMs).coerceAtLeast(0L)
                _recorderState.value = _recorderState.value.copy(
                    elapsedMs = elapsed,
                    amplitudes = recordedSamples.takeLast(42)
                )
                delay(90L)
            }
        }
    }

    fun togglePlayback(recording: VoiceRecording) {
        val current = _playerState.value
        if (current.activeRecordingId == recording.id) {
            val mp = player
            if (mp != null) {
                if (mp.isPlaying) {
                    mp.pause()
                    playerTimerJob?.cancel()
                    _playerState.value = current.copy(isPlaying = false, positionMs = mp.currentPosition.toLong())
                } else {
                    mp.start()
                    _playerState.value = current.copy(isPlaying = true)
                    startPlayerTicker()
                }
                return
            }
        }
        startPlayback(recording)
    }

    private fun startPlayback(recording: VoiceRecording) {
        stopPlayback()
        val file = File(recording.filePath)
        if (!file.exists()) return

        try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    playerTimerJob?.cancel()
                    _playerState.value = PlayerUiState(
                        activeRecordingId = recording.id,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = it.duration.toLong()
                    )
                    it.seekTo(0)
                }
                start()
            }
            player = mp
            _playerState.value = PlayerUiState(
                activeRecordingId = recording.id,
                isPlaying = true,
                positionMs = 0L,
                durationMs = mp.duration.toLong().coerceAtLeast(recording.durationMs)
            )
            startPlayerTicker()
        } catch (_: Exception) {
            stopPlayback()
        }
    }

    fun seekTo(recordingId: String, progressFraction: Float) {
        val mp = player ?: return
        if (_playerState.value.activeRecordingId != recordingId) return
        val targetMs = (mp.duration * progressFraction.coerceIn(0f, 1f)).toInt()
        mp.seekTo(targetMs)
        _playerState.value = _playerState.value.copy(positionMs = targetMs.toLong())
    }

    fun stopPlayback() {
        playerTimerJob?.cancel()
        runCatching {
            player?.stop()
        }
        runCatching {
            player?.release()
        }
        player = null
        _playerState.value = PlayerUiState()
    }

    private fun startPlayerTicker() {
        playerTimerJob?.cancel()
        playerTimerJob = scope.launch {
            while (player?.isPlaying == true) {
                val mp = player ?: break
                _playerState.value = _playerState.value.copy(
                    positionMs = mp.currentPosition.toLong(),
                    durationMs = mp.duration.toLong().coerceAtLeast(1L)
                )
                delay(80L)
            }
        }
    }

    fun deleteRecordingFile(recording: VoiceRecording) {
        if (_playerState.value.activeRecordingId == recording.id) {
            stopPlayback()
        }
        runCatching {
            File(recording.filePath).delete()
        }
    }

    fun releaseAll() {
        cancelRecording()
        stopPlayback()
    }

    private fun releaseRecorder() {
        runCatching { recorder?.release() }
        recorder = null
    }

    private fun downsampleWaveform(samples: List<Float>, targetBars: Int): List<Float> {
        if (samples.isEmpty()) {
            return List(targetBars) { 0.2f + ((it * 17) % 10) * 0.05f }
        }
        if (samples.size <= targetBars) return samples
        val step = samples.size.toFloat() / targetBars
        return List(targetBars) { idx ->
            val start = (idx * step).toInt().coerceIn(0, samples.lastIndex)
            val end = ((idx + 1) * step).toInt().coerceIn(start + 1, samples.size)
            samples.subList(start, end).average().toFloat().coerceIn(0.1f, 1.0f)
        }
    }
}
