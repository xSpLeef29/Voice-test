package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AcousticHallPreset
import com.example.model.AudioClip
import com.example.model.AudioEffectsConfig
import com.example.ui.components.EmptyClipPromptCard
import com.example.ui.components.FlowSpectrumVisualizer
import com.example.ui.components.GlassCard
import com.example.ui.components.StudioScreenHeader
import com.example.ui.components.StudioSliderRow
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioEffectsScreen(
    activeClip: AudioClip?,
    config: AudioEffectsConfig,
    isProcessing: Boolean,
    isPlaying: Boolean,
    isComparingOriginal: Boolean,
    playbackSpectrumFlow: StateFlow<List<Float>>,
    onUpdateConfig: ((AudioEffectsConfig) -> AudioEffectsConfig) -> Unit,
    onApplyPreset: (AcousticHallPreset) -> Unit,
    onResetEffects: () -> Unit,
    onToggleCompareOriginal: (Boolean) -> Unit,
    onTogglePlay: () -> Unit,
    onSaveProcessedClip: () -> Unit,
    onGoToRecord: () -> Unit,
    onImportFile: () -> Unit,
    onGoToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeEffectCategory by remember { mutableIntStateOf(0) } // 0=Reverb & 3D, 1=Bass/Body, 2=EQ/Clarity

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudioScreenHeader(
            title = stringResource(R.string.fx_screen_title),
            subtitle = "",
            icon = Icons.Rounded.Tune,
            accentColor = AmberGold
        )

        if (activeClip == null) {
            EmptyClipPromptCard(
                title = "اختر مقطعاً أولاً",
                description = "سجّل صوتاً أو استورد ملفاً لتطبيق المؤثرات",
                onGoToRecord = onGoToRecord,
                onImportFile = onImportFile,
                onGoToLibrary = onGoToLibrary
            )
        } else {
            // Card 1: Instant Compare & Save
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                accentBorderColor = AmberGold.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianDeep.copy(alpha = 0.72f))
                            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (!isComparingOriginal) AmberGold else Color.Transparent)
                                .clickable { onToggleCompareOriginal(false) }
                                .testTag("fx_compare_processed_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.fx_compare_processed),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (!isComparingOriginal) ObsidianDeep else TextSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isComparingOriginal) AmberSoft else Color.Transparent)
                                .clickable { onToggleCompareOriginal(true) }
                                .testTag("fx_compare_original_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.fx_compare_original),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isComparingOriginal) ObsidianDeep else TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) AmberSoft else AmberGold)
                            .clickable(onClick = onTogglePlay)
                            .testTag("fx_play_pause_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "تشغيل",
                            tint = ObsidianDeep
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                FlowSpectrumVisualizer(
                    spectrumFlow = playbackSpectrumFlow,
                    isActive = isPlaying,
                    primaryColor = AmberGold,
                    secondaryColor = AmberSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetEffects,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
                        modifier = Modifier
                            .weight(0.90f)
                            .height(46.dp)
                            .testTag("fx_reset_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.fx_reset_btn), style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }

                    Button(
                        onClick = onSaveProcessedClip,
                        enabled = !isProcessing,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.30f)
                            .height(46.dp)
                            .testTag("fx_save_processed_btn")
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianDeep, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.fx_apply_save_btn), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Clean 3-Category Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianDeep.copy(alpha = 0.78f))
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf("الصدى والأجواء", "الضخامة والعمق", "الصفاء والأبعاد")
                tabs.forEachIndexed { idx, label ->
                    val selected = activeEffectCategory == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AmberGold else Color.Transparent)
                            .clickable { activeEffectCategory = idx }
                            .testTag("fx_category_$idx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ObsidianDeep else TextSecondary
                        )
                    }
                }
            }

            // Smooth Transitioning Category Card
            AnimatedContent(
                targetState = activeEffectCategory,
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(220)) +
                        scaleIn(initialScale = 0.97f, animationSpec = tween(220)) +
                        slideInHorizontally(tween(220)) { if (forward) -it / 8 else it / 8 })
                        .togetherWith(
                            fadeOut(tween(160)) +
                                scaleOut(targetScale = 0.98f, animationSpec = tween(160)) +
                                slideOutHorizontally(tween(160)) { if (forward) it / 8 else -it / 8 }
                        )
                },
                label = "fx_category_content"
            ) { category ->
                when (category) {
                    0 -> {
                        val isHaramActive = config.reverbPreset == AcousticHallPreset.HARAM_SUBTLE
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .border(
                                    width = if (isHaramActive) 1.5.dp else 1.dp,
                                    color = if (isHaramActive) AmberGold.copy(alpha = 0.72f) else GlassBorderBright,
                                    shape = RoundedCornerShape(24.dp)
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_haram_acoustics_1796994935019),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .matchParentSize()
                                    .alpha(0.36f)
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(ObsidianDeep.copy(alpha = 0.62f), ObsidianDeep.copy(alpha = 0.92f))
                                        )
                                    )
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isHaramActive) AmberContainer.copy(alpha = 0.75f) else ObsidianDeep.copy(alpha = 0.55f))
                                        .border(
                                            1.dp,
                                            if (isHaramActive) AmberGold.copy(alpha = 0.65f) else GlassBorderSubtle,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onApplyPreset(AcousticHallPreset.HARAM_SUBTLE) }
                                        .padding(14.dp)
                                        .testTag("fx_haram_preset_card"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(AmberGold.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Mosque, contentDescription = null, tint = AmberGold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.fx_haram_preset_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isHaramActive) AmberGold else TextPrimary
                                        )
                                        Text(
                                            text = stringResource(R.string.fx_haram_preset_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Surface(
                                        color = if (isHaramActive) AmberGold else Color.Transparent,
                                        shape = RoundedCornerShape(50),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = if (isHaramActive) "مفعّل" else "تفعيل",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isHaramActive) ObsidianDeep else AmberGold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                val roomPresets = remember {
                                    listOf(
                                        AcousticHallPreset.HARAM_SUBTLE to "الحرم",
                                        AcousticHallPreset.EPIC_CINEMA to "سينمائي",
                                        AcousticHallPreset.RADIO_BROADCAST to "إذاعي",
                                        AcousticHallPreset.SPATIAL_3D to "ثلاثي الأبعاد",
                                        AcousticHallPreset.GRAND_HALL to "قاعة",
                                        AcousticHallPreset.WARM_STUDIO to "دافئ",
                                        AcousticHallPreset.CLEAR_PODCAST to "نقي",
                                        AcousticHallPreset.NONE to "بدون"
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    roomPresets.forEach { (preset, label) ->
                                        val selected = config.reverbPreset == preset
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onApplyPreset(preset) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AmberContainer,
                                                selectedLabelColor = AmberSoft,
                                                containerColor = ObsidianDeep.copy(alpha = 0.65f),
                                                labelColor = TextSecondary
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = GlassBorderSubtle,
                                                selectedBorderColor = AmberGold.copy(alpha = 0.65f)
                                            ),
                                            modifier = Modifier.testTag("fx_preset_${preset.name.lowercase()}")
                                        )
                                    }
                                }

                                StudioSliderRow(
                                    label = stringResource(R.string.fx_reverb_mix),
                                    valueText = "${(config.reverbMix * 100).roundToInt()}%",
                                    value = config.reverbMix,
                                    valueRange = 0f..0.75f,
                                    onValueChange = { v -> onUpdateConfig { it.copy(reverbMix = v) } },
                                    accentColor = AmberGold,
                                    icon = Icons.Rounded.SurroundSound,
                                    testTag = "fx_reverb_mix_slider"
                                )

                                StudioSliderRow(
                                    label = stringResource(R.string.fx_reverb_decay),
                                    valueText = String.format(Locale.US, "%.1f ث", config.reverbDecaySec),
                                    value = config.reverbDecaySec,
                                    valueRange = 0.3f..3.5f,
                                    onValueChange = { v -> onUpdateConfig { it.copy(reverbDecaySec = v) } },
                                    accentColor = AmberGold,
                                    icon = Icons.Rounded.Waves,
                                    testTag = "fx_reverb_decay_slider"
                                )

                                StudioSliderRow(
                                    label = stringResource(R.string.fx_spatial_label),
                                    valueText = "${(config.spatialAmount * 100).roundToInt()}%",
                                    value = config.spatialAmount,
                                    valueRange = 0f..1f,
                                    onValueChange = { v -> onUpdateConfig { it.copy(spatialAmount = v) } },
                                    accentColor = AmberSoft,
                                    icon = Icons.Rounded.SpatialAudio,
                                    testTag = "fx_spatial_slider"
                                )
                            }
                        }
                    }

                    1 -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            StudioSliderRow(
                                label = stringResource(R.string.fx_bass_label),
                                valueText = String.format(Locale.US, "%+.0f dB", config.bassDb),
                                value = config.bassDb,
                                valueRange = -6f..12f,
                                onValueChange = { v -> onUpdateConfig { it.copy(bassDb = v) } },
                                accentColor = AmberGold,
                                icon = Icons.Rounded.Speaker,
                                testTag = "fx_bass_slider"
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_depth_label),
                                valueText = "${(config.bodyAmount * 100).roundToInt()}%",
                                value = config.bodyAmount,
                                valueRange = 0f..1f,
                                onValueChange = { v -> onUpdateConfig { it.copy(bodyAmount = v) } },
                                accentColor = AmberSoft,
                                icon = Icons.Rounded.GraphicEq,
                                testTag = "fx_body_slider"
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_comp_label),
                                valueText = "${(config.compressionAmount * 100).roundToInt()}%",
                                value = config.compressionAmount,
                                valueRange = 0f..1f,
                                onValueChange = { v -> onUpdateConfig { it.copy(compressionAmount = v) } },
                                accentColor = AmberGold,
                                icon = Icons.Rounded.Compress,
                                testTag = "fx_compression_slider"
                            )
                        }
                    }

                    else -> {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            StudioSliderRow(
                                label = stringResource(R.string.fx_eq_low),
                                valueText = String.format(Locale.US, "%+.0f", config.eqLowDb),
                                value = config.eqLowDb,
                                valueRange = -12f..12f,
                                onValueChange = { v -> onUpdateConfig { it.copy(eqLowDb = v) } },
                                accentColor = AmberGold,
                                icon = Icons.Rounded.Equalizer
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_eq_mid),
                                valueText = String.format(Locale.US, "%+.0f", config.eqMidDb),
                                value = config.eqMidDb,
                                valueRange = -12f..12f,
                                onValueChange = { v -> onUpdateConfig { it.copy(eqMidDb = v) } },
                                accentColor = AmberSoft,
                                icon = Icons.Rounded.Equalizer
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_eq_high),
                                valueText = String.format(Locale.US, "%+.0f", config.eqHighDb),
                                value = config.eqHighDb,
                                valueRange = -12f..12f,
                                onValueChange = { v -> onUpdateConfig { it.copy(eqHighDb = v) } },
                                accentColor = AmberGold,
                                icon = Icons.Rounded.Equalizer
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_warmth_label),
                                valueText = "${(config.warmthAmount * 100).roundToInt()}%",
                                value = config.warmthAmount,
                                valueRange = 0f..1f,
                                onValueChange = { v -> onUpdateConfig { it.copy(warmthAmount = v) } },
                                accentColor = AmberGold,
                                icon = Icons.Rounded.WbSunny
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_clarity_label),
                                valueText = "${(config.clarityAmount * 100).roundToInt()}%",
                                value = config.clarityAmount,
                                valueRange = 0f..1f,
                                onValueChange = { v -> onUpdateConfig { it.copy(clarityAmount = v) } },
                                accentColor = AmberSoft,
                                icon = Icons.Rounded.HighQuality
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_echo_label),
                                valueText = "${(config.echoAmount * 100).roundToInt()}%",
                                value = config.echoAmount,
                                valueRange = 0f..1f,
                                onValueChange = { v -> onUpdateConfig { it.copy(echoAmount = v) } },
                                accentColor = AmberGold,
                                icon = Icons.Rounded.AutoAwesome
                            )

                            StudioSliderRow(
                                label = stringResource(R.string.fx_spatial_label),
                                valueText = "${(config.spatialAmount * 100).roundToInt()}%",
                                value = config.spatialAmount,
                                valueRange = 0f..1f,
                                onValueChange = { v -> onUpdateConfig { it.copy(spatialAmount = v) } },
                                accentColor = AmberSoft,
                                icon = Icons.Rounded.SpatialAudio
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
