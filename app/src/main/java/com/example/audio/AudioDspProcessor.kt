package com.example.audio

import com.example.model.AcousticHallPreset
import com.example.model.AudioEffectsConfig
import com.example.model.VoiceCharacter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

object AudioDspProcessor {

    fun applyNoiseReduction(input: ShortArray, sampleRate: Int = WavCodec.STUDIO_SAMPLE_RATE): ShortArray {
        if (input.isEmpty()) return input
        val f = FloatArray(input.size) { input[it] / 32768f }
        // 1. High-pass filter @ 85Hz to remove rumble/handling noise
        val hp = BiquadFilter.highPass(85f, 0.707f, sampleRate.toFloat())
        hp.processInPlace(f)

        // 2. Smooth envelope adaptive gate
        val threshold = 0.014f
        val releaseCoeff = exp(-1f / (0.045f * sampleRate))
        val attackCoeff = exp(-1f / (0.004f * sampleRate))
        var env = 0f
        var gain = 1f
        for (i in f.indices) {
            val a = abs(f[i])
            env = if (a > env) attackCoeff * env + (1f - attackCoeff) * a
            else releaseCoeff * env + (1f - releaseCoeff) * a

            val targetGain = if (env < threshold) {
                val ratio = (env / threshold).coerceIn(0f, 1f)
                0.15f + 0.85f * (ratio * ratio)
            } else {
                1f
            }
            gain = 0.995f * gain + 0.005f * targetGain
            f[i] *= gain
        }
        return floatToShort(f)
    }

    fun applyVoiceCharacter(
        input: ShortArray,
        character: VoiceCharacter,
        wetDryMix: Float,
        sampleRate: Int = WavCodec.STUDIO_SAMPLE_RATE
    ): ShortArray {
        if (input.isEmpty() || character == VoiceCharacter.ORIGINAL || wetDryMix <= 0.005f) {
            return input.copyOf()
        }

        val dry = FloatArray(input.size) { input[it] / 32768f }

        // 1. Pitch shift using duration-preserving Overlap-Add (OLA)
        var wet = if (abs(character.pitchFactor - 1.0f) > 0.02f) {
            pitchShiftOverlapAdd(dry, character.pitchFactor, sampleRate)
        } else {
            dry.copyOf()
        }

        // 2. Sub-octave blend for Monster
        if (character.subOctaveMix > 0.01f) {
            val sub = FloatArray(wet.size)
            var prevSign = 1f
            var flip = 1f
            for (i in wet.indices) {
                val s = wet[i]
                if (s >= 0f && prevSign < 0f) flip = -flip
                prevSign = s
                sub[i] = abs(s) * flip
            }
            BiquadFilter.lowPass(180f, 0.707f, sampleRate.toFloat()).processInPlace(sub)
            for (i in wet.indices) {
                wet[i] = wet[i] * (1f - character.subOctaveMix * 0.4f) + sub[i] * character.subOctaveMix
            }
        }

        // 3. Ring modulation for Robot
        if (character.ringModHz > 1f) {
            val omega = 2.0 * PI * character.ringModHz / sampleRate
            val combDelay = (sampleRate * 0.007f).roundToInt().coerceAtLeast(1)
            val combBuf = FloatArray(combDelay)
            var combIdx = 0
            for (i in wet.indices) {
                val mod = (0.42 + 0.58 * sin(omega * i)).toFloat()
                val modulated = wet[i] * mod
                val combOut = modulated + 0.38f * combBuf[combIdx]
                combBuf[combIdx] = combOut
                combIdx = (combIdx + 1) % combDelay
                wet[i] = combOut * 0.78f
            }
        }

        // 4. Optional classic AM/FM radio bandpass filter
        if (character.radioBandPass) {
            BiquadFilter.highPass(380f, 0.8f, sampleRate.toFloat()).processInPlace(wet)
            BiquadFilter.lowPass(3100f, 0.8f, sampleRate.toFloat()).processInPlace(wet)
        }

        // 5. Formant/tonal shaping
        if (abs(character.lowShelfDb) > 0.1f) {
            BiquadFilter.lowShelf(190f, character.lowShelfDb, 0.7f, sampleRate.toFloat()).processInPlace(wet)
        }
        if (abs(character.formantPresenceDb) > 0.1f) {
            BiquadFilter.peaking(2600f, character.formantPresenceDb, 1.1f, sampleRate.toFloat()).processInPlace(wet)
        }

        // 6. Controlled saturation / grit
        if (character.driveAmount > 0.01f) {
            val drive = 1f + character.driveAmount * 4.5f
            val norm = 1f / tanh(drive)
            for (i in wet.indices) {
                wet[i] = tanh(wet[i] * drive) * norm
            }
        }

        // 7. Optional Spatial Chorus Shimmer (Cinematic / Alien Space)
        if (character.spatialChorusMix > 0.01f) {
            applySpatialChorus(wet, character.spatialChorusMix, sampleRate)
        }

        // 8. Wet/Dry Mix with soft limiting
        val mix = wetDryMix.coerceIn(0f, 1f)
        val out = FloatArray(dry.size)
        for (i in dry.indices) {
            val w = if (i < wet.size) wet[i] else 0f
            out[i] = tanh((dry[i] * (1f - mix) + w * mix) * 1.05f)
        }
        return floatToShort(out)
    }

