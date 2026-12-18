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
    MALE(0.95f, 0.78f),
    FEMALE(1.00f, 1.22f),
    CHILD(1.08f, 1.46f),
    NARRATIVE(0.89f, 0.90f),
    NEWS(1.04f, 0.96f)
}

enum class TtsTone(val rateOffset: Float, val pitchOffset: Float) {
    CLEAR(0.0f, 0.0f),
    WARM(-0.07f, -0.05f),
    ENERGETIC(0.08f, 0.06f),
    DOCUMENTARY(-0.10f, -0.08f),
    NEWSCASTER(0.05f, 0.02f),
    WHISPER(-0.12f, -0.04f)
}

enum class VoiceGender(val labelAr: String) {
    MALE("رجالي"),
    FEMALE("نسائي")
}

enum class VoiceAgeGroup(val labelAr: String) {
    CHILD("أطفال"),
    YOUTH("شباب"),
    ELDER("شيبان")
}

enum class VoiceArchetype {
    BOY,
    GIRL,
    YOUNG_MAN,
    YOUNG_WOMAN,
    ELDER_MAN,
    ELDER_WOMAN,
    NARRATOR_PRO,
    HOST_PRO
}

enum class TtsQualityMode(val labelAr: String) {
    FAST("توليد فائق السرعة"),
    STUDIO_HD("جودة استوديو HD")
}

enum class TtsCategoryTab {
    DIALECTS,
    STUDIO
}

enum class DialectDepth(val labelAr: String, val promptDirective: String) {
    LIGHT("خفيفة مفهومة", "بلهجة خفيفة واضحة وسلسة يفهمها جميع العرب مع الحفاظ على الطابع المحلي"),
    BALANCED("أصيلة متزنة", "بلهجة محلية أصيلة واضحة بمفرداتها الشعبية وطريقة نطقها وإيقاعها الخاص"),
    DEEP("عميقة متقنة", "بلهجة محلية عميقة جداً بمفرداتها التراثية والشعبية الدقيقة ومخارجها ومدّها الصوتي الخالص")
}

enum class StudioVoiceRoom(val labelAr: String) {
    DRY("استوديو معزول"),
    PODCAST("بودكاست"),
    CINEMA("سينمائي"),
    HARAM("وقار الحرم"),
    RADIO("إذاعي")
}

