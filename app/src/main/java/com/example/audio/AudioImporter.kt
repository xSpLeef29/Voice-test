package com.example.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.roundToInt

data class ImportedAudioResult(
    val displayName: String,
    val wavFile: File,
    val durationMs: Long,
    val waveformPeaks: List<Float>
)

object AudioImporter {

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        destWavFile: File
    ): ImportedAudioResult = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
        val tempIn = File(context.cacheDir, "import_src_${System.currentTimeMillis()}")

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                tempIn.outputStream().use { output -> input.copyTo(output) }
            } ?: error("تعذر قراءة الملف المحدد")

            // Fast path if it's already a standard WAV file
            val wavTry = WavCodec.readWavMonoSamples(tempIn)
            val studioSamples = if (wavTry.isNotEmpty()) {
                wavTry
            } else {
                decodeWithMediaCodec(tempIn)
            }

            if (studioSamples.isEmpty()) {
                error("صيغة الصوت غير مدعومة أو الملف فارغ")
            }

            WavCodec.writeWavMono(destWavFile, studioSamples, WavCodec.STUDIO_SAMPLE_RATE)
            val peaks = WavCodec.computeWaveformPeaks(studioSamples)
            val durationMs = WavCodec.durationMsForSamples(studioSamples.size, WavCodec.STUDIO_SAMPLE_RATE)

            ImportedAudioResult(
                displayName = displayName.substringBeforeLast('.').ifBlank { displayName },
                wavFile = destWavFile,
                durationMs = durationMs,
                waveformPeaks = peaks
            )
        } finally {
            runCatching { if (tempIn.exists()) tempIn.delete() }
        }
    }

    internal fun decodeWithMediaCodec(sourceFile: File): ShortArray {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(sourceFile.absolutePath)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || trackFormat == null) return ShortArray(0)

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return ShortArray(0)

            var sampleRate = trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            val pcmBytes = ByteArrayOutputStream(256 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val timeoutUs = 10_000L

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)!!
                        if (bufferInfo.size > 0) {
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.position(bufferInfo.offset)
                            outBuf.get(chunk)
                            pcmBytes.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val raw = pcmBytes.toByteArray()
            if (raw.isEmpty()) return ShortArray(0)

            val safeChannels = max(1, channelCount)
            val mono = when (pcmEncoding) {
                AudioFormat.ENCODING_PCM_FLOAT -> {
                    val floatCount = raw.size / 4
                    val frameCount = floatCount / safeChannels
                    val fb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                    ShortArray(frameCount) { f ->
                        var sum = 0f
                        for (c in 0 until safeChannels) {
                            sum += fb.get(f * safeChannels + c)
                        }
                        ((sum / safeChannels).coerceIn(-1f, 1f) * 32767f).roundToInt().toShort()
                    }
                }
                else -> {
                    val shortCount = raw.size / 2
                    val frameCount = shortCount / safeChannels
                    val sb = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                    ShortArray(frameCount) { f ->
                        var sum = 0
                        for (c in 0 until safeChannels) {
                            sum += sb.get(f * safeChannels + c).toInt()
                        }
                        (sum / safeChannels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }
            }

            return if (sampleRate == WavCodec.STUDIO_SAMPLE_RATE) {
                mono
            } else {
                WavCodec.resampleLinear(mono, sampleRate, WavCodec.STUDIO_SAMPLE_RATE)
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        var name: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = cursor.getString(idx)
            }
        }
        return name?.takeIf { it.isNotBlank() } ?: "ملف_صوتي_${System.currentTimeMillis()}"
    }
}
