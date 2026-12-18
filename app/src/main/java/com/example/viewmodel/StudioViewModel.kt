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
import com.example.model.AudioClip
import com.example.model.AudioEffectsConfig
import com.example.model.AudioMarker
import com.example.model.ClipSourceType
import com.example.model.CreatorVoiceCatalog
import com.example.model.CreatorVoiceProfile
import com.example.model.RecordingPhase
import com.example.model.StudioTab
import com.example.model.TtsTone
import com.example.model.VoiceCharacter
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
    // TTS & AI YouTubers Studio
    val ttsText: String = "",
    val selectedCreator: CreatorVoiceProfile = CreatorVoiceCatalog.minecraftYouTubers.first(),
    val ttsYouTubersTab: Boolean = true,
    val useCloudAiVoice: Boolean = true,
    val ttsTone: TtsTone = TtsTone.CLEAR,
    val ttsRate: Float = CreatorVoiceCatalog.minecraftYouTubers.first().defaultRate,
    val ttsPitch: Float = CreatorVoiceCatalog.minecraftYouTubers.first().defaultPitch,
    val isGeneratingTts: Boolean = false,
    val isGeneratingAiScript: Boolean = false,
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
    private val firestoreRepo: FirestoreStudioRepository
) : ViewModel() {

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
    private var hasAppliedSavedCreator = false

    private val audioDir: File
        get() = File(appContext.filesDir, "audio").apply { mkdirs() }

    init {
        viewModelScope.launch {
            val currentUser = Firebase.auth.currentUser
            if (currentUser != null && currentUser.uid == currentUserId) {
                firestoreRepo.syncSignedInProfile(currentUser)
            }
        }
        viewModelScope.launch {
            firestoreRepo.observeUserProfile(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { profile ->
                    _uiState.value = _uiState.value.copy(userProfile = profile)
                    val favId = profile?.favoriteCreatorId
                    if (!hasAppliedSavedCreator && !favId.isNullOrBlank()) {
                        hasAppliedSavedCreator = true
                        val creator = CreatorVoiceCatalog.findById(favId)
                        _uiState.value = _uiState.value.copy(
                            selectedCreator = creator,
                            ttsYouTubersTab = creator.isMinecraftCreator,
                            ttsRate = creator.defaultRate,
                            ttsPitch = creator.defaultPitch
                        )
                    }
                }
        }
        viewModelScope.launch {
            firestoreRepo.observeVoiceProjects(currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                }
                .collect { projects ->
                    _uiState.value = _uiState.value.copy(cloudProjects = projects)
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

    fun setActiveClip(clip: AudioClip, navigateTo: StudioTab? = null) {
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
                recomputeVoiceChangerAsync(autoPlay = false)
            } else if (_uiState.value.activeTab == StudioTab.EFFECTS) {
                recomputeEffectsAsync()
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

    // --- Screen 3: Realistic AI Speech & Arab Minecraft YouTubers ---

    fun updateTtsText(text: String) {
        _uiState.value = _uiState.value.copy(ttsText = text, aiTtsError = null)
    }

    fun setTtsYouTubersTab(isYouTubers: Boolean) {
        val current = _uiState.value
        val nextCreator = if (isYouTubers && !current.selectedCreator.isMinecraftCreator) {
            CreatorVoiceCatalog.minecraftYouTubers.first()
        } else if (!isYouTubers && current.selectedCreator.isMinecraftCreator) {
            CreatorVoiceCatalog.studioProVoices.first()
        } else {
            current.selectedCreator
        }
        _uiState.value = current.copy(
            ttsYouTubersTab = isYouTubers,
            selectedCreator = nextCreator,
            ttsRate = nextCreator.defaultRate,
            ttsPitch = nextCreator.defaultPitch,
            aiTtsError = null
        )
    }

    fun toggleCloudAiVoice(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(useCloudAiVoice = enabled, aiTtsError = null)
    }

    fun selectCreator(creator: CreatorVoiceProfile) {
        hasAppliedSavedCreator = true
        _uiState.value = _uiState.value.copy(
            selectedCreator = creator,
            ttsYouTubersTab = creator.isMinecraftCreator,
            ttsRate = creator.defaultRate,
            ttsPitch = creator.defaultPitch,
            aiTtsError = null
        )
        viewModelScope.launch {
            firestoreRepo.updateFavoriteCreator(currentUserId, creator.id)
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

    fun generateAiCreatorScript() {
        val state = _uiState.value
        if (state.isGeneratingAiScript) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGeneratingAiScript = true,
                aiTtsError = null
            )
            val result = aiSpeechEngine.generateCreatorScript(
                creator = state.selectedCreator,
                topicOrDraft = state.ttsText
            )
            result.onSuccess { generated ->
                _uiState.value = _uiState.value.copy(
                    ttsText = generated,
                    isGeneratingAiScript = false
                )
                postStatus("تمت صياغة نص بأسلوب ${state.selectedCreator.displayName}")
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
            postStatus("يرجى كتابة نص عربي أو اختيار جملة مقترحة أولاً", isError = true)
            return
        }
        viewModelScope.launch {
            player.stop()
            _uiState.value = _uiState.value.copy(
                isGeneratingTts = true,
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
                    destWavFile = dest
                )
            } else {
                ttsEngine.synthesizeToStudioWav(
                    text = trimmedText,
                    persona = creator.fallbackPersona,
                    tone = state.ttsTone,
                    userRate = state.ttsRate,
                    userPitch = state.ttsPitch,
                    destWavFile = dest,
                    warmthBoostDb = creator.warmthBoostDb,
                    clarityBoostDb = creator.clarityBoostDb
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
                setActiveClip(saved)
                delay(120L)
                player.play()
                postStatus("تم توليد الصوت الواقعي وحفظه في المكتبة")

                // Persist project metadata to Firestore cloud for this signed-in user
                firestoreRepo.saveVoiceProject(
                    title = title,
                    scriptText = trimmedText,
                    creatorId = creator.id,
                    sourceType = "TTS",
                    durationMs = res.durationMs
                )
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
