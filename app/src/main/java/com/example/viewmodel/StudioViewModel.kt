package com.example.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AiSpeechEngine
import com.example.audio.AudioDspProcessor
import com.example.audio.AudioImporter
import com.example.audio.StudioAudioPlayer
import com.example.audio.StudioAudioRecorder
import com.example.audio.TtsStudioEngine
import com.example.audio.WavCodec
import com.example.data.AppDatabase
import com.example.data.AudioLibraryRepository
import com.example.data.FirestoreStudioRepository
import com.example.data.UserProfile
import com.example.data.VoiceProjectRecord
import com.example.model.AcousticHallPreset
import com.example.model.ArabDialect
import com.example.model.AudioClip
import com.example.model.AudioEffectsConfig
import com.example.model.AudioMarker
import com.example.model.ClipSourceType
import com.example.model.CreatorVoiceCatalog
import com.example.model.CreatorVoiceProfile
import com.example.model.DialectDepth
import com.example.model.RecordingPhase
import com.example.model.StudioTab
import com.example.model.StudioVoiceRoom
import com.example.model.TtsCategoryTab
import com.example.model.TtsQualityMode
import com.example.model.TtsTone
import com.example.model.VoiceAgeGroup
import com.example.model.VoiceCharacter
import com.example.model.VoiceGender
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class StudioUiState(
    val activeTab: StudioTab = StudioTab.HOME,
    val activeClip: AudioClip? = null,
    val noiseReductionEnabled: Boolean = true,
    val sessionMarkers: List<AudioMarker> = emptyList(),
    val isImporting: Boolean = false,
    // Cloud User Profile & Recent Cloud Scripts
    val userProfile: UserProfile? = null,
    val cloudProjects: List<VoiceProjectRecord> = emptyList(),
    // Voice Changer
    val selectedVoiceCharacter: VoiceCharacter = VoiceCharacter.WOMAN,
    val voiceWetDryMix: Float = 0.85f,
    val isProcessingVoice: Boolean = false,
    val voicePreviewReady: Boolean = false,
    // TTS & AI Dialects Studio
    val ttsText: String = "",
    val selectedCreator: CreatorVoiceProfile = CreatorVoiceCatalog.dialectVoices.first(),
    val ttsCategoryTab: TtsCategoryTab = TtsCategoryTab.DIALECTS,
    val ttsGenderFilter: VoiceGender? = null,
    val ttsAgeFilter: VoiceAgeGroup? = null,
    val ttsDialectFilter: ArabDialect? = null,
    val ttsDialectDepth: DialectDepth = DialectDepth.BALANCED,
    val ttsStudioRoom: StudioVoiceRoom = StudioVoiceRoom.DRY,
    val ttsQualityMode: TtsQualityMode = TtsQualityMode.FAST,
    val ttsWarmthBoost: Float = (CreatorVoiceCatalog.dialectVoices.first().warmthBoostDb / 10f).coerceIn(0f, 0.65f),
    val ttsClarityBoost: Float = (CreatorVoiceCatalog.dialectVoices.first().clarityBoostDb / 10f).coerceIn(0f, 0.70f),
    val useCloudAiVoice: Boolean = true,
    val ttsTone: TtsTone = TtsTone.CLEAR,
    val ttsRate: Float = CreatorVoiceCatalog.dialectVoices.first().defaultRate,
    val ttsPitch: Float = CreatorVoiceCatalog.dialectVoices.first().defaultPitch,
    val isGeneratingTts: Boolean = false,
    val isGeneratingAiScript: Boolean = false,
    val previewingCreatorId: String? = null,
    val previewLoadingCreatorId: String? = null,
    val aiTtsError: String? = null,
    val lastGeneratedTtsClip: AudioClip? = null,
    // Audio Effects
    val effectsConfig: AudioEffectsConfig = AudioEffectsConfig(),
    val isProcessingEffects: Boolean = false,
    // Extra Tools
    val trimStartFraction: Float = 0.0f,
    val trimEndFraction: Float = 1.0f,
    val joinSecondClip: AudioClip? = null,
    val isToolBusy: Boolean = false,
    val lastNormalizeInfo: String? = null,
    // Feedback banner/snackbar
    val statusMessage: String? = null,
    val isErrorStatus: Boolean = false
)