    fun applyEffects(
        input: ShortArray,
        config: AudioEffectsConfig,
        sampleRate: Int = WavCodec.STUDIO_SAMPLE_RATE
    ): ShortArray {
        if (input.isEmpty() || !config.hasActiveEffects()) return input.copyOf()

        val buf = FloatArray(input.size) { input[it] / 32768f }

        // 1. Bass & Body
        if (abs(config.bassDb) > 0.05f) {
            BiquadFilter.lowShelf(135f, config.bassDb, 0.707f, sampleRate.toFloat()).processInPlace(buf)
        }
        if (config.bodyAmount > 0.01f) {
            BiquadFilter.peaking(240f, config.bodyAmount * 6.0f, 0.9f, sampleRate.toFloat()).processInPlace(buf)
        }

        // 2. 3-Band EQ + Clarity
        if (abs(config.eqLowDb) > 0.05f) {
            BiquadFilter.lowShelf(115f, config.eqLowDb, 0.7f, sampleRate.toFloat()).processInPlace(buf)
        }
        if (abs(config.eqMidDb) > 0.05f) {
            BiquadFilter.peaking(1200f, config.eqMidDb, 0.9f, sampleRate.toFloat()).processInPlace(buf)
        }
        if (abs(config.eqHighDb) > 0.05f) {
            BiquadFilter.highShelf(5200f, config.eqHighDb, 0.7f, sampleRate.toFloat()).processInPlace(buf)
        }
        if (config.clarityAmount > 0.01f) {
            BiquadFilter.peaking(3600f, config.clarityAmount * 5.0f, 1.2f, sampleRate.toFloat()).processInPlace(buf)
        }

        // 3. Warmth (smooth tube harmonic saturation)
        if (config.warmthAmount > 0.01f) {
            val drive = 1f + config.warmthAmount * 1.8f
            val invTanh = 1f / tanh(drive)
            for (i in buf.indices) {
                val x = buf[i]
                val warm = tanh(x * drive) * invTanh + 0.04f * config.warmthAmount * (x * x)
                buf[i] = x * (1f - config.warmthAmount * 0.6f) + warm * (config.warmthAmount * 0.6f)
            }
        }

        // 4. Soft-knee Compressor
        if (config.compressionAmount > 0.01f) {
            applyCompressor(buf, config.compressionAmount, sampleRate)
        }

        // 5. Spatial 3D Dimension Chorus
        if (config.spatialAmount > 0.01f) {
            applySpatialChorus(buf, config.spatialAmount, sampleRate)
        }

        // 6. Subtle Echo
        if (config.echoAmount > 0.01f) {
            val delaySamples = (0.24f * sampleRate).roundToInt().coerceAtLeast(1)
            val echoFb = 0.24f * config.echoAmount
            val echoWet = 0.28f * config.echoAmount
            val delayLine = FloatArray(delaySamples)
            var idx = 0
            var lpState = 0f
            for (i in buf.indices) {
                val delayed = delayLine[idx]
                lpState = 0.65f * lpState + 0.35f * delayed
                delayLine[idx] = buf[i] + lpState * echoFb
                idx = (idx + 1) % delaySamples
                buf[i] = buf[i] + lpState * echoWet
            }
        }

        // 7. Architectural / Subtle Hall Reverb
        if (config.reverbMix > 0.01f) {
            applyArchitecturalReverb(
                buf = buf,
                mix = config.reverbMix,
                decaySec = config.reverbDecaySec,
                preset = config.reverbPreset,
                sampleRate = sampleRate
            )
        }

        // 8. Gentle master limiter to prevent clipping
        for (i in buf.indices) {
            val x = buf[i]
            if (abs(x) > 0.92f) {
                buf[i] = tanh(x * 0.95f)
            }
        }

        return floatToShort(buf)
    }

