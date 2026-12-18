package com.example

import com.example.audio.AudioDspProcessor
import com.example.audio.WavCodec
import com.example.model.AudioEffectsConfig
import com.example.model.VoiceCharacter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class AudioDspTest {

    private fun generateSineSamples(freqHz: Float = 220f, durationSec: Float = 0.5f): ShortArray {
        val count = (WavCodec.STUDIO_SAMPLE_RATE * durationSec).roundToInt()
        return ShortArray(count) { i ->
            val v = 0.4f * sin(2.0 * PI * freqHz * i / WavCodec.STUDIO_SAMPLE_RATE).toFloat()
            (v * 32767f).roundToInt().toShort()
        }
    }

    @Test
    fun voiceCharactersPreserveLengthAndProduceValidSignal() {
        val input = generateSineSamples()
        VoiceCharacter.entries.forEach { character ->
            val out = AudioDspProcessor.applyVoiceCharacter(input, character, wetDryMix = 0.85f)
            assertEquals("Length mismatch for $character", input.size, out.size)
            assertTrue("Silent output for $character", out.any { abs(it.toInt()) > 50 })
        }
    }

    @Test
    fun haramReverbAndEffectsProduceCleanOutput() {
        val input = generateSineSamples()
        val presets = listOf(
            AudioEffectsConfig.haramSubtlePreset(),
            AudioEffectsConfig.grandHallPreset(),
            AudioEffectsConfig.warmStudioPreset(),
            AudioEffectsConfig.clearPodcastPreset(),
            AudioEffectsConfig.epicCinemaPreset(),
            AudioEffectsConfig.radioBroadcastPreset(),
            AudioEffectsConfig.spatial3DPreset()
        )
        presets.forEach { cfg ->
            assertTrue("Preset ${cfg.reverbPreset} should report active effects", cfg.hasActiveEffects())
            val out = AudioDspProcessor.applyEffects(input, cfg)
            assertEquals("Length mismatch for ${cfg.reverbPreset}", input.size, out.size)
            assertTrue("Silent output for ${cfg.reverbPreset}", out.any { abs(it.toInt()) > 100 })
        }
    }

    @Test
    fun trimJoinNormalizeAndWavRoundTripWork() {
        val a = generateSineSamples(220f, 0.4f)
        val b = generateSineSamples(330f, 0.4f)

        val trimmed = AudioDspProcessor.trimSamples(a, 0.25f, 0.75f)
        assertTrue(trimmed.size in (a.size / 2 - 20)..(a.size / 2 + 20))

        val joined = AudioDspProcessor.joinSamples(a, b)
        assertTrue(joined.size > a.size && joined.size < a.size + b.size)

        val normalized = AudioDspProcessor.normalizeSamples(a, 0.89f)
        val peakDb = WavCodec.computePeakDbfs(normalized)
        assertTrue("Expected peak near -1 dBFS, got $peakDb", peakDb in -2.5f..0.0f)

        val tmp = File.createTempFile("sada_test", ".wav")
        try {
            WavCodec.writeWavMono(tmp, normalized)
            val decoded = WavCodec.readWavMonoSamples(tmp)
            assertEquals(normalized.size, decoded.size)
            assertEquals(normalized[100], decoded[100])
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun creatorVoiceCatalogIncludesAllDialectsAndStudioVoices() {
        assertEquals(2, com.example.model.TtsCategoryTab.entries.size)

        val studioVoices = com.example.model.CreatorVoiceCatalog.studioProVoices
        assertEquals(14, studioVoices.size)
        assertTrue(studioVoices.any { it.gender == com.example.model.VoiceGender.MALE })
        assertTrue(studioVoices.any { it.gender == com.example.model.VoiceGender.FEMALE })
        assertTrue(studioVoices.any { it.ageGroup == com.example.model.VoiceAgeGroup.ELDER })

        val dialectVoices = com.example.model.CreatorVoiceCatalog.dialectVoices
        assertEquals(44, dialectVoices.size)
        assertTrue(dialectVoices.any { it.ageGroup == com.example.model.VoiceAgeGroup.CHILD })
        assertTrue(dialectVoices.any { it.ageGroup == com.example.model.VoiceAgeGroup.ELDER })
        com.example.model.ArabDialect.entries.forEach { dialect ->
            assertTrue("Missing pronunciationGuide for ${dialect.code}", dialect.pronunciationGuide.isNotBlank())
            assertTrue("Missing signatureVocabulary for ${dialect.code}", dialect.signatureVocabulary.isNotBlank())
            val matches = dialectVoices.filter { it.dialect == dialect }
            assertTrue("Expected at least 2 voices for dialect ${dialect.code}", matches.size >= 2)
            assertTrue("Missing male voice for ${dialect.code}", matches.any { it.gender == com.example.model.VoiceGender.MALE })
            assertTrue("Missing female voice for ${dialect.code}", matches.any { it.gender == com.example.model.VoiceGender.FEMALE })
        }

        val all = com.example.model.CreatorVoiceCatalog.allVoices
        assertEquals(58, all.size)
        assertEquals("Duplicate voice IDs detected", all.size, all.map { it.id }.toSet().size)
        all.forEach { voice ->
            assertTrue("Empty style prompt on ${voice.id}", voice.speakingStylePrompt.isNotBlank())
            assertTrue("Empty sample intro on ${voice.id}", voice.sampleIntroLine.isNotBlank())
            assertTrue("Empty Gemini voice on ${voice.id}", voice.geminiVoiceName.isNotBlank())
        }
        assertEquals("dialect_sa_nawaf", com.example.model.CreatorVoiceCatalog.findById("unknown").id)
    }

    @Test
    fun expressiveTonesDialectsAndStudioRoomsAreConfigured() {
        assertEquals(6, com.example.model.TtsTone.entries.size)
        assertEquals(3, com.example.model.DialectDepth.entries.size)
        assertEquals(5, com.example.model.StudioVoiceRoom.entries.size)
        assertEquals(18, com.example.model.ArabDialect.entries.size)
        assertEquals(2, com.example.model.TtsQualityMode.entries.size)
        assertEquals(3, com.example.model.VoiceAgeGroup.entries.size)
        assertEquals(8, com.example.model.VoiceArchetype.entries.size)
        assertTrue(com.example.model.TtsPersona.MALE.pitchMultiplier < com.example.model.TtsPersona.FEMALE.pitchMultiplier)
    }

    @Test
    fun inMemoryWavBytesDecodeMatchesFileRoundTrip() {
        val a = generateSineSamples(260f, 0.2f)
        val tmp = File.createTempFile("sada_mem_test", ".wav")
        try {
            WavCodec.writeWavMono(tmp, a)
            val bytes = tmp.readBytes()
            val decoded = WavCodec.readWavMonoSamplesFromBytes(bytes)
            assertEquals(a.size, decoded.size)
            assertEquals(a[42], decoded[42])
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun newVoiceCharactersAreConfiguredProperly() {
        assertEquals(10, VoiceCharacter.entries.size)
        assertTrue(VoiceCharacter.CLASSIC_RADIO.radioBandPass)
        assertTrue(VoiceCharacter.ALIEN_SPACE.spatialChorusMix > 0.5f)
        assertTrue(VoiceCharacter.CINEMATIC.pitchFactor < 0.85f)
        assertTrue(VoiceCharacter.CHIPMUNK_FAST.pitchFactor > 1.6f)
    }
}