class StudioViewModel(
    private val appContext: Context,
    private val currentUserId: String,
    private val firestoreRepo: FirestoreStudioRepository?
) : ViewModel() {

    companion object {
        const val GUEST_USER_ID = "guest_local_session"
    }

    private val isCloudAuthenticated: Boolean
        get() = firestoreRepo != null && currentUserId != GUEST_USER_ID

    private val database = AppDatabase.getInstance(appContext)
    private val repository = AudioLibraryRepository(database.audioClipDao())

    val recorder = StudioAudioRecorder(viewModelScope)
    val player = StudioAudioPlayer(viewModelScope)
    val ttsEngine = TtsStudioEngine(appContext)
    private val aiSpeechEngine = AiSpeechEngine(appContext)

    val libraryClips: StateFlow<List<AudioClip>> = repository.clips.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val recordingPhase: StateFlow<RecordingPhase> = recorder.phase
    val recordingElapsedMs: StateFlow<Long> = recorder.elapsedMs
    val liveRecSpectrum: StateFlow<List<Float>> = recorder.liveSpectrum
    val liveRecAmplitude: StateFlow<Float> = recorder.liveAmplitude

    val isPlaying: StateFlow<Boolean> = player.isPlaying
    val playbackPositionMs: StateFlow<Long> = player.positionMs
    val playbackDurationMs: StateFlow<Long> = player.durationMs
    val playbackSpectrum: StateFlow<List<Float>> = player.playbackSpectrum
    val isComparingOriginal: StateFlow<Boolean> = player.isComparingOriginal

    val ttsReady: StateFlow<Boolean> = ttsEngine.isReady

    private var activeOriginalSamples: ShortArray = ShortArray(0)
    private var activeProcessedSamples: ShortArray = ShortArray(0)
    private var dspDebounceJob: Job? = null
    private var previewJob: Job? = null
    private var hasAppliedSavedCreator = false

    private val audioDir: File
        get() = File(appContext.filesDir, "audio").apply { mkdirs() }

    private val previewCacheDir: File
        get() = File(appContext.cacheDir, "voice_previews").apply { mkdirs() }

    private val previewMemoryCache = ConcurrentHashMap<String, ShortArray>()

    init {
        viewModelScope.launch {
            player.isPlaying.collect { playing ->
                if (!playing && _uiState.value.previewingCreatorId != null) {
                    _uiState.value = _uiState.value.copy(previewingCreatorId = null)
                }
            }
        }
        val repo = firestoreRepo
        if (repo != null && currentUserId != GUEST_USER_ID) {
            viewModelScope.launch {
                val currentUser = Firebase.auth.currentUser
                if (currentUser != null && currentUser.uid == currentUserId) {
                    repo.syncSignedInProfile(currentUser)
                }
            }
            viewModelScope.launch {
                repo.observeUserProfile(currentUserId)
                    .catch { error ->
                        if (error is CancellationException) throw error
                    }
                    .collect { profile ->
                        _uiState.value = _uiState.value.copy(userProfile = profile)
                        val favId = profile?.favoriteCreatorId
                        if (!hasAppliedSavedCreator && !favId.isNullOrBlank()) {
                            hasAppliedSavedCreator = true
                            val creator = CreatorVoiceCatalog.findById(favId)
                            val tab = if (creator.isDialectVoice) {
                                TtsCategoryTab.DIALECTS
                            } else {
                                TtsCategoryTab.STUDIO
                            }
                            _uiState.value = _uiState.value.copy(
                                selectedCreator = creator,
                                ttsCategoryTab = tab,
                                ttsRate = creator.defaultRate,
                                ttsPitch = creator.defaultPitch,
                                ttsWarmthBoost = (creator.warmthBoostDb / 10f).coerceIn(0f, 0.65f),
                                ttsClarityBoost = (creator.clarityBoostDb / 10f).coerceIn(0f, 0.70f)
                            )
                        }
                    }
            }
            viewModelScope.launch {
                repo.observeVoiceProjects(currentUserId)
                    .catch { error ->
                        if (error is CancellationException) throw error
                    }
                    .collect { projects ->
                        _uiState.value = _uiState.value.copy(cloudProjects = projects)
                    }
            }
        }
    }

    private fun newAudioFile(prefix: String, ext: String = "wav"): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(audioDir, "${prefix}_${stamp}_${System.currentTimeMillis() % 1000}.$ext")
    }

    fun selectTab(tab: StudioTab) {
        if (_uiState.value.activeTab == tab) return
        _uiState.value = _uiState.value.copy(activeTab = tab)
        when (tab) {
            StudioTab.VOICE_CHANGER -> {
                player.setCompareOriginal(false)
                recomputeVoiceChangerAsync(autoPlay = false)
            }
            StudioTab.EFFECTS -> {
                recomputeEffectsAsync()
            }
            else -> {
                player.setCompareOriginal(false)
                if (activeOriginalSamples.isNotEmpty()) {
                    player.updateProcessedBufferInPlace(activeOriginalSamples)
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null, isErrorStatus = false)
    }

    private fun postStatus(message: String, isError: Boolean = false) {
        _uiState.value = _uiState.value.copy(statusMessage = message, isErrorStatus = isError)
    }

    fun stopAllAudioForSignOut() {
        player.stop()
        if (recorder.phase.value == RecordingPhase.RECORDING || recorder.phase.value == RecordingPhase.PAUSED) {
            recorder.discard()
        }
    }

    // --- Screen 1: Record & Import ---

    fun toggleNoiseReduction(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(noiseReductionEnabled = enabled)
    }

    fun startRecording() {
        player.stop()
        _uiState.value = _uiState.value.copy(sessionMarkers = emptyList())
        val started = recorder.startRecording()
        if (!started) {
            postStatus("تعذر تشغيل الميكروفون. تحقق من أذونات الصوت.", isError = true)
        }
    }

    fun pauseRecording() = recorder.pauseRecording()

    fun resumeRecording() = recorder.resumeRecording()

    fun discardRecording() {
        recorder.discard()
        _uiState.value = _uiState.value.copy(sessionMarkers = emptyList())
    }

    fun addRecordingMarker() {
        val ts = if (recorder.phase.value == RecordingPhase.RECORDING || recorder.phase.value == RecordingPhase.PAUSED) {
            recorder.elapsedMs.value
        } else {
            player.positionMs.value
        }
        val current = _uiState.value.sessionMarkers
        val marker = AudioMarker(
            id = System.currentTimeMillis(),
            timestampMs = ts,
            label = "علامة ${current.size + 1}"
        )
        _uiState.value = _uiState.value.copy(sessionMarkers = current + marker)
    }

    fun stopAndSaveRecording() {
        viewModelScope.launch {
            val file = newAudioFile("rec")
            val applyNr = _uiState.value.noiseReductionEnabled
            val result = recorder.stopAndSave(file, applyNr)
            if (result == null) {
                postStatus("التسجيل قصير جداً أو فارغ", isError = true)
                return@launch
            }
            val count = libraryClips.value.size + 1
            val clip = AudioClip(
                title = "تسجيل صوتي #$count",
                filePath = result.wavFile.absolutePath,
                durationMs = result.durationMs,
                sourceType = ClipSourceType.RECORDED,
                waveformPeaks = result.waveformPeaks,
                markers = _uiState.value.sessionMarkers
            )
            val id = repository.insertClip(clip)
            val savedClip = clip.copy(id = id)
            setActiveClip(savedClip)
            postStatus("تم حفظ التسجيل في المكتبة بنجاح")
        }
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            player.stop()
            _uiState.value = _uiState.value.copy(isImporting = true)
            try {
                val dest = newAudioFile("import")
                val res = AudioImporter.importFromUri(appContext, uri, dest)
                val clip = AudioClip(
                    title = res.displayName,
                    filePath = res.wavFile.absolutePath,
                    durationMs = res.durationMs,
                    sourceType = ClipSourceType.IMPORTED,
                    waveformPeaks = res.waveformPeaks
                )
                val id = repository.insertClip(clip)
                val saved = clip.copy(id = id)
                setActiveClip(saved)
                postStatus("تم استيراد «${saved.title}» بنجاح")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                postStatus(e.message ?: "تعذر استيراد الملف الصوتي", isError = true)
            } finally {
                _uiState.value = _uiState.value.copy(isImporting = false)
            }
        }
    }

    fun setActiveClip(
        clip: AudioClip,
        navigateTo: StudioTab? = null,
        autoPlay: Boolean = false
    ) {
        viewModelScope.launch {
            val samples = withContext(Dispatchers.IO) {
                WavCodec.readWavMonoSamples(File(clip.filePath))
            }
            if (samples.isEmpty()) {
                postStatus("تعذر قراءة بيانات الملف الصوتي", isError = true)
                return@launch
            }
            activeOriginalSamples = samples
            activeProcessedSamples = samples
            player.loadBuffers(samples, samples)
            player.setCompareOriginal(false)
            _uiState.value = _uiState.value.copy(
                activeClip = clip,
                trimStartFraction = 0f,
                trimEndFraction = 1f,
                lastNormalizeInfo = null,
                voicePreviewReady = false
            )
            if (navigateTo != null) {
                selectTab(navigateTo)
            } else if (_uiState.value.activeTab == StudioTab.VOICE_CHANGER) {
                recomputeVoiceChangerAsync(autoPlay = autoPlay)
            } else if (_uiState.value.activeTab == StudioTab.EFFECTS) {
                recomputeEffectsAsync()
                if (autoPlay) player.play()
            } else if (autoPlay) {
                player.play()
            }
        }
    }

    // --- Screen 2: Voice Changer ---

    fun selectVoiceCharacter(character: VoiceCharacter) {
        _uiState.value = _uiState.value.copy(selectedVoiceCharacter = character)
        recomputeVoiceChangerAsync(autoPlay = false)
    }

    fun updateVoiceWetDry(mix: Float) {
        _uiState.value = _uiState.value.copy(voiceWetDryMix = mix.coerceIn(0f, 1f))
        recomputeVoiceChangerAsync(autoPlay = false)
    }

    fun previewVoiceChanger() {
        if (activeOriginalSamples.isEmpty()) {
            postStatus("سجّل أو استورد صوتاً أولاً للمعاينة", isError = true)
            return
        }
        if (player.isPlaying.value) {
            player.pause()
            return
        }
        recomputeVoiceChangerAsync(autoPlay = true)
    }

    private fun recomputeVoiceChangerAsync(autoPlay: Boolean) {
        if (activeOriginalSamples.isEmpty()) return
        dspDebounceJob?.cancel()
        dspDebounceJob = viewModelScope.launch {
            if (!autoPlay) delay(180L)
            _uiState.value = _uiState.value.copy(isProcessingVoice = true)
            val char = _uiState.value.selectedVoiceCharacter
            val mix = _uiState.value.voiceWetDryMix
            val processed = withContext(Dispatchers.Default) {
                AudioDspProcessor.applyVoiceCharacter(activeOriginalSamples, char, mix)
            }
            activeProcessedSamples = processed
            player.setCompareOriginal(false)
            player.updateProcessedBufferInPlace(processed)
            _uiState.value = _uiState.value.copy(
                isProcessingVoice = false,
                voicePreviewReady = true
            )
            if (autoPlay) {
                player.seekToFraction(0f)
                player.play()
            }
        }
    }

    fun saveVoiceChangedClip(sendToEffects: Boolean = false) {
        val baseClip = _uiState.value.activeClip
        if (baseClip == null || activeProcessedSamples.isEmpty()) {
            postStatus("لا يوجد صوت معالج للحفظ", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingVoice = true)
            val char = _uiState.value.selectedVoiceCharacter
            val mix = _uiState.value.voiceWetDryMix
            val samplesToSave = withContext(Dispatchers.Default) {
                AudioDspProcessor.applyVoiceCharacter(activeOriginalSamples, char, mix)
            }
            val dest = newAudioFile("vc")
            val peaks = withContext(Dispatchers.IO) {
                WavCodec.writeWavMono(dest, samplesToSave)
                WavCodec.computeWaveformPeaks(samplesToSave)
            }
            val charName = when (char) {
                VoiceCharacter.ORIGINAL -> "طبيعي"
                VoiceCharacter.WOMAN -> "امرأة"
                VoiceCharacter.CHILD -> "طفل"
                VoiceCharacter.MAN -> "رجل"
                VoiceCharacter.ROBOT -> "روبوت"
                VoiceCharacter.MONSTER -> "وحش"
                VoiceCharacter.CINEMATIC -> "سينمائي"
                VoiceCharacter.CLASSIC_RADIO -> "راديو كلاسيك"
                VoiceCharacter.ALIEN_SPACE -> "كائن فضائي"
                VoiceCharacter.CHIPMUNK_FAST -> "سريع مرح"
            }
            val newClip = AudioClip(
                title = "${baseClip.title} ($charName)",
                filePath = dest.absolutePath,
                durationMs = WavCodec.durationMsForSamples(samplesToSave.size),
                sourceType = ClipSourceType.PROCESSED,
                waveformPeaks = peaks
            )
            val id = repository.insertClip(newClip)
            val saved = newClip.copy(id = id)
            _uiState.value = _uiState.value.copy(isProcessingVoice = false)
            setActiveClip(saved, navigateTo = if (sendToEffects) StudioTab.EFFECTS else null)
            postStatus("تم حفظ الصوت المعدّل «${saved.title}»")
        }
    }

    // --- Screen 3: Realistic AI Dialects & Studio ---

    fun updateTtsText(text: String) {
        _uiState.value = _uiState.value.copy(ttsText = text, aiTtsError = null)
    }

    fun selectTtsCategoryTab(tab: TtsCategoryTab) {
        val current = _uiState.value
        if (current.ttsCategoryTab == tab) return
        val nextRoster = when (tab) {
            TtsCategoryTab.DIALECTS -> CreatorVoiceCatalog.dialectVoices
            TtsCategoryTab.STUDIO -> CreatorVoiceCatalog.studioProVoices
        }
        val nextCreator = if (nextRoster.any { it.id == current.selectedCreator.id }) {
            current.selectedCreator
        } else {
            nextRoster.first()
        }
        _uiState.value = current.copy(
            ttsCategoryTab = tab,
            selectedCreator = nextCreator,
            ttsRate = nextCreator.defaultRate,
            ttsPitch = nextCreator.defaultPitch,
            ttsWarmthBoost = (nextCreator.warmthBoostDb / 10f).coerceIn(0f, 0.65f),
            ttsClarityBoost = (nextCreator.clarityBoostDb / 10f).coerceIn(0f, 0.70f),
            aiTtsError = null
        )
    }

    fun setTtsGenderFilter(gender: VoiceGender?) {
        _uiState.value = _uiState.value.copy(ttsGenderFilter = gender)
    }

    fun setTtsAgeFilter(ageGroup: VoiceAgeGroup?) {
        _uiState.value = _uiState.value.copy(ttsAgeFilter = ageGroup)
    }

    fun setTtsQualityMode(mode: TtsQualityMode) {
        _uiState.value = _uiState.value.copy(ttsQualityMode = mode)
    }

    fun applyQuickScriptTemplate(templateKey: String) {
        val creator = _uiState.value.selectedCreator
        val text = when (templateKey) {
            "ad" -> "عرض استثنائي لفترة محدودة! جودة لا تضاهى وتجربة صُممت خصيصاً لك. اطلب الآن واصنع الفرق."
            "story" -> "في تلك الليلة الهادئة، لم يكن أحد يعلم أن الصوت القادم من بعيد سيغيّر مسار الحكاية إلى الأبد..."
            "youtube" -> "أهلاً بكم جميعاً في فيديو جديد ومميز! اليوم بنعيش تجربة غير عادية ومليئة بالمفاجآت، خلونا نبدأ!"
            "eid" -> "كل عام وأنتم بألف خير وصحة وسعادة، أعاده الله عليكم وعلى أحبابكم باليمن والبركات!"
            else -> creator.sampleIntroLine
        }
        _uiState.value = _uiState.value.copy(ttsText = text, aiTtsError = null)
    }

    fun setTtsDialectFilter(dialect: ArabDialect?) {
        val current = _uiState.value
        val nextDialect = if (current.ttsDialectFilter == dialect) null else dialect
        val matching = CreatorVoiceCatalog.dialectVoices.filter { v ->
            (nextDialect == null || v.dialect == nextDialect) &&
                (current.ttsGenderFilter == null || v.gender == current.ttsGenderFilter) &&
                (current.ttsAgeFilter == null || v.ageGroup == current.ttsAgeFilter)
        }
        val updatedCreator = if (
            current.ttsCategoryTab == TtsCategoryTab.DIALECTS &&
            matching.isNotEmpty() &&
            matching.none { it.id == current.selectedCreator.id }
        ) {
            matching.first()
        } else {
            current.selectedCreator
        }
        _uiState.value = current.copy(
            ttsDialectFilter = nextDialect,
            selectedCreator = updatedCreator,
            ttsRate = updatedCreator.defaultRate,
            ttsPitch = updatedCreator.defaultPitch,
            ttsWarmthBoost = (updatedCreator.warmthBoostDb / 10f).coerceIn(0f, 0.65f),
            ttsClarityBoost = (updatedCreator.clarityBoostDb / 10f).coerceIn(0f, 0.70f)
        )
    }

    fun setTtsDialectDepth(depth: DialectDepth) {
        _uiState.value = _uiState.value.copy(ttsDialectDepth = depth)
    }

    fun setTtsStudioRoom(room: StudioVoiceRoom) {
        _uiState.value = _uiState.value.copy(ttsStudioRoom = room)
    }

    fun updateTtsWarmth(warmth: Float) {
        _uiState.value = _uiState.value.copy(ttsWarmthBoost = warmth.coerceIn(0f, 0.65f))
    }

    fun updateTtsClarity(clarity: Float) {
        _uiState.value = _uiState.value.copy(ttsClarityBoost = clarity.coerceIn(0f, 0.70f))
    }

    fun resetTtsTuning() {
        val creator = _uiState.value.selectedCreator
        _uiState.value = _uiState.value.copy(
            ttsTone = TtsTone.CLEAR,
            ttsDialectDepth = DialectDepth.BALANCED,
            ttsStudioRoom = StudioVoiceRoom.DRY,
            ttsRate = creator.defaultRate,
            ttsPitch = creator.defaultPitch,
            ttsWarmthBoost = (creator.warmthBoostDb / 10f).coerceIn(0f, 0.65f),
            ttsClarityBoost = (creator.clarityBoostDb / 10f).coerceIn(0f, 0.70f)
        )
        postStatus("تمت استعادة الإعدادات المثالية لصوت ${creator.displayName}")
    }

    fun toggleCloudAiVoice(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(useCloudAiVoice = enabled, aiTtsError = null)
    }

    fun selectCreator(creator: CreatorVoiceProfile) {
        hasAppliedSavedCreator = true
        val tab = if (creator.isDialectVoice) {
            TtsCategoryTab.DIALECTS
        } else {
            TtsCategoryTab.STUDIO
        }
        _uiState.value = _uiState.value.copy(
            selectedCreator = creator,
            ttsCategoryTab = tab,
            ttsRate = creator.defaultRate,
            ttsPitch = creator.defaultPitch,
            ttsWarmthBoost = (creator.warmthBoostDb / 10f).coerceIn(0f, 0.65f),
            ttsClarityBoost = (creator.clarityBoostDb / 10f).coerceIn(0f, 0.70f),
            aiTtsError = null
        )
        if (isCloudAuthenticated) {
            val repo = firestoreRepo
            viewModelScope.launch {
                repo?.updateFavoriteCreator(currentUserId, creator.id)
            }
        }
    }

    fun selectTtsTone(tone: TtsTone) {
        _uiState.value = _uiState.value.copy(ttsTone = tone)
    }

    fun updateTtsRate(rate: Float) {
        _uiState.value = _uiState.value.copy(ttsRate = rate.coerceIn(0.7f, 1.5f))
    }

    fun updateTtsPitch(pitch: Float) {
        _uiState.value = _uiState.value.copy(ttsPitch = pitch.coerceIn(0.75f, 1.35f))
    }

    fun previewVoice(creator: CreatorVoiceProfile) {
        val current = _uiState.value
        if (current.previewingCreatorId == creator.id && player.isPlaying.value) {
            previewJob?.cancel()
            player.pause()
            _uiState.value = current.copy(previewingCreatorId = null, previewLoadingCreatorId = null)
            return
        }
        if (current.previewLoadingCreatorId == creator.id) return

        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            player.stop()
            selectCreator(creator)
            val useAi = _uiState.value.useCloudAiVoice
            val modeKey = if (useAi) "ai" else "local"
            val cacheKey = "${creator.id}_${modeKey}_v2"

            // 1. Instant < 2ms RAM hit
            val ramSamples = previewMemoryCache[cacheKey]
            if (ramSamples != null && ramSamples.isNotEmpty()) {
                activeOriginalSamples = ramSamples
                activeProcessedSamples = ramSamples
                player.loadBuffers(ramSamples, ramSamples)
                player.setCompareOriginal(false)
                _uiState.value = _uiState.value.copy(
                    previewLoadingCreatorId = null,
                    previewingCreatorId = creator.id
                )
                player.play()
                return@launch
            }

            _uiState.value = _uiState.value.copy(
                previewLoadingCreatorId = creator.id,
                previewingCreatorId = null,
                aiTtsError = null
            )

            val cachedFile = File(previewCacheDir, "$cacheKey.wav")
            val cachedSamples = if (cachedFile.exists() && cachedFile.length() > 1000L) {
                withContext(Dispatchers.IO) { WavCodec.readWavMonoSamples(cachedFile) }
            } else {
                ShortArray(0)
            }

            val samplesResult: Result<ShortArray> = if (cachedSamples.isNotEmpty()) {
                Result.success(cachedSamples)
            } else {
                synthesizePreviewFile(creator, cachedFile, useAi).mapCatching { res ->
                    withContext(Dispatchers.IO) { WavCodec.readWavMonoSamples(res.wavFile) }
                }
            }

            samplesResult.onSuccess { samples ->
                if (samples.isEmpty()) {
                    _uiState.value = _uiState.value.copy(previewLoadingCreatorId = null)
                    postStatus("تعذر تشغيل المعاينة الصوتية", isError = true)
                    return@onSuccess
                }
                previewMemoryCache[cacheKey] = samples
                activeOriginalSamples = samples
                activeProcessedSamples = samples
                player.loadBuffers(samples, samples)
                player.setCompareOriginal(false)
                _uiState.value = _uiState.value.copy(
                    previewLoadingCreatorId = null,
                    previewingCreatorId = creator.id
                )
                player.play()
            }.onFailure { err ->
                val msg = err.message ?: "تعذر معاينة الصوت"
                _uiState.value = _uiState.value.copy(
                    previewLoadingCreatorId = null,
                    previewingCreatorId = null,
                    aiTtsError = msg
                )
                postStatus(msg, isError = true)
            }
        }
    }

    private suspend fun synthesizePreviewFile(
        creator: CreatorVoiceProfile,
        destFile: File,
        useAi: Boolean
    ): Result<com.example.audio.TtsSynthesisResult> {
        return if (useAi) {
            aiSpeechEngine.generateRealisticSpeech(
                text = creator.sampleIntroLine,
                creator = creator,
                tone = _uiState.value.ttsTone,
                userRate = creator.defaultRate,
                userPitch = creator.defaultPitch,
                destWavFile = destFile,
                dialectDepth = _uiState.value.ttsDialectDepth,
                warmthAmount = (creator.warmthBoostDb / 10f).coerceIn(0f, 0.55f),
                clarityAmount = (creator.clarityBoostDb / 10f).coerceIn(0f, 0.60f),
                studioRoom = _uiState.value.ttsStudioRoom,
                qualityMode = TtsQualityMode.FAST,
                isPreview = true
            )
        } else {
            ttsEngine.synthesizeToStudioWav(
                text = creator.sampleIntroLine,
                persona = creator.fallbackPersona,
                tone = _uiState.value.ttsTone,
                userRate = creator.defaultRate,
                userPitch = creator.defaultPitch,
                destWavFile = destFile,
                warmthBoostDb = creator.warmthBoostDb,
                clarityBoostDb = creator.clarityBoostDb,
                studioRoom = _uiState.value.ttsStudioRoom
            )
        }
    }

    fun generateAiCreatorScript(adaptExistingOnly: Boolean = false) {
        val state = _uiState.value
        if (state.isGeneratingAiScript) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGeneratingAiScript = true,
                aiTtsError = null
            )
            val result = aiSpeechEngine.generateCreatorScript(
                creator = state.selectedCreator,
                topicOrDraft = state.ttsText,
                dialectDepth = state.ttsDialectDepth,
                adaptExistingOnly = adaptExistingOnly
            )
            result.onSuccess { generated ->
                _uiState.value = _uiState.value.copy(
                    ttsText = generated,
                    isGeneratingAiScript = false
                )
                postStatus(
                    if (adaptExistingOnly) {
                        "تم تحويل النص إلى لهجة ${state.selectedCreator.dialect.labelAr} بنجاح"
                    } else {
                        "تمت صياغة نص بأسلوب ${state.selectedCreator.displayName}"
                    }
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isGeneratingAiScript = false,
                    aiTtsError = err.message ?: "تعذر صياغة النص بالذكاء الاصطناعي"
                )
            }
        }
    }

    fun generateAndPlayTts() {
        val state = _uiState.value
        val trimmedText = state.ttsText.trim()
        if (trimmedText.isEmpty()) {
            postStatus("يرجى كتابة نص عربي أو اختيار قالب جاهز أولاً", isError = true)
            return
        }
        previewJob?.cancel()
        viewModelScope.launch {
            player.stop()
            _uiState.value = _uiState.value.copy(
                isGeneratingTts = true,
                previewingCreatorId = null,
                previewLoadingCreatorId = null,
                aiTtsError = null
            )
            val dest = newAudioFile(if (state.useCloudAiVoice) "ai_voice" else "tts")
            val creator = state.selectedCreator

            val result = if (state.useCloudAiVoice) {
                aiSpeechEngine.generateRealisticSpeech(
                    text = trimmedText,
                    creator = creator,
                    tone = state.ttsTone,
                    userRate = state.ttsRate,
                    userPitch = state.ttsPitch,
                    destWavFile = dest,
                    dialectDepth = state.ttsDialectDepth,
                    warmthAmount = state.ttsWarmthBoost,
                    clarityAmount = state.ttsClarityBoost,
                    studioRoom = state.ttsStudioRoom,
                    qualityMode = state.ttsQualityMode,
                    isPreview = false
                )
            } else {
                ttsEngine.synthesizeToStudioWav(
                    text = trimmedText,
                    persona = creator.fallbackPersona,
                    tone = state.ttsTone,
                    userRate = state.ttsRate,
                    userPitch = state.ttsPitch,
                    destWavFile = dest,
                    warmthBoostDb = state.ttsWarmthBoost * 10f,
                    clarityBoostDb = state.ttsClarityBoost * 10f,
                    studioRoom = state.ttsStudioRoom
                )
            }

            result.onSuccess { res ->
                val snippetTitle = trimmedText.take(18).let {
                    if (trimmedText.length > 18) "$it…" else it
                }
                val title = "${creator.displayName}: $snippetTitle"
                val clip = AudioClip(
                    title = title,
                    filePath = res.wavFile.absolutePath,
                    durationMs = res.durationMs,
                    sourceType = ClipSourceType.TTS,
                    waveformPeaks = res.waveformPeaks
                )
                val id = repository.insertClip(clip)
                val saved = clip.copy(id = id)
                _uiState.value = _uiState.value.copy(
                    isGeneratingTts = false,
                    lastGeneratedTtsClip = saved,
                    aiTtsError = null
                )
                setActiveClip(saved, autoPlay = true)
                postStatus("تم توليد الصوت الواقعي وحفظه في المكتبة")

                // Persist project metadata to Firestore cloud for signed-in Google users only
                if (isCloudAuthenticated) {
                    firestoreRepo?.saveVoiceProject(
                        title = title,
                        scriptText = trimmedText,
                        creatorId = creator.id,
                        sourceType = "TTS",
                        durationMs = res.durationMs
                    )
                }
            }.onFailure { err ->
                val msg = err.message ?: "تعذر توليد الصوت"
                _uiState.value = _uiState.value.copy(
                    isGeneratingTts = false,
                    aiTtsError = msg
                )
                postStatus(msg, isError = true)
            }
        }
    }

    // --- Screen 4: Audio Effects & Acoustics ---

    fun updateEffectsConfig(transform: (AudioEffectsConfig) -> AudioEffectsConfig) {
        val next = transform(_uiState.value.effectsConfig)
        _uiState.value = _uiState.value.copy(effectsConfig = next)
        recomputeEffectsAsync()
    }

    fun applyAcousticPreset(preset: AcousticHallPreset) {
        val next = when (preset) {
            AcousticHallPreset.HARAM_SUBTLE -> AudioEffectsConfig.haramSubtlePreset()
            AcousticHallPreset.GRAND_HALL -> AudioEffectsConfig.grandHallPreset()
            AcousticHallPreset.WARM_STUDIO -> AudioEffectsConfig.warmStudioPreset()
            AcousticHallPreset.CLEAR_PODCAST -> AudioEffectsConfig.clearPodcastPreset()
            AcousticHallPreset.EPIC_CINEMA -> AudioEffectsConfig.epicCinemaPreset()
            AcousticHallPreset.RADIO_BROADCAST -> AudioEffectsConfig.radioBroadcastPreset()
            AcousticHallPreset.SPATIAL_3D -> AudioEffectsConfig.spatial3DPreset()
            AcousticHallPreset.NONE -> AudioEffectsConfig()
        }
        _uiState.value = _uiState.value.copy(effectsConfig = next)
        recomputeEffectsAsync()
    }

    fun resetEffects() {
        _uiState.value = _uiState.value.copy(effectsConfig = AudioEffectsConfig())
        if (activeOriginalSamples.isNotEmpty()) {
            activeProcessedSamples = activeOriginalSamples
            player.updateProcessedBufferInPlace(activeOriginalSamples)
        }
    }

    fun toggleCompareOriginal(original: Boolean) {
        player.setCompareOriginal(original)
    }

    private fun recomputeEffectsAsync() {
        if (activeOriginalSamples.isEmpty()) return
        dspDebounceJob?.cancel()
        dspDebounceJob = viewModelScope.launch {
            delay(180L)
            _uiState.value = _uiState.value.copy(isProcessingEffects = true)
            val cfg = _uiState.value.effectsConfig
            val processed = withContext(Dispatchers.Default) {
                AudioDspProcessor.applyEffects(activeOriginalSamples, cfg)
            }
            activeProcessedSamples = processed
            player.updateProcessedBufferInPlace(processed)
            _uiState.value = _uiState.value.copy(isProcessingEffects = false)
        }
    }

    fun saveProcessedEffectsClip() {
        val base = _uiState.value.activeClip
        if (base == null || activeOriginalSamples.isEmpty()) {
            postStatus("اختر مقطعاً صوتياً أولاً", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingEffects = true)
            val cfg = _uiState.value.effectsConfig
            val processed = withContext(Dispatchers.Default) {
                AudioDspProcessor.applyEffects(activeOriginalSamples, cfg)
            }
            val dest = newAudioFile("fx")
            val peaks = withContext(Dispatchers.IO) {
                WavCodec.writeWavMono(dest, processed)
                WavCodec.computeWaveformPeaks(processed)
            }
            val suffix = when (cfg.reverbPreset) {
                AcousticHallPreset.HARAM_SUBTLE -> "أجواء الحرم"
                AcousticHallPreset.GRAND_HALL -> "قاعة واسعة"
                AcousticHallPreset.WARM_STUDIO -> "استوديو دافئ"
                AcousticHallPreset.CLEAR_PODCAST -> "وضوح فائق"
                AcousticHallPreset.EPIC_CINEMA -> "سينمائي ملحمي"
                AcousticHallPreset.RADIO_BROADCAST -> "بث إذاعي"
                AcousticHallPreset.SPATIAL_3D -> "ثلاثي الأبعاد"
                AcousticHallPreset.NONE -> "هندسة صوتية"
            }
            val newClip = AudioClip(
                title = "${base.title} ($suffix)",
                filePath = dest.absolutePath,
                durationMs = WavCodec.durationMsForSamples(processed.size),
                sourceType = ClipSourceType.PROCESSED,
                waveformPeaks = peaks
            )
            val id = repository.insertClip(newClip)
            val saved = newClip.copy(id = id)
            _uiState.value = _uiState.value.copy(isProcessingEffects = false)
            setActiveClip(saved)
            postStatus("تم حفظ النسخة الهندسية في المكتبة")
        }
    }

    // --- Screen 5: Extra Tools & Library ---

    fun updateTrimRange(start: Float, end: Float) {
        val s = start.coerceIn(0f, 0.96f)
        val e = end.coerceIn(s + 0.04f, 1f)
        _uiState.value = _uiState.value.copy(trimStartFraction = s, trimEndFraction = e)
    }

    fun applyTrimAndSave() {
        val base = _uiState.value.activeClip
        if (base == null || activeOriginalSamples.isEmpty()) {
            postStatus("اختر مقطعاً لقصه أولاً", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isToolBusy = true)
            val trimmed = withContext(Dispatchers.Default) {
                AudioDspProcessor.trimSamples(
                    activeOriginalSamples,
                    _uiState.value.trimStartFraction,
                    _uiState.value.trimEndFraction
                )
            }
            val dest = newAudioFile("trim")
            val peaks = withContext(Dispatchers.IO) {
                WavCodec.writeWavMono(dest, trimmed)
                WavCodec.computeWaveformPeaks(trimmed)
            }
            val clip = AudioClip(
                title = "${base.title} (مقصوص)",
                filePath = dest.absolutePath,
                durationMs = WavCodec.durationMsForSamples(trimmed.size),
                sourceType = ClipSourceType.PROCESSED,
                waveformPeaks = peaks
            )
            val id = repository.insertClip(clip)
            val saved = clip.copy(id = id)
            _uiState.value = _uiState.value.copy(isToolBusy = false)
            setActiveClip(saved)
            postStatus("تم قص المقطع وحفظه في المكتبة")
        }
    }

    fun selectJoinSecondClip(clip: AudioClip?) {
        _uiState.value = _uiState.value.copy(joinSecondClip = clip)
    }

    fun applyJoinAndSave() {
        val first = _uiState.value.activeClip
        val second = _uiState.value.joinSecondClip
        if (first == null || second == null || activeOriginalSamples.isEmpty()) {
            postStatus("حدد المقطع الأساسي والمقطع الثاني للدمج", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isToolBusy = true)
            val secondSamples = withContext(Dispatchers.IO) {
                WavCodec.readWavMonoSamples(File(second.filePath))
            }
            if (secondSamples.isEmpty()) {
                _uiState.value = _uiState.value.copy(isToolBusy = false)
                postStatus("تعذر قراءة المقطع الثاني", isError = true)
                return@launch
            }
            val joined = withContext(Dispatchers.Default) {
                AudioDspProcessor.joinSamples(activeOriginalSamples, secondSamples)
            }
            val dest = newAudioFile("join")
            val peaks = withContext(Dispatchers.IO) {
                WavCodec.writeWavMono(dest, joined)
                WavCodec.computeWaveformPeaks(joined)
            }
            val clip = AudioClip(
                title = "${first.title} + ${second.title}",
                filePath = dest.absolutePath,
                durationMs = WavCodec.durationMsForSamples(joined.size),
                sourceType = ClipSourceType.PROCESSED,
                waveformPeaks = peaks
            )
            val id = repository.insertClip(clip)
            val saved = clip.copy(id = id)
            _uiState.value = _uiState.value.copy(isToolBusy = false, joinSecondClip = null)
            setActiveClip(saved)
            postStatus("تم دمج المقطعين بسلاسة")
        }
    }

    fun applyAutoNormalize() {
        val base = _uiState.value.activeClip
        if (base == null || activeOriginalSamples.isEmpty()) {
            postStatus("اختر مقطعاً لتطبيع مستوى الصوت", isError = true)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isToolBusy = true)
            val beforeDb = WavCodec.computePeakDbfs(activeOriginalSamples)
            val normalized = withContext(Dispatchers.Default) {
                AudioDspProcessor.normalizeSamples(activeOriginalSamples, 0.89f)
            }
            val afterDb = WavCodec.computePeakDbfs(normalized)
            val dest = newAudioFile("norm")
            val peaks = withContext(Dispatchers.IO) {
                WavCodec.writeWavMono(dest, normalized)
                WavCodec.computeWaveformPeaks(normalized)
            }
            val clip = AudioClip(
                title = "${base.title} (مطبّع)",
                filePath = dest.absolutePath,
                durationMs = WavCodec.durationMsForSamples(normalized.size),
                sourceType = ClipSourceType.PROCESSED,
                waveformPeaks = peaks
            )
            val id = repository.insertClip(clip)
            val saved = clip.copy(id = id)
            val info = String.format(Locale.US, "الذروة: %.1f dBFS ← %.1f dBFS", beforeDb, afterDb)
            _uiState.value = _uiState.value.copy(isToolBusy = false, lastNormalizeInfo = info)
            setActiveClip(saved)
            postStatus("تم تطبيع مستوى الصوت بنجاح")
        }
    }

    fun renameClip(clip: AudioClip, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.renameClip(clip.id, trimmed)
            if (_uiState.value.activeClip?.id == clip.id) {
                _uiState.value = _uiState.value.copy(activeClip = clip.copy(title = trimmed))
            }
            postStatus("تمت إعادة التسمية")
        }
    }

    fun deleteClip(clip: AudioClip) {
        viewModelScope.launch {
            if (_uiState.value.activeClip?.id == clip.id) {
                player.stop()
                activeOriginalSamples = ShortArray(0)
                activeProcessedSamples = ShortArray(0)
                _uiState.value = _uiState.value.copy(activeClip = null)
            }
            repository.deleteClip(clip)
            postStatus("تم حذف المقطع")
        }
    }

    fun exportClipToUri(clip: AudioClip, targetUri: Uri, asM4a: Boolean) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isToolBusy = true)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val srcFile = File(clip.filePath)
                    if (!asM4a) {
                        appContext.contentResolver.openOutputStream(targetUri)?.use { out ->
                            srcFile.inputStream().use { inp -> inp.copyTo(out) }
                        } ?: return@runCatching false
                        true
                    } else {
                        val samples = WavCodec.readWavMonoSamples(srcFile)
                        val tmpM4a = File(appContext.cacheDir, "exports/${clip.id}_${System.currentTimeMillis()}.m4a")
                        val encoded = WavCodec.exportToM4a(samples, tmpM4a)
                        if (!encoded) return@runCatching false
                        appContext.contentResolver.openOutputStream(targetUri)?.use { out ->
                            tmpM4a.inputStream().use { inp -> inp.copyTo(out) }
                        } ?: return@runCatching false
                        runCatching { tmpM4a.delete() }
                        true
                    }
                }.getOrDefault(false)
            }
            _uiState.value = _uiState.value.copy(isToolBusy = false)
            if (ok) {
                postStatus(if (asM4a) "تم تصدير الملف بصيغة M4A بنجاح" else "تم تصدير الملف بصيغة WAV بنجاح")
            } else {
                postStatus("تعذر تصدير الملف الصوتي", isError = true)
            }
        }
    }

    fun createShareIntent(clip: AudioClip): Intent? {
        val file = File(clip.filePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, clip.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    override fun onCleared() {
        super.onCleared()
        recorder.release()
        player.release()
        ttsEngine.release()
    }
}