    private fun applySpatialChorus(buf: FloatArray, amount: Float, sampleRate: Int) {
        val maxDelay = (0.032f * sampleRate).roundToInt().coerceAtLeast(32)
        val ring = FloatArray(maxDelay)
        var writeIdx = 0
        val lfoRate1 = (2.0 * PI * 0.85 / sampleRate).toFloat()
        val lfoRate2 = (2.0 * PI * 1.45 / sampleRate).toFloat()
        val baseDelay1 = 0.011f * sampleRate
        val baseDelay2 = 0.019f * sampleRate
        val depth = 0.0045f * sampleRate
        val wetGain = amount.coerceIn(0f, 1f) * 0.42f

        for (i in buf.indices) {
            val dry = buf[i]
            ring[writeIdx] = dry

            val d1 = (baseDelay1 + depth * sin(lfoRate1 * i)).roundToInt().coerceIn(1, maxDelay - 1)
            val d2 = (baseDelay2 + depth * cos(lfoRate2 * i)).roundToInt().coerceIn(1, maxDelay - 1)
            val idx1 = (writeIdx - d1 + maxDelay) % maxDelay
            val idx2 = (writeIdx - d2 + maxDelay) % maxDelay

            val chorusSample = 0.5f * (ring[idx1] + ring[idx2])
            buf[i] = dry * (1f - wetGain * 0.25f) + chorusSample * wetGain
            writeIdx = (writeIdx + 1) % maxDelay
        }
    }

    fun trimSamples(samples: ShortArray, startFraction: Float, endFraction: Float): ShortArray {
        if (samples.isEmpty()) return samples
        val s = (startFraction.coerceIn(0f, 0.98f) * samples.size).roundToInt()
        val e = (endFraction.coerceIn(startFraction + 0.02f, 1f) * samples.size).roundToInt()
            .coerceAtLeast(s + 1)
            .coerceAtMost(samples.size)
        val out = samples.copyOfRange(s, e)
        // Smooth 8ms fade in/out to avoid clicks
        val fadeSamples = min(out.size / 4, (WavCodec.STUDIO_SAMPLE_RATE * 0.008f).roundToInt())
        for (i in 0 until fadeSamples) {
            val g = i.toFloat() / fadeSamples.toFloat()
            out[i] = (out[i] * g).roundToInt().toShort()
            val tailIdx = out.lastIndex - i
            out[tailIdx] = (out[tailIdx] * g).roundToInt().toShort()
        }
        return out
    }