enum class ArabDialect(
    val labelAr: String,
    val code: String,
    val pronunciationGuide: String,
    val signatureVocabulary: String
) {
    MSA(
        labelAr = "الفصحى",
        code = "MSA",
        pronunciationGuide = "نطق عربي فصيح سليم المخارج مع ضبط أواخر الكلمات والوقف الطبيعي",
        signatureVocabulary = "مرحباً، أهلاً بكم، أتحدث العربية الفصحى، بكل سرور"
    ),
    SA(
        labelAr = "السعودية",
        code = "SA",
        pronunciationGuide = "مخارج نجدية وحجازية أصيلة، ترقيق الكاف الخفيفة، مدّ طبيعي في نهاية الجمل، ونبرة مجالس هادئة",
        signatureVocabulary = "يا هلا والله، وش أخبارك، الحين، أسولف، زين، طال عمرك، مرّة، كذا"
    ),
    EG(
        labelAr = "مصر",
        code = "EG",
        pronunciationGuide = "جيم قاهرية صلبة (g)، قلب القاف همزة سلسة، كسر حروف المضارعة، وإيقاع قاهري مرح متدفق",
        signatureVocabulary = "إزيك، عامل إيه، النهارده، دلوقتي، أوي، كده، باتكلم، عشان"
    ),
    IQ(
        labelAr = "العراق",
        code = "IQ",
        pronunciationGuide = "نطق أصيل لحرف الـ گ (قاف ثقيلة) والـ چ، إمالة بغدادية دافئة، وتنغيم عراقي عاطفي حنون",
        signatureVocabulary = "هلا والله، شلونكم، أني، أحچي، هسه، وياكم، گاعدين، كلش، شگو ماگو"
    ),
    SY(
        labelAr = "سوريا",
        code = "SY",
        pronunciationGuide = "إمالة دمشقية ناعمة في الألف، تخفيف القاف همزة شامية، ومد موسيقي دافئ مريح",
        signatureVocabulary = "يا مية أهلاً، شو أخباركن، عم إحكي، هلأ، كتير، هيك، مشان، تقبرني"
    ),
    AE(
        labelAr = "الإمارات",
        code = "AE",
        pronunciationGuide = "لهجة خليجية إماراتية رصينة وهادئة مع ياء بديلة للجيم أحياناً وكاف مرققة ووقار إذاعي",
        signatureVocabulary = "مرحباً الساع، شحالك، أرمس، الحين، وايد، الغالي، فالك طيب، السالفة"
    ),
    KW(
        labelAr = "الكويت",
        code = "KW",
        pronunciationGuide = "لهجة كويتية عفوية بنطق الجيم ياءً والـ چاء أحياناً ومد كويتي محبب في آخر الكلمات",
        signatureVocabulary = "شلونكم، قواكم الله، صج، أتحچى، الحين، وايد، شخباركم، عيل"
    ),
    LB(
        labelAr = "لبنان",
        code = "LB",
        pronunciationGuide = "تخفيف القاف، إمالة بيروتية أنيقة وخفيفة، وانسيابية سريعة عصرية دافئة",
        signatureVocabulary = "مرحبا، كيفكن، شو، عم إحكي، هلق، كتير، عنجد، بدّي"
    ),
    JO(
        labelAr = "الأردن",
        code = "JO",
        pronunciationGuide = "قاف عربية واضحة أو گاف أردنية حسب السياق بنبرة عمّانية متزنة واثقة",
        signatureVocabulary = "حيّ الله، كيف حالكم، بحكي، هسا، كثير، شو، زلمة، يسعد مساكم"
    ),
    PS(
        labelAr = "فلسطين",
        code = "PS",
        pronunciationGuide = "نبرة مقدسية أو مدنية دافئة صادقة، تخفيف القاف بلطف، وتشديد حنون على الحروف",
        signatureVocabulary = "يا هلا فيكم، كيفك، بحكي، هلقيت، كتير، إشي، شو، يسعد أوقاتكم"
    ),
    MA(
        labelAr = "المغرب",
        code = "MA",
        pronunciationGuide = "دارجة مغربية بيضاء بتسكين أوائل الكلمات وإيقاع مغاربي مميز وواضح دون تعقيد",
        signatureVocabulary = "لاباس عليك، كنهضر، دابا، بزاف، زوينة، فكاع، مزيان، علاش"
    ),
    DZ(
        labelAr = "الجزائر",
        code = "DZ",
        pronunciationGuide = "لهجة جزائرية عاصمية حماسية واضحة بتشديد الإيقاع ونطق أصيل للكلمات المغاربية",
        signatureVocabulary = "واش راك، خاوتي، نهدر، دروك، بزاف، صحا، كامل، سييني"
    ),
    TN(
        labelAr = "تونس",
        code = "TN",
        pronunciationGuide = "نطق تونسي رشيق بنون المضارع الجمعية (نحكي) وقاف واضحة وتنغيم تونسي محبب",
        signatureVocabulary = "عسلامة، شنية أحوالك، نحكي، برشا، مزيان، توا، على خير، يزي"
    ),
    YE(
        labelAr = "اليمن",
        code = "YE",
        pronunciationGuide = "مخارج عربية أصيلة رخيمة مع قاف صافية وجيم قاسية أحياناً ووقار يماني دافئ",
        signatureVocabulary = "حياكم الله، كيف حالكم، أتهرّج، ذلحين، أشتي، قوي، ما بش، ساع"
    ),
    SD(
        labelAr = "السودان",
        code = "SD",
        pronunciationGuide = "نبرة سودانية سمحة دافئة وبطيئة الإيقاع بمخارج واضحة وبساطة محببة",
        signatureVocabulary = "حبابكم، كيف أخبارك، بتكلم، هسي، شديد، سمح، زول، أها"
    ),
    OM(
        labelAr = "عُمان",
        code = "OM",
        pronunciationGuide = "نطق عُماني هادئ ورزين بقاف واضحة فصيحة المخرج وإيقاع وقور مريح",
        signatureVocabulary = "حياكم الله، مو أخباركم، أرمس، تو، واجد، زين، الغالي، باه"
    ),
    QA(
        labelAr = "قطر",
        code = "QA",
        pronunciationGuide = "لهجة خليجية قطرية فخمة وإعلامية مع گاف خفيفة ووقار حواري هادئ",
        signatureVocabulary = "يا مرحبا ومسهلا، شخباركم، أسولف، الحين، وايد، فديتكم، حياكم"
    ),
    BH(
        labelAr = "البحرين",
        code = "BH",
        pronunciationGuide = "نبرة بحرينية ناعمة وودودة بتخفيف الجيم والـ گاف وإيقاع خليجي لطيف",
        signatureVocabulary = "يا هلا، شلونكم، أتحچى، الحين، وايد، صج، الله يسلمك، يبه"
    )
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
