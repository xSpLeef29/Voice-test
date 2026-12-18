package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoiseAware
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AudioClip
import com.example.model.AudioMarker
import com.example.model.RecordingPhase
import com.example.ui.components.FlowSpectrumVisualizer
import com.example.ui.components.FlowWaveformView
import com.example.ui.components.GlassCard
import com.example.ui.components.StudioScreenHeader
import com.example.ui.components.formatDurationMs
import com.example.ui.components.studioPressScale
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.CyanDeep
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordImportScreen(
    hasMicPermission: Boolean,
    recordingPhase: RecordingPhase,
    elapsedMsFlow: StateFlow<Long>,
    liveRecSpectrumFlow: StateFlow<List<Float>>,
    liveRecAmplitudeFlow: StateFlow<Float>,
    noiseReductionEnabled: Boolean,
    markers: List<AudioMarker>,
    activeClip: AudioClip?,
    isPlaying: Boolean,
    playbackPositionMsFlow: StateFlow<Long>,
    playbackDurationMs: Long,
    playbackSpectrumFlow: StateFlow<List<Float>>,
    isImporting: Boolean,
    onRequestMicPermission: () -> Unit,
    onStartRecording: () -> Unit,
    onPauseRecording: () -> Unit,
    onResumeRecording: () -> Unit,
    onStopAndSaveRecording: () -> Unit,
    onDiscardRecording: () -> Unit,
    onAddMarker: () -> Unit,
    onToggleNoiseReduction: (Boolean) -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekPlayback: (Float) -> Unit,
    onImportAudioClick: () -> Unit,
    onSendToVoiceChanger: () -> Unit,
    onSendToEffects: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRecordingOrPaused = recordingPhase == RecordingPhase.RECORDING || recordingPhase == RecordingPhase.PAUSED
    val isActivelyRecording = recordingPhase == RecordingPhase.RECORDING

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudioScreenHeader(
            title = stringResource(R.string.record_screen_title),
            subtitle = "",
            icon = Icons.Rounded.Mic,
            accentColor = AmberGold
        )

        // Card 1: Clean Studio Recorder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            if (isActivelyRecording) AmberGold.copy(alpha = 0.72f) else GlassBorderBright,
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.studio_hero_gold_1797017764624),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.28f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianDeep.copy(alpha = 0.74f),
                                ObsidianDeep.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val statusLabel = when {
                    !hasMicPermission -> stringResource(R.string.permission_mic_title)
                    recordingPhase == RecordingPhase.RECORDING -> stringResource(R.string.record_status_recording)
                    recordingPhase == RecordingPhase.PAUSED -> stringResource(R.string.record_status_paused)
                    recordingPhase == RecordingPhase.COMPLETED -> stringResource(R.string.record_status_completed)
                    else -> stringResource(R.string.record_status_ready)
                }
                val dotColor by animateColorAsState(
                    targetValue = when {
                        recordingPhase == RecordingPhase.RECORDING -> CrimsonPulse
                        else -> AmberGold
                    },
                    label = "status_dot"
                )

                Surface(
                    color = AmberContainer.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(50),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberSoft
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                RecordDurationClock(
                    isRecordingOrPaused = isRecordingOrPaused,
                    isPlaying = isPlaying,
                    activeClipDurationMs = activeClip?.durationMs ?: 0L,
                    elapsedMsFlow = elapsedMsFlow,
                    playbackPositionMsFlow = playbackPositionMsFlow
                )

                Spacer(modifier = Modifier.height(12.dp))

                FlowSpectrumVisualizer(
                    spectrumFlow = if (isRecordingOrPaused) liveRecSpectrumFlow else playbackSpectrumFlow,
                    isActive = isActivelyRecording || isPlaying,
                    primaryColor = AmberGold,
                    secondaryColor = AmberSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (!hasMicPermission) {
                    Button(
                        onClick = onRequestMicPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("grant_mic_permission_button")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.permission_mic_grant), style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    RecorderPulseButton(
                        isRecordingOrPaused = isRecordingOrPaused,
                        isActivelyRecording = isActivelyRecording,
                        liveRecAmplitudeFlow = liveRecAmplitudeFlow,
                        onClick = {
                            if (isRecordingOrPaused) onStopAndSaveRecording() else onStartRecording()
                        }
                    )

                    Text(
                        text = if (isRecordingOrPaused) stringResource(R.string.record_btn_stop)
                        else stringResource(R.string.record_btn_start),
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberSoft
                    )

                    if (isRecordingOrPaused || activeClip != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isRecordingOrPaused) {
                                FilledTonalButton(
                                    onClick = {
                                        if (recordingPhase == RecordingPhase.RECORDING) onPauseRecording()
                                        else onResumeRecording()
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AmberContainer,
                                        contentColor = AmberSoft
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("record_pause_resume_button")
                                ) {
                                    Icon(
                                        imageVector = if (recordingPhase == RecordingPhase.RECORDING) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (recordingPhase == RecordingPhase.RECORDING) {
                                            stringResource(R.string.record_btn_pause)
                                        } else {
                                            stringResource(R.string.record_btn_resume)
                                        },
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }

                                FilledTonalButton(
                                    onClick = onAddMarker,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = GlassSurfaceStrong,
                                        contentColor = AmberSoft
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("record_add_marker_button")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.record_btn_add_marker), style = MaterialTheme.typography.labelMedium)
                                }

                                OutlinedButton(
                                    onClick = onDiscardRecording,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("record_discard_button")
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = stringResource(R.string.record_btn_rerecord), tint = TextSecondary)
                                }
                            } else if (activeClip != null) {
                                Button(
                                    onClick = onTogglePlayback,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AmberContainer,
                                        contentColor = AmberSoft
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("record_instant_listen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.Headphones,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isPlaying) "إيقاف" else stringResource(R.string.record_btn_listen),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Compact Noise Reduction & Markers
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.NoiseAware, contentDescription = null, tint = AmberGold)
                    Text(
                        text = stringResource(R.string.record_noise_reduction),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }
                Switch(
                    checked = noiseReductionEnabled,
                    onCheckedChange = onToggleNoiseReduction,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianDeep,
                        checkedTrackColor = AmberGold
                    ),
                    modifier = Modifier.testTag("noise_reduction_switch")
                )
            }

            AnimatedVisibility(visible = markers.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    markers.forEach { marker ->
                        Surface(
                            color = AmberContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${marker.label} • ${formatDurationMs(marker.timestampMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberSoft,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Card 3: Quick Import & Route
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorderColor = AmberGold.copy(alpha = 0.30f),
            contentPadding = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianDeep.copy(alpha = 0.55f))
                    .border(1.dp, AmberGold.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                    .clickable(enabled = !isImporting) { onImportAudioClick() }
                    .padding(vertical = 14.dp, horizontal = 16.dp)
                    .testTag("import_audio_dropzone"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isImporting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = AmberGold, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.import_decoding), style = MaterialTheme.typography.labelLarge, color = AmberSoft)
                } else {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = AmberGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.import_btn_browse), style = MaterialTheme.typography.labelLarge, color = AmberSoft)
                }
            }

            if (activeClip != null) {
                Spacer(modifier = Modifier.height(12.dp))

                FlowWaveformView(
                    peaks = activeClip.waveformPeaks,
                    positionMsFlow = playbackPositionMsFlow,
                    durationMs = playbackDurationMs.takeIf { it > 0L } ?: activeClip.durationMs,
                    markers = markers,
                    accentColor = AmberGold,
                    onSeekFraction = onSeekPlayback
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSendToVoiceChanger,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("send_to_voice_changer_btn")
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.send_to_voice_changer), style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalButton(
                        onClick = onSendToEffects,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AmberContainer,
                            contentColor = AmberSoft
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("send_to_effects_btn")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.send_to_effects), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun RecordDurationClock(
    isRecordingOrPaused: Boolean,
    isPlaying: Boolean,
    activeClipDurationMs: Long,
    elapsedMsFlow: StateFlow<Long>,
    playbackPositionMsFlow: StateFlow<Long>
) {
    val elapsedMs by elapsedMsFlow.collectAsStateWithLifecycle()
    val playbackMs by playbackPositionMsFlow.collectAsStateWithLifecycle()
    val displayMs = when {
        isRecordingOrPaused -> elapsedMs
        isPlaying -> playbackMs
        else -> activeClipDurationMs
    }
    Text(
        text = formatDurationMs(displayMs, includeTenths = true),
        style = MaterialTheme.typography.displayMedium,
        color = TextPrimary
    )
}

@Composable
private fun RecorderPulseButton(
    isRecordingOrPaused: Boolean,
    isActivelyRecording: Boolean,
    liveRecAmplitudeFlow: StateFlow<Float>,
    onClick: () -> Unit
) {
    val liveRecAmplitude by liveRecAmplitudeFlow.collectAsStateWithLifecycle()
    val infiniteTransition = rememberInfiniteTransition(label = "rec_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )
    val ampBoost by animateFloatAsState(
        targetValue = if (isActivelyRecording) 1f + liveRecAmplitude * 0.14f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "amp_boost"
    )
    val interaction = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(124.dp)
    ) {
        if (isActivelyRecording) {
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(AmberGold.copy(alpha = pulseAlpha))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(98.dp)
                    .clip(CircleShape)
                    .border(1.dp, AmberGold.copy(alpha = 0.30f), CircleShape)
            )
        }

        Box(
            modifier = Modifier
                .studioPressScale(interaction)
                .size(82.dp)
                .scale(if (isActivelyRecording) ampBoost else 1f)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        if (isRecordingOrPaused) {
                            listOf(ObsidianElevated, AmberContainer)
                        } else {
                            listOf(AmberGold, CyanDeep)
                        }
                    )
                )
                .border(
                    width = if (isRecordingOrPaused) 2.dp else 0.dp,
                    color = if (isRecordingOrPaused) AmberGold else Color.Transparent,
                    shape = CircleShape
                )
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
                .testTag("record_main_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isRecordingOrPaused) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = if (isRecordingOrPaused) {
                    stringResource(R.string.record_btn_stop)
                } else {
                    stringResource(R.string.record_btn_start)
                },
                tint = if (isRecordingOrPaused) AmberGold else ObsidianDeep,
                modifier = Modifier.size(36.dp)
            )
        }
    }
}