    fun joinSamples(
        first: ShortArray,
        second: ShortArray,
        sampleRate: Int = WavCodec.STUDIO_SAMPLE_RATE
    ): ShortArray {
        if (first.isEmpty()) return second.copyOf()
        if (second.isEmpty()) return first.copyOf()
        val crossfade = min(min(first.size / 4, second.size / 4), (sampleRate * 0.025f).roundToInt())
        if (crossfade <= 0) return first + second

        val out = ShortArray(first.size + second.size - crossfade)
        val firstBodyEnd = first.size - crossfade
        first.copyInto(out, 0, 0, firstBodyEnd)
        for (i in 0 until crossfade) {
            val t = i.toFloat() / crossfade.toFloat()
            val fadeOut = cos(t * PI * 0.5).toFloat()
            val fadeIn = sin(t * PI * 0.5).toFloat()
            val mixed = first[firstBodyEnd + i] * fadeOut + second[i] * fadeIn
            out[firstBodyEnd + i] = mixed.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        second.copyInto(out, firstBodyEnd + crossfade, crossfade, second.size)
        return out
    }

    fun normalizeSamples(samples: ShortArray, targetPeakLinear: Float = 0.89f): ShortArray {
        if (samples.isEmpty()) return samples
        var maxVal = 0
        for (s in samples) {
            val a = abs(s.toInt())
            if (a > maxVal) maxVal = a
        }
        if (maxVal < 32) return samples.copyOf()
        val currentPeak = maxVal / 32768f
        val gain = (targetPeakLinear / currentPeak).coerceIn(0.25f, 8.0f)
        return ShortArray(samples.size) { i ->
            val v = (samples[i] / 32768f) * gain
            val limited = if (abs(v) > 0.94f) tanh(v * 0.96f) else v
            (limited * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun pitchShiftOverlapAdd(input: FloatArray, pitchFactor: Float, sampleRate: Int): FloatArray {
        val factor = pitchFactor.coerceIn(0.5f, 2.0f)
        val winSize = ((sampleRate * 0.042f).roundToInt()).coerceAtLeast(512) // ~42ms window
        val synthesisHop = winSize / 4
        val analysisHop = max(16, (synthesisHop / factor).roundToInt())

        // Hann window
        val window = FloatArray(winSize) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (winSize - 1)))).toFloat()
        }

        // First resample stretched intermediate to match original duration when played at native rate
        // Step A: Time-stretch by `factor` using OLA, then resample by `factor` back to original length
        val stretchedLen = max(winSize, (input.size * factor).roundToInt())
        val stretched = FloatArray(stretchedLen)
        val normAccum = FloatArray(stretchedLen)

        var inPos = 0
        var outPos = 0
        val outHop = synthesisHop
        val inHop = max(16, (outHop / factor).roundToInt())

        while (inPos + winSize < input.size && outPos + winSize < stretchedLen) {
            for (k in 0 until winSize) {
                val w = window[k]
                stretched[outPos + k] += input[inPos + k] * w
                normAccum[outPos + k] += w * w
            }
            inPos += inHop
            outPos += outHop
        }

        for (i in stretched.indices) {
            if (normAccum[i] > 1e-4f) {
                stretched[i] /= normAccum[i]
            }
        }

        // Step B: Linearly resample `stretched` back to `input.size` (shifts pitch by `factor`!)
        val output = FloatArray(input.size)
        val ratio = stretched.size.toDouble() / max(1, input.size).toDouble()
        for (i in output.indices) {
            val srcIdx = i * ratio
            val i0 = srcIdx.toInt().coerceIn(0, stretched.lastIndex)
            val i1 = min(i0 + 1, stretched.lastIndex)
            val frac = (srcIdx - i0).toFloat()
            output[i] = stretched[i0] * (1f - frac) + stretched[i1] * frac
        }
        return output
    }

    private fun applyCompressor(buf: FloatArray, amount: Float, sampleRate: Int) {
        val threshold = 0.45f - amount * 0.25f
        val ratio = 1f + amount * 3.5f
        val attack = exp(-1f / (0.006f * sampleRate))
        val release = exp(-1f / (0.085f * sampleRate))
        val makeup = 1f + amount * 0.42f
        var env = 0f
        for (i in buf.indices) {
            val a = abs(buf[i])
            env = if (a > env) attack * env + (1f - attack) * a
            else release * env + (1f - release) * a

            val gain = if (env > threshold) {
                val over = env - threshold
                val compressed = threshold + over / ratio
                compressed / max(env, 1e-5f)
            } else {
                1f
            }
            buf[i] = buf[i] * gain * makeup
        }
    }

