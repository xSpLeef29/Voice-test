package com.example.audio

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object WavCodec {
    const val STUDIO_SAMPLE_RATE = 44100

    fun writeWavMono(file: File, samples: ShortArray, sampleRate: Int = STUDIO_SAMPLE_RATE) {
        file.parentFile?.mkdirs()
        val dataSize = samples.size * 2
        val totalSize = 36 + dataSize
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        BufferedOutputStream(FileOutputStream(file), 32768).use { out ->
            out.write(header)
            val byteBuffer = ByteArray(samples.size * 2)
            for (i in samples.indices) {
                val s = samples[i].toInt()
                byteBuffer[i * 2] = (s and 0xFF).toByte()
                byteBuffer[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
            }
            out.write(byteBuffer)
        }
    }

    fun readWavMonoSamples(file: File): ShortArray {
        if (!file.exists() || file.length() < 44L) return ShortArray(0)
        val bytes = FileInputStream(file).use { it.readBytes() }
        return readWavMonoSamplesFromBytes(bytes)
    }

    fun readWavMonoSamplesFromBytes(bytes: ByteArray): ShortArray {
        if (bytes.size < 44) return ShortArray(0)

        val riff = String(bytes, 0, 4, Charsets.US_ASCII)
        val wave = String(bytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return ShortArray(0)

        var channels = 1
        var sampleRate = STUDIO_SAMPLE_RATE
        var bitsPerSample = 16
        var dataOffset = -1
        var dataLength = 0

        var pos = 12
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = bb.getInt(pos + 4)
            val payloadStart = pos + 8
            if (chunkId == "fmt " && payloadStart + 16 <= bytes.size) {
                channels = max(1, bb.getShort(payloadStart + 2).toInt())
                sampleRate = max(8000, bb.getInt(payloadStart + 4))
                bitsPerSample = max(8, bb.getShort(payloadStart + 14).toInt())
            } else if (chunkId == "data") {
                dataOffset = payloadStart
                dataLength = min(max(0, chunkSize), bytes.size - payloadStart)
                break
            }
            val safeSize = max(0, chunkSize)
            pos = payloadStart + safeSize + (safeSize and 1)
        }

        if (dataOffset < 0 || dataLength <= 0) return ShortArray(0)

        val bytesPerSample = max(1, bitsPerSample / 8)
        val frameSize = bytesPerSample * channels
        val frameCount = dataLength / frameSize
        if (frameCount <= 0) return ShortArray(0)

        val mono = ShortArray(frameCount)
        for (f in 0 until frameCount) {
            val framePos = dataOffset + f * frameSize
            var sum = 0f
            for (c in 0 until channels) {
                val samplePos = framePos + c * bytesPerSample
                val sampleVal = when (bitsPerSample) {
                    8 -> ((bytes[samplePos].toInt() and 0xFF) - 128) / 128f
                    16 -> {
                        val lo = bytes[samplePos].toInt() and 0xFF
                        val hi = bytes[samplePos + 1].toInt()
                        ((hi shl 8) or lo).toShort() / 32768f
                    }
                    24 -> {
                        val b0 = bytes[samplePos].toInt() and 0xFF
                        val b1 = bytes[samplePos + 1].toInt() and 0xFF
                        val b2 = bytes[samplePos + 2].toInt()
                        val v = (b2 shl 16) or (b1 shl 8) or b0
                        v / 8388608f
                    }
                    32 -> bb.getInt(samplePos) / 2147483648f
                    else -> 0f
                }
                sum += sampleVal
            }
            val avg = (sum / channels).coerceIn(-1f, 1f)
            mono[f] = (avg * 32767f).roundToInt().toShort()
        }

        return if (sampleRate == STUDIO_SAMPLE_RATE) {
            mono
        } else {
            resampleLinear(mono, sampleRate, STUDIO_SAMPLE_RATE)
        }
    }

    fun resampleLinear(input: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (input.isEmpty() || srcRate <= 0 || dstRate <= 0 || srcRate == dstRate) return input
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val outLen = max(1, (input.size / ratio).roundToInt())
        val output = ShortArray(outLen)
        for (i in 0 until outLen) {
            val srcIndex = i * ratio
            val idx0 = srcIndex.toInt().coerceIn(0, input.lastIndex)
            val idx1 = min(idx0 + 1, input.lastIndex)
            val frac = (srcIndex - idx0).toFloat()
            val v = input[idx0] * (1f - frac) + input[idx1] * frac
            output[i] = v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return output
    }

    fun computeWaveformPeaks(samples: ShortArray, barCount: Int = 72): List<Float> {
        if (samples.isEmpty() || barCount <= 0) return List(barCount.coerceAtLeast(1)) { 0.08f }
        val step = max(1, samples.size / barCount)
        val raw = FloatArray(barCount)
        var maxPeak = 1e-4f
        for (b in 0 until barCount) {
            val start = b * step
            val end = if (b == barCount - 1) samples.size else min(samples.size, start + step)
            var peak = 0f
            for (i in start until end) {
                val a = abs(samples[i].toFloat()) / 32768f
                if (a > peak) peak = a
            }
            raw[b] = peak
            if (peak > maxPeak) maxPeak = peak
        }
        return raw.map { (it / maxPeak).coerceIn(0.06f, 1f) }
    }

    fun computePeakDbfs(samples: ShortArray): Float {
        if (samples.isEmpty()) return -60f
        var maxSample = 0
        for (s in samples) {
            val a = abs(s.toInt())
            if (a > maxSample) maxSample = a
        }
        if (maxSample == 0) return -60f
        return (20.0 * log10(maxSample / 32768.0)).toFloat().coerceIn(-60f, 0f)
    }

    fun durationMsForSamples(sampleCount: Int, sampleRate: Int = STUDIO_SAMPLE_RATE): Long {
        if (sampleCount <= 0 || sampleRate <= 0) return 0L
        return (sampleCount.toLong() * 1000L) / sampleRate
    }

    fun exportToM4a(samples: ShortArray, outFile: File, sampleRate: Int = STUDIO_SAMPLE_RATE): Boolean {
        if (samples.isEmpty()) return false
        outFile.parentFile?.mkdirs()
        if (outFile.exists()) outFile.delete()

        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        var muxer: MediaMuxer? = null
        var trackIndex = -1
        var muxerStarted = false

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()

            var sampleOffset = 0
            var inputDone = false
            var outputDone = false
            val timeoutUs = 10_000L

            while (!outputDone) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(timeoutUs)
                    if (inIndex >= 0) {
                        val inBuf = codec.getInputBuffer(inIndex)!!
                        inBuf.clear()
                        if (sampleOffset >= samples.size) {
                            codec.queueInputBuffer(
                                inIndex,
                                0,
                                0,
                                (sampleOffset.toLong() * 1_000_000L) / sampleRate,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            val maxShorts = inBuf.remaining() / 2
                            val count = min(maxShorts, samples.size - sampleOffset)
                            inBuf.order(ByteOrder.LITTLE_ENDIAN)
                            for (i in 0 until count) {
                                inBuf.putShort(samples[sampleOffset + i])
                            }
                            val ptsUs = (sampleOffset.toLong() * 1_000_000L) / sampleRate
                            sampleOffset += count
                            codec.queueInputBuffer(inIndex, 0, count * 2, ptsUs, 0)
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIndex >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIndex)!!
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size > 0 && muxerStarted) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
            return outFile.exists() && outFile.length() > 0L
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }
}
