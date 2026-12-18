package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import com.example.model.RecordingPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class RecordedAudioResult(
    val wavFile: File,
    val durationMs: Long,
    val waveformPeaks: List<Float>
)

class StudioAudioRecorder(private val scope: CoroutineScope) {
    private val _phase = MutableStateFlow(RecordingPhase.IDLE)
    val phase: StateFlow<RecordingPhase> = _phase.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val idleSpectrum = List(28) { 0.06f }
    private val _liveSpectrum = MutableStateFlow(idleSpectrum)
    val liveSpectrum: StateFlow<List<Float>> = _liveSpectrum.asStateFlow()

    private val _liveAmplitude = MutableStateFlow(0f)
    val liveAmplitude: StateFlow<Float> = _liveAmplitude.asStateFlow()

    private var audioRecord: AudioRecord? = null
    private var captureJob: Job? = null
    private val capturedChunks = Collections.synchronizedList(mutableListOf<ShortArray>())
    private var totalSamples = 0L
    private val spectrumBuffer = FloatArray(28) { 0.06f }
    private var lastUiUpdateMs: Long = 0L

    @SuppressLint("MissingPermission")
    fun startRecording(): Boolean {
        stopInternal()
        capturedChunks.clear()
        totalSamples = 0L
        lastUiUpdateMs = 0L
        spectrumBuffer.fill(0.06f)
        _elapsedMs.value = 0L

        val minBuf = AudioRecord.getMinBufferSize(
            WavCodec.STUDIO_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                WavCodec.STUDIO_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            ).takeIf { it.state == AudioRecord.STATE_INITIALIZED }
                ?: AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    WavCodec.STUDIO_SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
        }.getOrNull()

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            return false
        }

        audioRecord = recorder
        recorder.startRecording()
        _phase.value = RecordingPhase.RECORDING

        captureJob = scope.launch(Dispatchers.IO) {
            val readBuf = ShortArray(2048)
            while (isActive) {
                if (_phase.value == RecordingPhase.RECORDING) {
                    val read = recorder.read(readBuf, 0, readBuf.size)
                    if (read > 0) {
                        val chunk = readBuf.copyOf(read)
                        capturedChunks.add(chunk)
                        totalSamples += read
                        val now = SystemClock.uptimeMillis()
                        if (now - lastUiUpdateMs >= 34L) {
                            lastUiUpdateMs = now
                            _elapsedMs.value = (totalSamples * 1000L) / WavCodec.STUDIO_SAMPLE_RATE
                            updateLiveAnalysis(chunk)
                        }
                    }
                } else {
                    if (_liveAmplitude.value != 0f) {
                        _liveAmplitude.value = 0f
                        spectrumBuffer.fill(0.05f)
                        _liveSpectrum.value = idleSpectrum
                    }
                    delay(45L)
                }
            }
        }
        return true
    }

    fun pauseRecording() {
        if (_phase.value == RecordingPhase.RECORDING) {
            _phase.value = RecordingPhase.PAUSED
            _liveAmplitude.value = 0f
            spectrumBuffer.fill(0.05f)
            _liveSpectrum.value = idleSpectrum
        }
    }

    fun resumeRecording() {
        if (_phase.value == RecordingPhase.PAUSED) {
            _phase.value = RecordingPhase.RECORDING
        }
    }

    suspend fun stopAndSave(destFile: File, applyNoiseReduction: Boolean): RecordedAudioResult? =
        withContext(Dispatchers.IO) {
            stopInternal()
            val snapshot: List<ShortArray>
            synchronized(capturedChunks) {
                snapshot = capturedChunks.toList()
                capturedChunks.clear()
            }
            val totalSize = snapshot.sumOf { it.size }
            if (totalSize <= 0) {
                _phase.value = RecordingPhase.IDLE
                return@withContext null
            }

            var merged = ShortArray(totalSize)
            var offset = 0
            for (chunk in snapshot) {
                chunk.copyInto(merged, offset)
                offset += chunk.size
            }

            if (applyNoiseReduction) {
                merged = AudioDspProcessor.applyNoiseReduction(merged, WavCodec.STUDIO_SAMPLE_RATE)
            }

            WavCodec.writeWavMono(destFile, merged, WavCodec.STUDIO_SAMPLE_RATE)
            val peaks = WavCodec.computeWaveformPeaks(merged)
            val durationMs = WavCodec.durationMsForSamples(merged.size, WavCodec.STUDIO_SAMPLE_RATE)
            _phase.value = RecordingPhase.COMPLETED
            _liveAmplitude.value = 0f
            spectrumBuffer.fill(0.06f)
            _liveSpectrum.value = idleSpectrum

            RecordedAudioResult(
                wavFile = destFile,
                durationMs = durationMs,
                waveformPeaks = peaks
            )
        }

    fun discard() {
        stopInternal()
        synchronized(capturedChunks) { capturedChunks.clear() }
        totalSamples = 0L
        _elapsedMs.value = 0L
        _liveAmplitude.value = 0f
        spectrumBuffer.fill(0.06f)
        _liveSpectrum.value = idleSpectrum
        _phase.value = RecordingPhase.IDLE
    }

    fun release() {
        discard()
    }

    private fun stopInternal() {
        captureJob?.cancel()
        captureJob = null
        audioRecord?.let { rec ->
            runCatching {
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
            }
            runCatching { rec.release() }
        }
        audioRecord = null
    }

    private fun updateLiveAnalysis(chunk: ShortArray) {
        if (chunk.isEmpty()) return
        var sumSq = 0.0
        var diffSum = 0.0
        var prevSample = chunk[0] / 32768.0
        val stepSample = 2
        var count = 0
        for (i in 0 until chunk.size step stepSample) {
            val f = chunk[i] / 32768.0
            sumSq += f * f
            diffSum += abs(f - prevSample)
            prevSample = f
            count++
        }
        val safeCount = max(1, count)
        val rms = sqrt(sumSq / safeCount).toFloat()
        val hfRatio = (diffSum / safeCount).toFloat()
        _liveAmplitude.value = (rms * 4.2f).coerceIn(0f, 1f)

        // Zero-trig 28-band vocal spectrum using local sub-window peak/energy + spectral tilt
        val bands = 28
        val windowStep = max(1, chunk.size / bands)
        val outList = ArrayList<Float>(bands)
        for (b in 0 until bands) {
            val start = b * windowStep
            val end = min(chunk.size, start + windowStep)
            var peak = 0f
            var prev = if (start > 0) chunk[start - 1] / 32768f else 0f
            var bandDeriv = 0f
            for (i in start until end) {
                val cur = chunk[i] / 32768f
                val a = abs(cur)
                if (a > peak) peak = a
                bandDeriv += abs(cur - prev)
                prev = cur
            }
            val centerFactor = 1f - abs((b / (bands - 1f)) - 0.38f) * 0.55f
            val tilt = (b / (bands - 1f)) * hfRatio * 3.8f
            val raw = (peak * 1.45f + rms * 1.15f + tilt) * centerFactor
            val target = max(0.06f, min(1f, raw))
            val smoothed = spectrumBuffer[b] * 0.32f + target * 0.68f
            spectrumBuffer[b] = smoothed
            outList.add(smoothed)
        }
        _liveSpectrum.value = outList
    }
}