    private fun applyArchitecturalReverb(
        buf: FloatArray,
        mix: Float,
        decaySec: Float,
        preset: AcousticHallPreset,
        sampleRate: Int
    ) {
        // Pre-delay separates dry Arabic consonants from acoustic reflections for crystal clarity
        val preDelayMs = when (preset) {
            AcousticHallPreset.HARAM_SUBTLE -> 28f
            AcousticHallPreset.GRAND_HALL -> 34f
            AcousticHallPreset.WARM_STUDIO -> 12f
            else -> 18f
        }
        val preDelaySamples = (preDelayMs * 0.001f * sampleRate).roundToInt().coerceAtLeast(1)

        // Early reflections tap cluster (architectural stone/marble spaciousness)
        val earlyTapsMs = intArrayOf(18, 31, 47, 67, 89)
        val earlyGains = floatArrayOf(0.32f, 0.24f, 0.19f, 0.14f, 0.10f)
        val earlyDelays = earlyTapsMs.map { ((it * 0.001f) * sampleRate).roundToInt().coerceAtLeast(1) }
        val maxEarly = earlyDelays.max() + preDelaySamples + 1
        val earlyRing = FloatArray(maxEarly)
        var earlyWrite = 0

        // 4 parallel damped Schroeder comb filters (mutually prime lengths scaled to sample rate)
        val baseCombMs = floatArrayOf(35.3f, 41.7f, 49.1f, 57.9f)
        val scale = (decaySec / 1.5f).coerceIn(0.5f, 1.8f)
        val combBuffers = baseCombMs.map { ms ->
            FloatArray(((ms * 0.001f * sampleRate) * (0.75f + 0.25f * scale)).roundToInt().coerceAtLeast(64))
        }
        val combIndices = IntArray(combBuffers.size)
        val combDampState = FloatArray(combBuffers.size)
        // High-frequency damping keeps reverb warm and serene without metallic hiss
        val dampAlpha = when (preset) {
            AcousticHallPreset.HARAM_SUBTLE -> 0.58f
            AcousticHallPreset.WARM_STUDIO -> 0.68f
            else -> 0.48f
        }
        val combFeedbacks = combBuffers.map { comb ->
            val delaySec = comb.size.toFloat() / sampleRate.toFloat()
            val rt60 = decaySec.coerceIn(0.3f, 3.6f)
            (10.0.pow((-3.0 * delaySec) / rt60)).toFloat().coerceIn(0.25f, 0.89f)
        }

        // 2 Series all-pass filters for smooth diffusion
        val ap1 = FloatArray((0.0051f * sampleRate).roundToInt().coerceAtLeast(32))
        val ap2 = FloatArray((0.0079f * sampleRate).roundToInt().coerceAtLeast(32))
        var ap1Idx = 0
        var ap2Idx = 0
        val apGain = 0.5f

        // Gentle high-pass on reverb send (140 Hz) so bass never muddies the hall tail
        val sendHp = BiquadFilter.highPass(140f, 0.707f, sampleRate.toFloat())
        val wetMix = mix.coerceIn(0f, 1f)
        val dryWeight = 1f - wetMix * 0.22f
        val wetWeight = wetMix * 0.65f

        for (i in buf.indices) {
            val drySample = buf[i]
            val sendSample = sendHp.processSample(drySample)

            earlyRing[earlyWrite] = sendSample
            val preIdx = (earlyWrite - preDelaySamples + maxEarly) % maxEarly
            val preDelayed = earlyRing[preIdx]

            var earlySum = 0f
            for (t in earlyDelays.indices) {
                val tapIdx = (earlyWrite - earlyDelays[t] + maxEarly) % maxEarly
                earlySum += earlyRing[tapIdx] * earlyGains[t]
            }
            earlyWrite = (earlyWrite + 1) % maxEarly

            var combSum = 0f
            for (c in combBuffers.indices) {
                val cBuf = combBuffers[c]
                val cIdx = combIndices[c]
                val delayed = cBuf[cIdx]
                combDampState[c] = dampAlpha * combDampState[c] + (1f - dampAlpha) * delayed
                cBuf[cIdx] = preDelayed + combDampState[c] * combFeedbacks[c]
                combIndices[c] = (cIdx + 1) % cBuf.size
                combSum += delayed
            }
            combSum *= 0.25f

            // All-pass 1
            val ap1OutBuf = ap1[ap1Idx]
            val ap1In = combSum + ap1OutBuf * apGain
            ap1[ap1Idx] = ap1In
            val ap1Out = ap1OutBuf - ap1In * apGain
            ap1Idx = (ap1Idx + 1) % ap1.size

            // All-pass 2
            val ap2OutBuf = ap2[ap2Idx]
            val ap2In = ap1Out + ap2OutBuf * apGain
            ap2[ap2Idx] = ap2In
            val ap2Out = ap2OutBuf - ap2In * apGain
            ap2Idx = (ap2Idx + 1) % ap2.size

            val reverbTail = earlySum * 0.35f + ap2Out * 0.75f
            buf[i] = drySample * dryWeight + reverbTail * wetWeight
        }
    }

