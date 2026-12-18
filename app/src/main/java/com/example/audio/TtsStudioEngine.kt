package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.model.TtsPersona
import com.example.model.TtsTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

data class TtsSynthesisResult(
    val wavFile: File,
    val durationMs: Long,
    val waveformPeaks: List<Float>
)

class TtsStudioEngine(private val context: Context) {
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _arabicAvailable = MutableStateFlow(false)
    val arabicAvailable: StateFlow<Boolean> = _arabicAvailable.asStateFlow()

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val arLocale = Locale("ar")
                val res = engine.isLanguageAvailable(arLocale)
                val hasAr = res >= TextToSpeech.LANG_AVAILABLE
                _arabicAvailable.value = hasAr
                if (hasAr) {
                    engine.language = arLocale
                }
                _isReady.value = true
            } else {
                _isReady.value = false
            }
        }
    }

    suspend fun synthesizeToStudioWav(
        text: String,
        persona: TtsPersona,
        tone: TtsTone,
        userRate: Float,
        userPitch: Float,
        destWavFile: File,
        warmthBoostDb: Float = 0f,
        clarityBoostDb: Float = 0f,
        studioRoom: com.example.model.StudioVoiceRoom = com.example.model.StudioVoiceRoom.DRY
    ): Result<TtsSynthesisResult> = withContext(Dispatchers.IO) {
        val engine = tts
        if (engine == null || !_isReady.value) {
            return@withContext Result.failure(IllegalStateException("محرك النطق غير جاهز بعد، يرجى المحاولة مجدداً"))
        }
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال نص لتحويله إلى صوت"))
        }

        val arLocale = Locale("ar")
        if (engine.isLanguageAvailable(arLocale) >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = arLocale
        }

        // Try matching a voice gender/pitch hint if device exposes multiple Arabic voices
        runCatching {
            val arVoices = engine.voices?.filter { it.locale.language == "ar" }.orEmpty()
            if (arVoices.isNotEmpty()) {
                val preferred = when (persona) {
                    TtsPersona.FEMALE, TtsPersona.CHILD ->
                        arVoices.firstOrNull { it.name.contains("female", true) || it.name.contains("f0", true) }
                    TtsPersona.MALE, TtsPersona.NEWS ->
                        arVoices.firstOrNull { it.name.contains("male", true) || it.name.contains("m0", true) }
                    TtsPersona.NARRATIVE -> arVoices.firstOrNull()
                }
                if (preferred != null) engine.voice = preferred
            }
        }

        val effectiveRate = (userRate * persona.rateMultiplier + tone.rateOffset).coerceIn(0.45f, 2.0f)
        val effectivePitch = (userPitch * persona.pitchMultiplier + tone.pitchOffset).coerceIn(0.5f, 1.9f)
        engine.setSpeechRate(effectiveRate)
        engine.setPitch(effectivePitch)

        val tempRawFile = File(context.cacheDir, "tts_raw_${System.currentTimeMillis()}.wav")
        val utteranceId = "sada_tts_${System.currentTimeMillis()}"

        val ok = suspendCancellableCoroutine { cont ->
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && cont.isActive) cont.resume(false)
                }
            })

            val params = Bundle()
            val callStatus = engine.synthesizeToFile(trimmed, params, tempRawFile, utteranceId)
            if (callStatus != TextToSpeech.SUCCESS && cont.isActive) {
                cont.resume(false)
            }
        }

        if (!ok || !tempRawFile.exists() || tempRawFile.length() < 44L) {
            runCatching { tempRawFile.delete() }
            return@withContext Result.failure(
                IllegalStateException("تعذر توليد الصوت. تأكد من تفعيل حزمة اللغة العربية في إعدادات النطق بالجهاز")
            )
        }

        val samples = WavCodec.readWavMonoSamples(tempRawFile)
        runCatching { tempRawFile.delete() }
        if (samples.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("الملف الناتج فارغ أو غير مدعوم"))
        }

        val baseRoom = when (studioRoom) {
            com.example.model.StudioVoiceRoom.DRY -> com.example.model.AudioEffectsConfig(compressionAmount = 0.25f)
            com.example.model.StudioVoiceRoom.PODCAST -> com.example.model.AudioEffectsConfig.clearPodcastPreset()
            com.example.model.StudioVoiceRoom.CINEMA -> com.example.model.AudioEffectsConfig.epicCinemaPreset()
            com.example.model.StudioVoiceRoom.HARAM -> com.example.model.AudioEffectsConfig.haramSubtlePreset()
            com.example.model.StudioVoiceRoom.RADIO -> com.example.model.AudioEffectsConfig.radioBroadcastPreset()
        }
        val mastered = AudioDspProcessor.applyEffects(
            samples,
            baseRoom.copy(
                warmthAmount = (warmthBoostDb / 10f).coerceIn(0f, 0.55f),
                clarityAmount = (clarityBoostDb / 10f).coerceIn(0f, 0.60f)
            )
        )

        val normalized = AudioDspProcessor.normalizeSamples(mastered, 0.85f)
        WavCodec.writeWavMono(destWavFile, normalized, WavCodec.STUDIO_SAMPLE_RATE)
        val peaks = WavCodec.computeWaveformPeaks(normalized)
        val durationMs = WavCodec.durationMsForSamples(normalized.size, WavCodec.STUDIO_SAMPLE_RATE)

        Result.success(
            TtsSynthesisResult(
                wavFile = destWavFile,
                durationMs = durationMs,
                waveformPeaks = peaks
            )
        )
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
