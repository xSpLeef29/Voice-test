package com.example.model

enum class StudioTab(val route: String) {
    HOME("home"),
    RECORD("record"),
    VOICE_CHANGER("voice_changer"),
    TTS("tts"),
    EFFECTS("effects"),
    LIBRARY("library")
}

enum class ClipSourceType {
    RECORDED,
    IMPORTED,
    TTS,
    PROCESSED
}

enum class VoiceCharacter(
    val id: String,
    val pitchFactor: Float,
    val formantPresenceDb: Float,
    val lowShelfDb: Float,
    val ringModHz: Float,
    val driveAmount: Float,
    val subOctaveMix: Float,
    val radioBandPass: Boolean = false,
    val spatialChorusMix: Float = 0f
) {
    ORIGINAL("original", 1.00f, 0f, 0f, 0f, 0f, 0f),
    WOMAN("woman", 1.28f, 3.0f, -2.5f, 0f, 0f, 0f),
    CHILD("child", 1.52f, 4.0f, -4.0f, 0f, 0f, 0f),
    MAN("man", 0.80f, 1.5f, 4.5f, 0f, 0.08f, 0f),
    CINEMATIC("cinematic", 0.76f, 3.2f, 6.0f, 0f, 0.14f, 0.14f, spatialChorusMix = 0.18f),
    CLASSIC_RADIO("classic_radio", 1.00f, 5.5f, -6.0f, 0f, 0.28f, 0f, radioBandPass = true),
    ALIEN_SPACE("alien_space", 1.12f, 2.0f, 1.5f, 36f, 0.12f, 0.10f, spatialChorusMix = 0.65f),
    CHIPMUNK_FAST("chipmunk_fast", 1.72f, 4.5f, -5.0f, 0f, 0f, 0f),
    ROBOT("robot", 0.96f, 2.5f, -1.5f, 82f, 0.18f, 0f),
    MONSTER("monster", 0.62f, -1.0f, 6.0f, 0f, 0.34f, 0.28f)
}

enum class TtsPersona(val rateMultiplier: Float, val pitchMultiplier: Float) {
    MALE(0.95f, 0.82f),
    FEMALE(1.00f, 1.18f),
    CHILD(1.08f, 1.42f),
    NARRATIVE(0.88f, 0.95f),
    NEWS(1.06f, 1.02f)
}

enum class TtsTone(val rateOffset: Float, val pitchOffset: Float) {
    CLEAR(0.0f, 0.0f),
    WARM(-0.07f, -0.05f),
    ENERGETIC(0.08f, 0.06f)
}

enum class AcousticHallPreset {
    NONE,
    HARAM_SUBTLE,
    GRAND_HALL,
    WARM_STUDIO,
    CLEAR_PODCAST,
    EPIC_CINEMA,
    RADIO_BROADCAST,
    SPATIAL_3D
}

