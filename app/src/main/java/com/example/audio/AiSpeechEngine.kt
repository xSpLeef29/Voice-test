package com.example.audio

import android.content.Context
import android.util.Log
import com.example.model.ArabDialect
import com.example.model.AudioEffectsConfig
import com.example.model.CreatorVoiceProfile
import com.example.model.DialectDepth
import com.example.model.StudioVoiceRoom
import com.example.model.TtsQualityMode
import com.example.model.TtsTone
import com.example.model.VoiceAgeGroup
import com.example.model.VoiceCharacter
import com.example.model.VoiceGender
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

    private fun createScriptModel(
        modelName: String,
        level: ThinkingLevel,
        maxTokens: Int = 1024
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryScriptModel by lazy {
        createScriptModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW, maxTokens = 1024)
    }

    private val fallbackScriptModel by lazy {
        createScriptModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL, maxTokens = 512)
    }

    private val fastDialectConverterModel by lazy {
        createScriptModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL, maxTokens = 320)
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
        topicOrDraft: String,
        dialectDepth: DialectDepth = DialectDepth.BALANCED,
        adaptExistingOnly: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val draftHint = topicOrDraft.trim()
            val prompt = buildString {
                appendLine("أنت خبير لهجات عربية وكاتب نصوص إلقائية واقعية عالية الدقة.")
                appendLine("الشخصية: ${creator.displayName} (${creator.gender.labelAr}) — اللهجة المطلوبة: ${creator.dialect.labelAr}.")
                appendLine("مفردات ${creator.dialect.labelAr} الأصيلة: ${creator.dialect.signatureVocabulary}")
                appendLine("طريقة النطق والأسلوب: ${creator.dialect.pronunciationGuide} — ${creator.speakingStylePrompt}")
                appendLine("عمق اللهجة: ${dialectDepth.promptDirective}.")
                appendLine("نموذج نطقه الخاص: «${creator.sampleIntroLine}»")
                if (adaptExistingOnly && draftHint.isNotEmpty()) {
                    appendLine("حوّل النص التالي بالكامل وبشكل طبيعي إلى كلمات وتعابير وأسلوب لهجة ${creator.dialect.labelAr} الحقيقية مع الحفاظ على كامل المعنى والأسماء دون إيموجي أو أقواس أو شرح إضافي:")
                    appendLine(draftHint)
                } else if (draftHint.isNotEmpty()) {
                    appendLine("طوّر الفكرة التالية إلى نص إلقائي واقعي (جملتان إلى ثلاث جمل) بكلمات وروح لهجة ${creator.dialect.labelAr} وأسلوب ${creator.displayName} جاهز للقراءة الفورية بدون إيموجي أو تنسيق:")
                    appendLine(draftHint)
                } else {
                    appendLine("اكتب نصاً صوتياً طبيعياً وجذاباً (جملتان إلى ثلاث جمل فقط) بكلمات لهجة ${creator.dialect.labelAr} الأصيلة وأسلوب ${creator.displayName} بدون إيموجي أو تنسيق.")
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

    /**
     * Ultra-fast (< 4s cap) automatic dialect word/idiom adaptation so user-entered MSA or cross-dialect
     * sentences naturally adopt the selected country's vocabulary & grammar before voice synthesis.
     * Falls back seamlessly to the original text if offline, timed out, or already in MSA.
     */
    private suspend fun adaptTextForDialectFast(
        rawText: String,
        creator: CreatorVoiceProfile,
        dialectDepth: DialectDepth
    ): String {
        if (creator.dialect == ArabDialect.MSA || rawText.length < 4) {
            return rawText
        }
        if (rawText == creator.sampleIntroLine.trim()) {
            return rawText
        }
        return try {
            withTimeout(DIALECT_REWRITE_TIMEOUT_MS) {
                val rewritePrompt = buildString {
                    appendLine("حوّل النص العربي التالي بسرعة إلى نفس المعنى تماماً لكن بكلمات وأسلوب ولهجة «${creator.dialect.labelAr}» الحقيقية (${dialectDepth.labelAr}).")
                    appendLine("استخدم كلمات شائعة من هذه اللهجة مثل: ${creator.dialect.signatureVocabulary}.")
                    appendLine("قواعد النطق والكتابة لهذه اللهجة: ${creator.dialect.pronunciationGuide}.")
                    appendLine("الشخصية المتحدثة: ${creator.displayName} (${creator.gender.labelAr}، ${creator.ageGroup.labelAr}).")
                    appendLine("أعد النص المحوّل فقط في سطر واحد أو سطرين بدون أي مقدمات أو أقواس أو تنسيق أو إيموجي:")
                    append(rawText)
                }
                val adapted = fastDialectConverterModel.generateContent(rewritePrompt).text?.trim().orEmpty()
                if (adapted.isNotBlank() && adapted.length <= (rawText.length * 3 + 80)) {
                    adapted
                } else {
                    rawText
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Fast dialect rewrite skipped/fallback for ${creator.dialect.code}: ${e.message}")
            rawText
        }
    }

    suspend fun generateRealisticSpeech(
        text: String,
        creator: CreatorVoiceProfile,
        tone: TtsTone,
        userRate: Float,
        userPitch: Float,
        destWavFile: File,
        dialectDepth: DialectDepth = DialectDepth.BALANCED,
        warmthAmount: Float = (creator.warmthBoostDb / 10f).coerceIn(0f, 0.55f),
        clarityAmount: Float = (creator.clarityBoostDb / 10f).coerceIn(0f, 0.60f),
        studioRoom: StudioVoiceRoom = StudioVoiceRoom.DRY,
        qualityMode: TtsQualityMode = TtsQualityMode.FAST,
        isPreview: Boolean = false
    ): Result<TtsSynthesisResult> = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("يرجى كتابة نص عربي أولاً"))
        }

        try {
            val spokenText = if (isPreview) {
                trimmed
            } else {
                adaptTextForDialectFast(trimmed, creator, dialectDepth)
            }

            val toneDirective = when (tone) {
                TtsTone.CLEAR -> "بوضوح تام ومخارج نقية"
                TtsTone.WARM -> "بدفء عاطفي وحميمية طبيعية"
                TtsTone.ENERGETIC -> "بحماس وتفاعل مرتفع حي"
                TtsTone.DOCUMENTARY -> "بعمق وثائقي رزين ووقار قصصي"
                TtsTone.NEWSCASTER -> "بأسلوب مذيع أخبار واثق وحازم"
                TtsTone.WHISPER -> "بصوت همس درامي هادئ قريب"
            }
            val speedDirective = when {
                userRate < 0.86f -> "بإيقاع بطيء متأنٍ"
                userRate > 1.15f -> "بإيقاع سريع وحيوي"
                else -> "بإيقاع طبيعي متزن"
            }
            val vocalIdentityHint = when {
                creator.ageGroup == VoiceAgeGroup.CHILD && creator.gender == VoiceGender.FEMALE ->
                    "صوت طفلة بنت صغيرة حقيقية بنبرة طفولية ناعمة وعفوية"
                creator.ageGroup == VoiceAgeGroup.CHILD ->
                    "صوت طفل ولد صغير حقيقي بنبرة طفولية مرحة وبريئة"
                creator.ageGroup == VoiceAgeGroup.ELDER && creator.gender == VoiceGender.FEMALE ->
                    "صوت امرأة مسنة جدة حنونة ودافئة ورقيقة"
                creator.ageGroup == VoiceAgeGroup.ELDER ->
                    "صوت رجل مسن شايب عميق الحنجرة وقور ذو بحة دافئة"
                creator.gender == VoiceGender.FEMALE ->
                    "صوت امرأة أنثوي حقيقي دافئ وعذب وناعم، بطبقة صوت نسائية واضحة تماماً"
                else ->
                    "صوت رجل حقيقي ذو حنجرة ذكورية عميقة ودافئة ومخارج رجولية رصينة وواضحة تماماً"
            }

            val ttsPrompt = buildString {
                append("اقرأ النص العربي التالي بصوت بشري واقعي تماماً ($vocalIdentityHint). ")
                append("اللهجة المطلوبة: ${creator.dialect.labelAr} (${dialectDepth.promptDirective}). ")
                append("قواعد النطق واللهجة: ${creator.dialect.pronunciationGuide}. ")
                append("شخصية الأداء (${creator.displayName}): ${creator.speakingStylePrompt}. ")
                append("الإلقاء: $toneDirective، $speedDirective.\n\n")
                append(spokenText)
            }

            val primaryModelId = if (qualityMode == TtsQualityMode.FAST) FALLBACK_TTS_MODEL else PRIMARY_TTS_MODEL
            val backupModelId = if (qualityMode == TtsQualityMode.FAST) PRIMARY_TTS_MODEL else FALLBACK_TTS_MODEL
            val primaryTts = createTtsModel(primaryModelId, creator.geminiVoiceName)
            val fallbackTts = createTtsModel(backupModelId, creator.geminiVoiceName)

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

            val pitchRatio = (userPitch / creator.defaultPitch.coerceAtLeast(0.75f)).coerceIn(0.75f, 1.35f)
            val pitchAdjusted = if (abs(userPitch - creator.defaultPitch) > 0.08f) {
                shiftNaturalPitch(rawSamples, pitchRatio)
            } else {
                rawSamples
            }

            val studioPolish = buildMasteringConfig(
                creator = creator,
                warmthAmount = warmthAmount,
                clarityAmount = clarityAmount,
                studioRoom = studioRoom
            )
            val polished = AudioDspProcessor.applyEffects(pitchAdjusted, studioPolish)
            val normalized = AudioDspProcessor.normalizeSamples(polished, 0.89f)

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

    private fun buildMasteringConfig(
        creator: CreatorVoiceProfile,
        warmthAmount: Float,
        clarityAmount: Float,
        studioRoom: StudioVoiceRoom
    ): AudioEffectsConfig {
        val base = when (studioRoom) {
            StudioVoiceRoom.DRY -> AudioEffectsConfig(compressionAmount = 0.28f)
            StudioVoiceRoom.PODCAST -> AudioEffectsConfig.clearPodcastPreset()
            StudioVoiceRoom.CINEMA -> AudioEffectsConfig.epicCinemaPreset()
            StudioVoiceRoom.HARAM -> AudioEffectsConfig.haramSubtlePreset()
            StudioVoiceRoom.RADIO -> AudioEffectsConfig.radioBroadcastPreset()
        }
        val genderLowOffset = when {
            creator.ageGroup == VoiceAgeGroup.CHILD -> -1.4f
            creator.gender == VoiceGender.MALE -> 1.6f
            else -> -0.8f
        }
        val genderHighOffset = when {
            creator.gender == VoiceGender.FEMALE -> 1.2f
            else -> 0.4f
        }
        return base.copy(
            bassDb = (base.bassDb + genderLowOffset).coerceIn(-3f, 8f),
            warmthAmount = warmthAmount.coerceIn(0f, 0.65f),
            clarityAmount = clarityAmount.coerceIn(0f, 0.70f),
            eqLowDb = (base.eqLowDb + warmthAmount * 2.8f + genderLowOffset * 0.6f).coerceIn(-4f, 6f),
            eqHighDb = (base.eqHighDb + clarityAmount * 3.2f + genderHighOffset).coerceIn(-4f, 7f)
        )
    }

    private fun shiftNaturalPitch(samples: ShortArray, factor: Float): ShortArray {
        if (samples.size < 512 || abs(factor - 1.0f) < 0.03f) return samples
        val customChar = when {
            factor > 1.12f -> VoiceCharacter.WOMAN
            factor < 0.88f -> VoiceCharacter.MAN
            else -> return samples
        }
        return AudioDspProcessor.applyVoiceCharacter(samples, customChar, wetDryMix = 0.45f)
    }

    private fun decodeAudioPartToStudioSamples(bytes: ByteArray, mimeType: String): ShortArray {
        val lowerMime = mimeType.lowercase()
        val isRiff = bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        if (lowerMime.contains("wav") || isRiff) {
            return WavCodec.readWavMonoSamplesFromBytes(bytes)
        }
        if (lowerMime.contains("l16") || lowerMime.contains("pcm") || lowerMime.contains("raw")) {
            val parsedRate = RATE_REGEX.find(lowerMime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24000
            val sampleCount = bytes.size / 2
            val bb = ByteBuffer.wrap(bytes, 0, sampleCount * 2).order(ByteOrder.LITTLE_ENDIAN)
            val mono = ShortArray(sampleCount) { bb.short }
            return if (parsedRate == WavCodec.STUDIO_SAMPLE_RATE) {
                mono
            } else {
                WavCodec.resampleLinear(mono, parsedRate, WavCodec.STUDIO_SAMPLE_RATE)
            }
        }
        val inMemoryWav = WavCodec.readWavMonoSamplesFromBytes(bytes)
        if (inMemoryWav.isNotEmpty()) return inMemoryWav
        val tempFile = File(context.cacheDir, "ai_tts_${System.currentTimeMillis()}.tmp")
        return try {
            tempFile.writeBytes(bytes)
            AudioImporter.decodeWithMediaCodec(tempFile)
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private companion object {
        const val TAG = "AiSpeechEngine"
        const val PRIMARY_TTS_MODEL = "gemini-3.8-flash-tts"
        const val FALLBACK_TTS_MODEL = "gemini-3.8-flash-lite-tts"
        const val DIALECT_REWRITE_TIMEOUT_MS = 4_200L
        const val PRIMARY_TIMEOUT_MS = 12_000L
        const val FALLBACK_TIMEOUT_MS = 24_000L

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
