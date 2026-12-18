package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirestoreStudioRepository
import com.example.firebase.GoogleAuthHelper
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.findActivity
import com.example.model.AudioClip
import com.example.model.StudioTab
import com.example.ui.components.StudioAtmosphericBackground
import com.example.ui.components.formatDurationMs
import com.example.ui.screens.AudioEffectsScreen
import com.example.ui.screens.AuthStudioScreen
import com.example.ui.screens.FullScreenStudioSplash
import com.example.ui.screens.HomeStudioHubScreen
import com.example.ui.screens.RecordImportScreen
import com.example.ui.screens.ToolsLibraryScreen
import com.example.ui.screens.TtsStudioScreen
import com.example.ui.screens.VoiceChangerScreen
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SadaStudioTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        applyImmersiveFullscreen()
        setContent {
            SadaStudioTheme {
                SadaStudioRoot()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveFullscreen()
    }

    private fun applyImmersiveFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

private data class StudioNavItem(
    val tab: StudioTab,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
)

@Composable
fun SadaStudioRoot() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val auth = remember { Firebase.auth }
    val currentUser by remember(auth) { auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var showSplash by remember { mutableStateOf(true) }
    var autoSignInDone by remember { mutableStateOf(auth.currentUser != null) }
    var isGuestMode by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(currentUser) {
        if (currentUser != null) {
            isGuestMode = false
        }
    }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            val activity = context.findActivity()
            if (activity != null) {
                GoogleAuthHelper.attemptAutoSignIn(activity, auth)
            }
        }
        autoSignInDone = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val activeUser = currentUser
        if (activeUser == null && !isGuestMode) {
            AuthStudioScreen(
                onContinueAsGuest = { isGuestMode = true }
            )
        } else {
            val sessionUid = activeUser?.uid ?: StudioViewModel.GUEST_USER_ID
            val isGuest = activeUser == null
            key(sessionUid) {
                val firestoreRepo = remember(activeUser?.uid) {
                    if (activeUser != null) FirestoreStudioRepository(appContext) else null
                }
                val studioViewModel: StudioViewModel = viewModel(
                    key = sessionUid,
                    factory = viewModelFactory {
                        initializer {
                            StudioViewModel(
                                appContext = appContext,
                                currentUserId = sessionUid,
                                firestoreRepo = firestoreRepo
                            )
                        }
                    }
                )
                SadaStudioApp(
                    currentUser = activeUser,
                    isGuest = isGuest,
                    onExitGuestMode = { isGuestMode = false },
                    viewModel = studioViewModel,
                    splashVisible = showSplash || !autoSignInDone
                )
            }
        }

        // Immediate Full-Screen Launch Intro Overlay
        AnimatedVisibility(
            visible = showSplash || !autoSignInDone,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(420))
        ) {
            FullScreenStudioSplash(
                onFinished = { showSplash = false }
            )
        }
    }
}

