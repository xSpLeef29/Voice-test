package com.example.audio

import android.content.Context
import android.util.Log
import com.example.model.AudioEffectsConfig
import com.example.model.CreatorVoiceProfile
import com.example.model.TtsTone
import com.example.model.VoiceCharacter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class AiSpeechEngine(private val context: Context) {

    private fun createScriptModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryScriptModel by lazy {
        createScriptModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackScriptModel by lazy {
        createScriptModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    @OptIn(PublicPreviewAPI::class)
    private fun createTtsModel(modelName: String, voiceName: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(voiceName))
            }
        )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary AI model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateCreatorScript(
        creator: CreatorVoiceProfile,
        topicOrDraft: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val draftHint = topicOrDraft.trim()
            val prompt = buildString {
                appendLine("أنت كاتب نصوص صوتية إبداعي لصناع المحتوى العرب على يوتيوب.")
                appendLine("الشخصية المطلوبة: ${creator.displayName} (${creator.handle}) — التخصص: ${creator.categoryTag}.")
                appendLine("أسلوبه الصوتي: ${creator.speakingStylePrompt}")
                appendLine("مثال على أسلوبه: «${creator.sampleIntroLine}»")
                if (draftHint.isNotEmpty()) {
                    appendLine("حول الفكرة أو المسودة التالية إلى نص إلقائي قصير وطبيعي وجذاب (جملتان إلى ثلاث جمل بالعربية الواضحة) يناسب أسلوب ${creator.displayName}، جاهز مباشرة للقراءة الصوتية بدون إيموجي أو تنسيق ماركداون أو قوسين:")
                    appendLine(draftHint)
                } else {
                    appendLine("اكتب مقدمة قصيرة وحماسية ومشوقة بالعربية الفصحى المبسطة أو البيضاء (جملتان إلى ثلاث جمل فقط) بأسلوب ${creator.displayName} في ماين كرافت، بدون إيموجي أو علامات تنسيق أو شروحات جانبية.")
                }
            }

            val generated = runWithFallback(primaryScriptModel, fallbackScriptModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                    }
                }
                sb.toString().trim()
            }

            if (generated.isBlank()) {
                Result.failure(IllegalStateException("لم يُرجع الذكاء الاصطناعي نصاً، يرجى المحاولة مجدداً"))
            } else {
                Result.success(generated)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI script generation timed out", e)
            Result.failure(IllegalStateException("انتهت مهلة الاتصال بالذكاء الاصطناعي، يرجى المحاولة مرة أخرى"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI script generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "تعذر صياغة النص بالذكاء الاصطناعي"))
        }
    }

    suspend fun generateRealisticSpeech(
        text: String,
        creator: CreatorVoiceProfile,
        tone: TtsTone,
        userRate: Float,
        userPitch: Float,
        destWavFile: File
    ): Result<TtsSynthesisResult> = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى كتابة نص عربي أولاً"))
        }

        try {
            val toneDirective = when (tone) {
                TtsTone.CLEAR -> "بوضوح تام ومخارج حروف نقية وتوازن استوديو"
                TtsTone.WARM -> "بدفء عاطفي وهدوء قريب من القلب"
                TtsTone.ENERGETIC -> "بحماس وتفاعل مرتفع وطاقة مشوقة"
            }
            val speedDirective = when {
                userRate < 0.86f -> "بإيقاع بطيء متأنٍ ووقفات واضحة"
                userRate > 1.15f -> "بإيقاع سريع وحيوي متدفق"
                else -> "بإيقاع طبيعي متزن"
            }

            val ttsPrompt = buildString {
                append("اقرأ النص العربي التالي بصوت بشري طبيعي وواقعي للغاية، ")
                append("بنبرة وإلقاء يشبه أسلوب (${creator.displayName}): ${creator.speakingStylePrompt} ")
                append("الأداء المطلوب: $toneDirective، $speedDirective. ")
                append("اقرأ الكلمات التالية فقط وبإحساس واقعي مع تنفس طبيعي:\n\n")
                append(trimmed)
            }

            val primaryTts = createTtsModel(PRIMARY_TTS_MODEL, creator.geminiVoiceName)
            val fallbackTts = createTtsModel(FALLBACK_TTS_MODEL, creator.geminiVoiceName)

            val response = runWithFallback(primaryTts, fallbackTts) { model ->
                model.generateContent(ttsPrompt)
            }

            val audioPart = response.candidates.firstOrNull()?.content?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.inlineData.isNotEmpty() }
                ?: return@withContext Result.failure(
                    IllegalStateException("لم يقم محرك الذكاء الاصطناعي بإرجاع بيانات صوتية")
                )

            val rawSamples = decodeAudioPartToStudioSamples(audioPart.inlineData, audioPart.mimeType)
            if (rawSamples.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("تعذر فك تشفير الصوت الناتج (${audioPart.mimeType})")
                )
            }

            // Apply gentle optional user pitch shift only if moved noticeably from neutral 1.0
            val pitchRatio = (userPitch / creator.defaultPitch.coerceAtLeast(0.75f)).coerceIn(0.75f, 1.35f)
            val pitchAdjusted = if (abs(userPitch - 1.0f) > 0.06f) {
                AudioDspProcessor.applyVoiceCharacter(
                    input = rawSamples,
                    character = VoiceCharacter.ORIGINAL,
                    wetDryMix = 1.0f
                ).let {
                    shiftNaturalPitch(rawSamples, pitchRatio)
                }
            } else {
                rawSamples
            }

            // Subtle broadcast studio polish (warmth + clarity + compression) preserving full human realism
            val studioPolish = AudioEffectsConfig(
                warmthAmount = (creator.warmthBoostDb / 10f).coerceIn(0f, 0.35f),
                clarityAmount = (creator.clarityBoostDb / 10f).coerceIn(0f, 0.42f),
                compressionAmount = 0.25f,
                eqHighDb = (creator.clarityBoostDb * 0.5f).coerceIn(0f, 2.0f),
                eqLowDb = (creator.warmthBoostDb * 0.4f).coerceIn(0f, 1.8f)
            )
            val polished = AudioDspProcessor.applyEffects(pitchAdjusted, studioPolish)
            val normalized = AudioDspProcessor.normalizeSamples(polished, 0.88f)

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
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI speech generation timed out", e)
            Result.failure(IllegalStateException("استغرق توليد الصوت وقتاً طويلاً، يرجى المحاولة مرة أخرى"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI speech generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "تعذر توليد الصوت بالذكاء الاصطناعي"))
        }
    }

    private fun shiftNaturalPitch(samples: ShortArray, factor: Float): ShortArray {
        if (samples.size < 512 || abs(factor - 1.0f) < 0.03f) return samples
        // Clean mild time-domain pitch tweak using AudioDspProcessor's overlap-add via scaled preset
        val customChar = when {
            factor > 1.12f -> VoiceCharacter.WOMAN
            factor < 0.88f -> VoiceCharacter.MAN
            else -> return samples
        }
        return AudioDspProcessor.applyVoiceCharacter(samples, customChar, wetDryMix = 0.45f)
    }

    private fun decodeAudioPartToStudioSamples(bytes: ByteArray, mimeType: String): ShortArray {
        val lowerMime = mimeType.lowercase()
        val tempFile = File(context.cacheDir, "ai_tts_${System.currentTimeMillis()}.tmp")
        return try {
            when {
                lowerMime.contains("wav") || (bytes.size >= 12 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF") -> {
                    tempFile.writeBytes(bytes)
                    WavCodec.readWavMonoSamples(tempFile)
                }
                lowerMime.contains("l16") || lowerMime.contains("pcm") || lowerMime.contains("raw") -> {
                    val parsedRate = RATE_REGEX.find(lowerMime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24000
                    val sampleCount = bytes.size / 2
                    val bb = ByteBuffer.wrap(bytes, 0, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
                    val mono = ShortArray(sampleCount) { bb.short }
                    if (parsedRate == WavCodec.STUDIO_SAMPLE_RATE) {
                        mono
                    } else {
                        WavCodec.resampleLinear(mono, parsedRate, WavCodec.STUDIO_SAMPLE_RATE)
                    }
                }
                else -> {
                    tempFile.writeBytes(bytes)
                    val wavTry = WavCodec.readWavMonoSamples(tempFile)
                    if (wavTry.isNotEmpty()) wavTry else AudioImporter.decodeWithMediaCodec(tempFile)
                }
            }
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private companion object {
        const val TAG = "AiSpeechEngine"
        const val PRIMARY_TTS_MODEL = "gemini-3.8-flash-tts"
        const val FALLBACK_TTS_MODEL = "gemini-3.8-flash-lite-tts"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val RATE_REGEX = Regex("rate=(\\d+)")
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
