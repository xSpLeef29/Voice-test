package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class StudioAudioPlayer(private val scope: CoroutineScope) {
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val idleSpectrum = List(28) { 0.05f }
    private val _playbackSpectrum = MutableStateFlow(idleSpectrum)
    val playbackSpectrum: StateFlow<List<Float>> = _playbackSpectrum.asStateFlow()

    private val _isComparingOriginal = MutableStateFlow(false)
    val isComparingOriginal: StateFlow<Boolean> = _isComparingOriginal.asStateFlow()

    @Volatile
    private var originalSamples: ShortArray = ShortArray(0)

    @Volatile
    private var processedSamples: ShortArray = ShortArray(0)

    @Volatile
    private var currentSampleIndex: Int = 0

    private val spectrumBuffer = FloatArray(28) { 0.05f }
    private var lastUiUpdateMs: Long = 0L

    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun loadBuffers(original: ShortArray, processed: ShortArray = original) {
        stop()
        originalSamples = original
        processedSamples = if (processed.isNotEmpty()) processed else original
        currentSampleIndex = 0
        _positionMs.value = 0L
        _durationMs.value = WavCodec.durationMsForSamples(
            max(originalSamples.size, processedSamples.size),
            WavCodec.STUDIO_SAMPLE_RATE
        )
    }

    fun updateProcessedBufferInPlace(processed: ShortArray) {
        processedSamples = if (processed.isNotEmpty()) processed else originalSamples
        _durationMs.value = WavCodec.durationMsForSamples(
            max(originalSamples.size, processedSamples.size),
            WavCodec.STUDIO_SAMPLE_RATE
        )
    }

    fun setCompareOriginal(compareOriginal: Boolean) {
        _isComparingOriginal.value = compareOriginal
    }

    fun togglePlayPause() {
        if (_isPlaying.value) {
            pause()
        } else {
            play()
        }
    }

    fun play() {
        val activeLen = max(originalSamples.size, processedSamples.size)
        if (activeLen <= 0) return
        if (currentSampleIndex >= activeLen - 64) {
            currentSampleIndex = 0
            _positionMs.value = 0L
        }
        if (_isPlaying.value) return

        _isPlaying.value = true
        lastUiUpdateMs = 0L
        playJob?.cancel()
        playJob = scope.launch(Dispatchers.IO) {
            val minBuf = AudioTrack.getMinBufferSize(
                WavCodec.STUDIO_SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(WavCodec.STUDIO_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack = track
            track.play()

            val chunkFrames = 1024
            val byteBuf = ByteArray(chunkFrames * 2)
            val bb = ByteBuffer.wrap(byteBuf).order(ByteOrder.LITTLE_ENDIAN)

            try {
                while (isActive && _isPlaying.value) {
                    val buf = if (_isComparingOriginal.value) originalSamples else processedSamples
                    if (currentSampleIndex >= buf.size) {
                        currentSampleIndex = 0
                        _positionMs.value = 0L
                        _isPlaying.value = false
                        break
                    }

                    val count = min(chunkFrames, buf.size - currentSampleIndex)
                    bb.clear()
                    var sumSq = 0.0
                    for (i in 0 until count) {
                        val s = buf[currentSampleIndex + i]
                        bb.putShort(s)
                        val f = s / 32768.0
                        sumSq += f * f
                    }

                    val written = track.write(byteBuf, 0, count * 2)
                    if (written <= 0) break

                    currentSampleIndex += count
                    val now = SystemClock.uptimeMillis()
                    if (now - lastUiUpdateMs >= 36L) {
                        lastUiUpdateMs = now
                        updatePlaybackSpectrum(
                            buf,
                            currentSampleIndex - count,
                            count,
                            sqrt(sumSq / max(1, count)).toFloat()
                        )
                        _positionMs.value = WavCodec.durationMsForSamples(currentSampleIndex, WavCodec.STUDIO_SAMPLE_RATE)
                    }
                }
            } finally {
                runCatching { track.pause() }
                runCatching { track.flush() }
                runCatching { track.release() }
                audioTrack = null
                spectrumBuffer.fill(0.05f)
                _playbackSpectrum.value = idleSpectrum
            }
        }
    }

    fun pause() {
        _isPlaying.value = false
        playJob?.cancel()
        playJob = null
        spectrumBuffer.fill(0.05f)
        _playbackSpectrum.value = idleSpectrum
    }

    fun stop() {
        pause()
        currentSampleIndex = 0
        _positionMs.value = 0L
    }

    fun seekToFraction(fraction: Float) {
        val len = max(originalSamples.size, processedSamples.size)
        if (len <= 0) return
        currentSampleIndex = (fraction.coerceIn(0f, 1f) * len).toInt().coerceIn(0, len - 1)
        _positionMs.value = WavCodec.durationMsForSamples(currentSampleIndex, WavCodec.STUDIO_SAMPLE_RATE)
    }

    fun release() {
        stop()
    }

    private fun updatePlaybackSpectrum(buf: ShortArray, offset: Int, count: Int, rms: Float) {
        val bars = 28
        val step = max(1, count / bars)
        val outList = ArrayList<Float>(bars)
        for (b in 0 until bars) {
            val start = offset + b * step
            val end = min(offset + count, start + step)
            var peak = 0f
            for (i in start until end) {
                val a = abs(buf[i].toFloat()) / 32768f
                if (a > peak) peak = a
            }
            val valBar = (peak * 0.78f + rms * 0.52f).coerceIn(0.06f, 1f)
            val smoothed = spectrumBuffer[b] * 0.35f + valBar * 0.65f
            spectrumBuffer[b] = smoothed
            outList.add(smoothed)
        }
        _playbackSpectrum.value = outList
    }
}
