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
    fun creatorVoiceCatalogIncludesRequestedMinecraftYouTubersWithValidAvatars() {
        val youTubers = com.example.model.CreatorVoiceCatalog.minecraftYouTubers
        assertEquals("Expected 16 Minecraft YouTubers", 16, youTubers.size)
        val ids = youTubers.map { it.id }.toSet()
        listOf(
            "ury",
            "ameer_slow",
            "mustafa_go",
            "estube_gaming",
            "last_modded",
            "khaled_speed",
            "fozan"
        ).forEach { expectedId ->
            assertTrue("Missing expected creator $expectedId", ids.contains(expectedId))
        }
        youTubers.forEach { creator ->
            assertTrue("Missing YouTube avatar URL for ${creator.id}", creator.avatarUrl.startsWith("https://yt3.googleusercontent.com/"))
            assertTrue("Missing speaking style for ${creator.id}", creator.speakingStylePrompt.isNotBlank())
            assertTrue("Missing sample intro for ${creator.id}", creator.sampleIntroLine.isNotBlank())
        }
        assertEquals(6, com.example.model.CreatorVoiceCatalog.studioProVoices.size)
        assertEquals(22, com.example.model.CreatorVoiceCatalog.allVoices.size)
        assertEquals("ury", com.example.model.CreatorVoiceCatalog.findById("unknown").id)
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