@Composable
fun SadaStudioApp(
    currentUser: FirebaseUser?,
    isGuest: Boolean,
    onExitGuestMode: () -> Unit,
    viewModel: StudioViewModel,
    splashVisible: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val libraryClips by viewModel.libraryClips.collectAsStateWithLifecycle()
    val recordingPhase by viewModel.recordingPhase.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val playbackDurationMs by viewModel.playbackDurationMs.collectAsStateWithLifecycle()
    val isComparingOriginal by viewModel.isComparingOriginal.collectAsStateWithLifecycle()
    val ttsReady by viewModel.ttsReady.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
    }

    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioFile(uri)
        }
    }

    var pendingExportClip by remember { mutableStateOf<AudioClip?>(null) }

    val exportWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav")
    ) { uri ->
        val clip = pendingExportClip
        if (uri != null && clip != null) {
            viewModel.exportClipToUri(clip, uri, asM4a = false)
        }
        pendingExportClip = null
    }

    val exportM4aLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mp4")
    ) { uri ->
        val clip = pendingExportClip
        if (uri != null && clip != null) {
            viewModel.exportClipToUri(clip, uri, asM4a = true)
        }
        pendingExportClip = null
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BackHandler(enabled = !splashVisible && uiState.activeTab != StudioTab.HOME) {
        viewModel.selectTab(StudioTab.HOME)
    }

    val bottomNavItems = remember {
        listOf(
            StudioNavItem(StudioTab.HOME, "الرئيسية", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
            StudioNavItem(StudioTab.RECORD, "التسجيل", Icons.Rounded.Mic, Icons.Outlined.Mic),
            StudioNavItem(StudioTab.EFFECTS, "المؤثرات", Icons.Rounded.Tune, Icons.Outlined.Tune),
            StudioNavItem(StudioTab.LIBRARY, "المكتبة", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic)
        )
    }

    val launchImport = {
        importAudioLauncher.launch(arrayOf("audio/*"))
    }

    val shareClip: (AudioClip) -> Unit = { clip ->
        viewModel.createShareIntent(clip)?.let { shareIntent ->
            context.startActivity(Intent.createChooser(shareIntent, "مشاركة الملف الصوتي"))
        }
    }

    val handleSignOut: () -> Unit = {
        viewModel.stopAllAudioForSignOut()
        if (isGuest) {
            onExitGuestMode()
        } else {
            scope.launch {
                GoogleAuthHelper.signOutCompletely(context, Firebase.auth)
            }
        }
    }

    val handleLinkGoogleAccount: () -> Unit = {
        val activity = context.findActivity()
        if (activity != null) {
            scope.launch {
                val result = GoogleAuthHelper.signInWithGoogleInteractive(activity, Firebase.auth)
                result.onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "تعذر تسجيل الدخول بكوكل")
                }
            }
        }
    }

    val guestDisplayName = stringResource(R.string.hub_guest_name)
    val displayName = if (isGuest) {
        guestDisplayName
    } else {
        uiState.userProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")
            ?: "مبدع صدى"
    }

    val photoUrl = if (isGuest) {
        null
    } else {
        uiState.userProfile?.photoUrl?.takeIf { it.isNotBlank() }
            ?: currentUser?.photoUrl?.toString()
    }

    StudioAtmosphericBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianBase.copy(alpha = 0.92f),
                        contentColor = TextPrimary,
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(top = 12.dp)
                            .border(1.dp, GlassBorderBright)
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        bottomNavItems.forEach { item ->
                            val selected = uiState.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AmberGold,
                                    selectedTextColor = AmberSoft,
                                    indicatorColor = AmberContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${item.tab.route}")
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                containerColor = if (uiState.isErrorStatus) CrimsonContainer else GlassSurfaceStrong,
                                contentColor = if (uiState.isErrorStatus) CrimsonPulse else AmberSoft,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = data.visuals.message,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            GlassSlidingBottomBar(
                                items = bottomNavItems,
                                activeTab = uiState.activeTab,
                                onSelectTab = viewModel::selectTab
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(top = 14.dp)
                            .widthIn(max = 840.dp)
                            .align(Alignment.CenterVertically)
                    ) {
                        AnimatedVisibility(visible = uiState.activeTab != StudioTab.HOME) {
                            SubScreenTopBar(
                                activeClip = uiState.activeClip,
                                isPlaying = isPlaying,
                                onBackHome = { viewModel.selectTab(StudioTab.HOME) },
                                onTogglePlay = { viewModel.player.togglePlayPause() },
                                onQuickImport = launchImport
                            )
                        }

                        AnimatedContent(
                            targetState = uiState.activeTab,
                            transitionSpec = {
                                val forward = targetState.ordinal > initialState.ordinal
                                val enterSlide = slideInHorizontally(
                                    animationSpec = tween(250),
                                    initialOffsetX = { fullWidth -> if (forward) -fullWidth / 7 else fullWidth / 7 }
                                )
                                val exitSlide = slideOutHorizontally(
                                    animationSpec = tween(190),
                                    targetOffsetX = { fullWidth -> if (forward) fullWidth / 7 else -fullWidth / 7 }
                                )
                                (fadeIn(tween(240)) + scaleIn(initialScale = 0.965f, animationSpec = tween(240)) + enterSlide) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.98f, animationSpec = tween(180)) + exitSlide)
                            },
                            label = "studio_tab_transition",
                            modifier = Modifier.weight(1f)
                        ) { currentTab ->
                            when (currentTab) {
                                StudioTab.HOME -> HomeStudioHubScreen(
                                    userDisplayName = displayName,
                                    userPhotoUrl = photoUrl,
                                    isGuest = isGuest,
                                    activeClip = uiState.activeClip,
                                    clipsCount = libraryClips.size,
                                    cloudProjectsCount = uiState.cloudProjects.size,
                                    isPlaying = isPlaying,
                                    playbackPositionMsFlow = viewModel.playbackPositionMs,
                                    onTogglePlay = { viewModel.player.togglePlayPause() },
                                    onOpenTab = viewModel::selectTab,
                                    onImportAudioDirect = launchImport,
                                    onLinkGoogleAccount = handleLinkGoogleAccount,
                                    onSignOut = handleSignOut
                                )

                                StudioTab.RECORD -> RecordImportScreen(
                                    hasMicPermission = hasMicPermission,
                                    recordingPhase = recordingPhase,
                                    elapsedMsFlow = viewModel.recordingElapsedMs,
                                    liveRecSpectrumFlow = viewModel.liveRecSpectrum,
                                    liveRecAmplitudeFlow = viewModel.liveRecAmplitude,
                                    noiseReductionEnabled = uiState.noiseReductionEnabled,
                                    markers = uiState.sessionMarkers,
                                    activeClip = uiState.activeClip,
                                    isPlaying = isPlaying,
                                    playbackPositionMsFlow = viewModel.playbackPositionMs,
                                    playbackDurationMs = playbackDurationMs,
                                    playbackSpectrumFlow = viewModel.playbackSpectrum,
                                    isImporting = uiState.isImporting,
                                    onRequestMicPermission = {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    onStartRecording = viewModel::startRecording,
                                    onPauseRecording = viewModel::pauseRecording,
                                    onResumeRecording = viewModel::resumeRecording,
                                    onStopAndSaveRecording = viewModel::stopAndSaveRecording,
                                    onDiscardRecording = viewModel::discardRecording,
                                    onAddMarker = viewModel::addRecordingMarker,
                                    onToggleNoiseReduction = viewModel::toggleNoiseReduction,
                                    onTogglePlayback = { viewModel.player.togglePlayPause() },
                                    onSeekPlayback = { frac -> viewModel.player.seekToFraction(frac) },
                                    onImportAudioClick = launchImport,
                                    onSendToVoiceChanger = { viewModel.selectTab(StudioTab.VOICE_CHANGER) },
                                    onSendToEffects = { viewModel.selectTab(StudioTab.EFFECTS) }
                                )

                                StudioTab.VOICE_CHANGER -> VoiceChangerScreen(
                                    activeClip = uiState.activeClip,
                                    selectedCharacter = uiState.selectedVoiceCharacter,
                                    wetDryMix = uiState.voiceWetDryMix,
                                    isProcessing = uiState.isProcessingVoice,
                                    isPlaying = isPlaying,
                                    playbackSpectrumFlow = viewModel.playbackSpectrum,
                                    onSelectCharacter = viewModel::selectVoiceCharacter,
                                    onWetDryChange = viewModel::updateVoiceWetDry,
                                    onPreviewToggle = viewModel::previewVoiceChanger,
                                    onSaveClip = { viewModel.saveVoiceChangedClip(sendToEffects = false) },
                                    onSaveAndSendToEffects = { viewModel.saveVoiceChangedClip(sendToEffects = true) },
                                    onGoToRecord = { viewModel.selectTab(StudioTab.RECORD) },
                                    onImportFile = launchImport,
                                    onGoToLibrary = { viewModel.selectTab(StudioTab.LIBRARY) }
                                )

                                StudioTab.TTS -> TtsStudioScreen(
                                    text = uiState.ttsText,
                                    selectedCreator = uiState.selectedCreator,
                                    categoryTab = uiState.ttsCategoryTab,
                                    genderFilter = uiState.ttsGenderFilter,
                                    ageFilter = uiState.ttsAgeFilter,
                                    dialectFilter = uiState.ttsDialectFilter,
                                    dialectDepth = uiState.ttsDialectDepth,
                                    studioRoom = uiState.ttsStudioRoom,
                                    qualityMode = uiState.ttsQualityMode,
                                    warmthBoost = uiState.ttsWarmthBoost,
                                    clarityBoost = uiState.ttsClarityBoost,
                                    useCloudAiVoice = uiState.useCloudAiVoice,
                                    tone = uiState.ttsTone,
                                    rate = uiState.ttsRate,
                                    pitch = uiState.ttsPitch,
                                    ttsReady = ttsReady,
                                    isGenerating = uiState.isGeneratingTts,
                                    isGeneratingAiScript = uiState.isGeneratingAiScript,
                                    previewingCreatorId = uiState.previewingCreatorId,
                                    previewLoadingCreatorId = uiState.previewLoadingCreatorId,
                                    aiTtsError = uiState.aiTtsError,
                                    generatedClip = uiState.lastGeneratedTtsClip,
                                    isPlaying = isPlaying,
                                    playbackSpectrumFlow = viewModel.playbackSpectrum,
                                    onTextChange = viewModel::updateTtsText,
                                    onSelectCreator = viewModel::selectCreator,
                                    onSelectCategoryTab = viewModel::selectTtsCategoryTab,
                                    onSelectGenderFilter = viewModel::setTtsGenderFilter,
                                    onSelectAgeFilter = viewModel::setTtsAgeFilter,
                                    onSelectDialectFilter = viewModel::setTtsDialectFilter,
                                    onSelectDialectDepth = viewModel::setTtsDialectDepth,
                                    onSelectStudioRoom = viewModel::setTtsStudioRoom,
                                    onSelectQualityMode = viewModel::setTtsQualityMode,
                                    onApplyQuickTemplate = viewModel::applyQuickScriptTemplate,
                                    onWarmthChange = viewModel::updateTtsWarmth,
                                    onClarityChange = viewModel::updateTtsClarity,
                                    onResetTuning = viewModel::resetTtsTuning,
                                    onToggleCloudAiVoice = viewModel::toggleCloudAiVoice,
                                    onPreviewVoice = viewModel::previewVoice,
                                    onGenerateAiScript = viewModel::generateAiCreatorScript,
                                    onSelectTone = viewModel::selectTtsTone,
                                    onRateChange = viewModel::updateTtsRate,
                                    onPitchChange = viewModel::updateTtsPitch,
                                    onGenerateAndPlay = viewModel::generateAndPlayTts,
                                    onTogglePlay = { viewModel.player.togglePlayPause() },
                                    onShareClip = shareClip,
                                    onSendToEffects = { clip ->
                                        viewModel.setActiveClip(clip, navigateTo = StudioTab.EFFECTS)
                                    },
                                    onSendToVoiceChanger = { clip ->
                                        viewModel.setActiveClip(clip, navigateTo = StudioTab.VOICE_CHANGER)
                                    }
                                )

                                StudioTab.EFFECTS -> AudioEffectsScreen(
                                    activeClip = uiState.activeClip,
                                    config = uiState.effectsConfig,
                                    isProcessing = uiState.isProcessingEffects,
                                    isPlaying = isPlaying,
                                    isComparingOriginal = isComparingOriginal,
                                    playbackSpectrumFlow = viewModel.playbackSpectrum,
                                    onUpdateConfig = viewModel::updateEffectsConfig,
                                    onApplyPreset = viewModel::applyAcousticPreset,
                                    onResetEffects = viewModel::resetEffects,
                                    onToggleCompareOriginal = viewModel::toggleCompareOriginal,
                                    onTogglePlay = { viewModel.player.togglePlayPause() },
                                    onSaveProcessedClip = viewModel::saveProcessedEffectsClip,
                                    onGoToRecord = { viewModel.selectTab(StudioTab.RECORD) },
                                    onImportFile = launchImport,
                                    onGoToLibrary = { viewModel.selectTab(StudioTab.LIBRARY) }
                                )

                                StudioTab.LIBRARY -> ToolsLibraryScreen(
                                    activeClip = uiState.activeClip,
                                    clips = libraryClips,
                                    isPlaying = isPlaying,
                                    playbackPositionMsFlow = viewModel.playbackPositionMs,
                                    playbackDurationMs = playbackDurationMs,
                                    trimStart = uiState.trimStartFraction,
                                    trimEnd = uiState.trimEndFraction,
                                    joinSecondClip = uiState.joinSecondClip,
                                    isToolBusy = uiState.isToolBusy,
                                    lastNormalizeInfo = uiState.lastNormalizeInfo,
                                    onTrimRangeChange = viewModel::updateTrimRange,
                                    onApplyTrim = viewModel::applyTrimAndSave,
                                    onSelectJoinSecondClip = viewModel::selectJoinSecondClip,
                                    onApplyJoin = viewModel::applyJoinAndSave,
                                    onApplyNormalize = viewModel::applyAutoNormalize,
                                    onSelectAndPlayClip = { clip ->
                                        if (uiState.activeClip?.id == clip.id) {
                                            viewModel.player.togglePlayPause()
                                        } else {
                                            viewModel.setActiveClip(clip)
                                            viewModel.player.play()
                                        }
                                    },
                                    onLoadClipIntoEffects = { clip ->
                                        viewModel.setActiveClip(clip, navigateTo = StudioTab.EFFECTS)
                                    },
                                    onRenameClip = viewModel::renameClip,
                                    onExportWav = { clip ->
                                        pendingExportClip = clip
                                        exportWavLauncher.launch("${clip.title}.wav")
                                    },
                                    onExportM4a = { clip ->
                                        pendingExportClip = clip
                                        exportM4aLauncher.launch("${clip.title}.m4a")
                                    },
                                    onShareClip = shareClip,
                                    onDeleteClip = viewModel::deleteClip,
                                    onGoToRecord = { viewModel.selectTab(StudioTab.RECORD) },
                                    onImportFile = launchImport
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubScreenTopBar(
    activeClip: AudioClip?,
    isPlaying: Boolean,
    onBackHome: () -> Unit,
    onTogglePlay: () -> Unit,
    onQuickImport: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            color = GlassSurfaceStrong,
            shape = RoundedCornerShape(50),
            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
            modifier = Modifier
                .height(42.dp)
                .clickable(onClick = onBackHome)
                .testTag("subscreen_back_home")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "العودة",
                    tint = AmberGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "الرئيسية",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        }

        if (activeClip != null) {
            Surface(
                color = GlassSurfaceStrong,
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.35f)),
                modifier = Modifier
                    .height(42.dp)
                    .clickable(onClick = onTogglePlay)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(AmberGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "تشغيل",
                            tint = ObsidianDeep,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = activeClip.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 135.dp)
                    )
                    Text(
                        text = formatDurationMs(activeClip.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSoft
                    )
                }
            }
        } else {
            Surface(
                color = AmberContainer.copy(alpha = 0.80f),
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .height(42.dp)
                    .clickable(onClick = onQuickImport)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileOpen,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_import_quick),
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberSoft
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassSlidingBottomBar(
    items: List<StudioNavItem>,
    activeTab: StudioTab,
    onSelectTab: (StudioTab) -> Unit
) {
    val activeIndex = items.indexOfFirst { it.tab == activeTab }.let { if (it >= 0) it else 0 }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(GlassSurfaceStrong, ObsidianBase.copy(alpha = 0.94f))
                    )
                )
                .border(1.dp, GlassBorderBright, RoundedCornerShape(22.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / items.size
            val pillOffset by animateDpAsState(
                targetValue = slotWidth * activeIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "sliding_nav_pill"
            )

            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(AmberGold.copy(alpha = 0.24f), AmberContainer.copy(alpha = 0.78f))
                        )
                    )
                    .border(1.dp, AmberGold.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val selected = idx == activeIndex
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { onSelectTab(item.tab) }
                            .testTag("nav_${item.tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                            contentDescription = item.label,
                            tint = if (selected) AmberGold else TextMuted,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) AmberSoft else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