    private fun floatToShort(f: FloatArray): ShortArray {
        return ShortArray(f.size) { i ->
            (f[i].coerceIn(-1f, 1f) * 32767f).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private class BiquadFilter(
        private val b0: Float,
        private val b1: Float,
        private val b2: Float,
        private val a1: Float,
        private val a2: Float
    ) {
        private var z1 = 0f
        private var z2 = 0f

        fun processSample(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        fun processInPlace(samples: FloatArray) {
            for (i in samples.indices) {
                samples[i] = processSample(samples[i])
            }
        }

        companion object {
            fun highPass(freq: Float, q: Float, sampleRate: Float): BiquadFilter {
                val w0 = (2.0 * PI * freq / sampleRate).toFloat()
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2f * q)
                val a0 = 1f + alpha
                return BiquadFilter(
                    b0 = ((1f + cosW0) * 0.5f) / a0,
                    b1 = (-(1f + cosW0)) / a0,
                    b2 = ((1f + cosW0) * 0.5f) / a0,
                    a1 = (-2f * cosW0) / a0,
                    a2 = (1f - alpha) / a0
                )
            }

            fun lowPass(freq: Float, q: Float, sampleRate: Float): BiquadFilter {
                val w0 = (2.0 * PI * freq / sampleRate).toFloat()
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2f * q)
                val a0 = 1f + alpha
                return BiquadFilter(
                    b0 = ((1f - cosW0) * 0.5f) / a0,
                    b1 = (1f - cosW0) / a0,
                    b2 = ((1f - cosW0) * 0.5f) / a0,
                    a1 = (-2f * cosW0) / a0,
                    a2 = (1f - alpha) / a0
                )
            }

            fun peaking(freq: Float, gainDb: Float, q: Float, sampleRate: Float): BiquadFilter {
                val a = 10.0.pow(gainDb / 40.0).toFloat()
                val w0 = (2.0 * PI * freq / sampleRate).toFloat()
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2f * q)
                val a0 = 1f + alpha / a
                return BiquadFilter(
                    b0 = (1f + alpha * a) / a0,
                    b1 = (-2f * cosW0) / a0,
                    b2 = (1f - alpha * a) / a0,
                    a1 = (-2f * cosW0) / a0,
                    a2 = (1f - alpha / a) / a0
                )
            }

            fun lowShelf(freq: Float, gainDb: Float, q: Float, sampleRate: Float): BiquadFilter {
                val a = 10.0.pow(gainDb / 40.0).toFloat()
                val w0 = (2.0 * PI * freq / sampleRate).toFloat()
                val cosW0 = cos(w0)
                val sinW0 = sin(w0)
                val alpha = sinW0 / (2f * q)
                val twoSqrtAAlpha = 2f * sqrt(a) * alpha
                val a0 = (a + 1f) + (a - 1f) * cosW0 + twoSqrtAAlpha
                return BiquadFilter(
                    b0 = (a * ((a + 1f) - (a - 1f) * cosW0 + twoSqrtAAlpha)) / a0,
                    b1 = (2f * a * ((a - 1f) - (a + 1f) * cosW0)) / a0,
                    b2 = (a * ((a + 1f) - (a - 1f) * cosW0 - twoSqrtAAlpha)) / a0,
                    a1 = (-2f * ((a - 1f) + (a + 1f) * cosW0)) / a0,
                    a2 = ((a + 1f) + (a - 1f) * cosW0 - twoSqrtAAlpha) / a0
                )
            }

            fun highShelf(freq: Float, gainDb: Float, q: Float, sampleRate: Float): BiquadFilter {
                val a = 10.0.pow(gainDb / 40.0).toFloat()
                val w0 = (2.0 * PI * freq / sampleRate).toFloat()
                val cosW0 = cos(w0)
                val sinW0 = sin(w0)
                val alpha = sinW0 / (2f * q)
                val twoSqrtAAlpha = 2f * sqrt(a) * alpha
                val a0 = (a + 1f) - (a - 1f) * cosW0 + twoSqrtAAlpha
                return BiquadFilter(
                    b0 = (a * ((a + 1f) + (a - 1f) * cosW0 + twoSqrtAAlpha)) / a0,
                    b1 = (-2f * a * ((a - 1f) + (a + 1f) * cosW0)) / a0,
                    b2 = (a * ((a + 1f) + (a - 1f) * cosW0 - twoSqrtAAlpha)) / a0,
                    a1 = (2f * ((a - 1f) - (a + 1f) * cosW0)) / a0,
                    a2 = ((a + 1f) - (a - 1f) * cosW0 - twoSqrtAAlpha) / a0
                )
            }
        }
    }
}