data class AudioEffectsConfig(
    val bassDb: Float = 0f,
    val bodyAmount: Float = 0f,
    val compressionAmount: Float = 0f,
    val reverbPreset: AcousticHallPreset = AcousticHallPreset.NONE,
    val reverbMix: Float = 0f,
    val reverbDecaySec: Float = 1.4f,
    val eqLowDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val warmthAmount: Float = 0f,
    val clarityAmount: Float = 0f,
    val echoAmount: Float = 0f,
    val spatialAmount: Float = 0f
) {
    fun hasActiveEffects(): Boolean {
        return bassDb != 0f ||
            bodyAmount > 0.01f ||
            compressionAmount > 0.01f ||
            reverbMix > 0.01f ||
            eqLowDb != 0f ||
            eqMidDb != 0f ||
            eqHighDb != 0f ||
            warmthAmount > 0.01f ||
            clarityAmount > 0.01f ||
            echoAmount > 0.01f ||
            spatialAmount > 0.01f
    }

    companion object {
        fun haramSubtlePreset() = AudioEffectsConfig(
            bassDb = 2.0f,
            bodyAmount = 0.25f,
            compressionAmount = 0.30f,
            reverbPreset = AcousticHallPreset.HARAM_SUBTLE,
            reverbMix = 0.24f,
            reverbDecaySec = 1.85f,
            eqLowDb = 1.0f,
            eqMidDb = 1.5f,
            eqHighDb = 2.5f,
            warmthAmount = 0.22f,
            clarityAmount = 0.42f,
            echoAmount = 0.08f,
            spatialAmount = 0.12f
        )

        fun grandHallPreset() = AudioEffectsConfig(
            bassDb = 2.5f,
            bodyAmount = 0.30f,
            compressionAmount = 0.25f,
            reverbPreset = AcousticHallPreset.GRAND_HALL,
            reverbMix = 0.38f,
            reverbDecaySec = 2.4f,
            eqLowDb = 1.5f,
            eqMidDb = 0.5f,
            eqHighDb = 1.5f,
            warmthAmount = 0.20f,
            clarityAmount = 0.30f,
            echoAmount = 0.14f,
            spatialAmount = 0.24f
        )

        fun warmStudioPreset() = AudioEffectsConfig(
            bassDb = 3.5f,
            bodyAmount = 0.45f,
            compressionAmount = 0.45f,
            reverbPreset = AcousticHallPreset.WARM_STUDIO,
            reverbMix = 0.10f,
            reverbDecaySec = 0.7f,
            eqLowDb = 2.0f,
            eqMidDb = 1.0f,
            eqHighDb = 2.0f,
            warmthAmount = 0.48f,
            clarityAmount = 0.35f,
            echoAmount = 0f,
            spatialAmount = 0.10f
        )

        fun clearPodcastPreset() = AudioEffectsConfig(
            bassDb = 1.5f,
            bodyAmount = 0.20f,
            compressionAmount = 0.55f,
            reverbPreset = AcousticHallPreset.CLEAR_PODCAST,
            reverbMix = 0.04f,
            reverbDecaySec = 0.45f,
            eqLowDb = -1.0f,
            eqMidDb = 2.5f,
            eqHighDb = 4.0f,
            warmthAmount = 0.15f,
            clarityAmount = 0.65f,
            echoAmount = 0f,
            spatialAmount = 0.05f
        )

        fun epicCinemaPreset() = AudioEffectsConfig(
            bassDb = 6.0f,
            bodyAmount = 0.58f,
            compressionAmount = 0.60f,
            reverbPreset = AcousticHallPreset.EPIC_CINEMA,
            reverbMix = 0.26f,
            reverbDecaySec = 2.2f,
            eqLowDb = 3.5f,
            eqMidDb = -0.5f,
            eqHighDb = 3.5f,
            warmthAmount = 0.38f,
            clarityAmount = 0.52f,
            echoAmount = 0.12f,
            spatialAmount = 0.36f
        )

        fun radioBroadcastPreset() = AudioEffectsConfig(
            bassDb = 4.0f,
            bodyAmount = 0.50f,
            compressionAmount = 0.78f,
            reverbPreset = AcousticHallPreset.RADIO_BROADCAST,
            reverbMix = 0.03f,
            reverbDecaySec = 0.4f,
            eqLowDb = 2.5f,
            eqMidDb = 3.0f,
            eqHighDb = 3.5f,
            warmthAmount = 0.52f,
            clarityAmount = 0.62f,
            echoAmount = 0f,
            spatialAmount = 0f
        )

        fun spatial3DPreset() = AudioEffectsConfig(
            bassDb = 2.5f,
            bodyAmount = 0.28f,
            compressionAmount = 0.35f,
            reverbPreset = AcousticHallPreset.SPATIAL_3D,
            reverbMix = 0.22f,
            reverbDecaySec = 1.5f,
            eqLowDb = 1.0f,
            eqMidDb = 1.0f,
            eqHighDb = 3.8f,
            warmthAmount = 0.24f,
            clarityAmount = 0.55f,
            echoAmount = 0.18f,
            spatialAmount = 0.72f
        )
    }
}

data class AudioMarker(
    val id: Long,
    val timestampMs: Long,
    val label: String
)

data class AudioClip(
    val id: Long = 0,
    val title: String,
    val filePath: String,
    val durationMs: Long,
    val sourceType: ClipSourceType,
    val sampleRate: Int = 44100,
    val waveformPeaks: List<Float> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val markers: List<AudioMarker> = emptyList()
)

enum class RecordingPhase {
    IDLE,
    RECORDING,
    PAUSED,
    COMPLETED
}
