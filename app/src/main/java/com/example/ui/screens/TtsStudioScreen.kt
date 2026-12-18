package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioClip
import com.example.model.CreatorVoiceCatalog
import com.example.model.CreatorVoiceProfile
import com.example.model.TtsTone
import com.example.ui.components.FlowSpectrumVisualizer
import com.example.ui.components.GlassCard
import com.example.ui.components.StudioScreenHeader
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.studioPressScale
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@Composable
fun TtsStudioScreen(
    text: String,
    selectedCreator: CreatorVoiceProfile,
    youTubersTabSelected: Boolean,
    useCloudAiVoice: Boolean,
    tone: TtsTone,
    rate: Float,
    pitch: Float,
    ttsReady: Boolean,
    isGenerating: Boolean,
    isGeneratingAiScript: Boolean,
    aiTtsError: String?,
    generatedClip: AudioClip?,
    isPlaying: Boolean,
    playbackSpectrumFlow: StateFlow<List<Float>>,
    onTextChange: (String) -> Unit,
    onSelectCreator: (CreatorVoiceProfile) -> Unit,
    onSelectTabMode: (Boolean) -> Unit,
    onToggleCloudAiVoice: (Boolean) -> Unit,
    onGenerateAiScript: () -> Unit,
    onSelectTone: (TtsTone) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onGenerateAndPlay: () -> Unit,
    onTogglePlay: () -> Unit,
    onShareClip: (AudioClip) -> Unit,
    onSendToEffects: (AudioClip) -> Unit,
    onSendToVoiceChanger: (AudioClip) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeRoster = if (youTubersTabSelected) {
        CreatorVoiceCatalog.minecraftYouTubers
    } else {
        CreatorVoiceCatalog.studioProVoices
    }
    val selectedAccent = Color(selectedCreator.accentColorHex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudioScreenHeader(
            title = stringResource(R.string.tts_screen_title),
            subtitle = if (useCloudAiVoice) stringResource(R.string.tts_subtitle_ai) else stringResource(R.string.tts_subtitle_local),
            icon = Icons.Rounded.TextFields,
            accentColor = AmberGold
        )

        // Card 1: Voice Engine + Arab Minecraft YouTubers Gallery
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            accentBorderColor = selectedAccent.copy(alpha = 0.42f)
        ) {
            // Realistic AI vs Local Device Engine Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianDeep.copy(alpha = 0.72f))
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                EngineModePill(
                    label = stringResource(R.string.tts_engine_ai),
                    icon = Icons.Rounded.Psychology,
                    selected = useCloudAiVoice,
                    accent = AmberGold,
                    onClick = { onToggleCloudAiVoice(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tts_engine_ai_btn")
                )
                EngineModePill(
                    label = stringResource(R.string.tts_engine_local),
                    icon = Icons.Rounded.PhoneAndroid,
                    selected = !useCloudAiVoice,
                    accent = AmberSoft,
                    onClick = { onToggleCloudAiVoice(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tts_engine_local_btn")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Category Switch: Minecraft YouTubers vs Pro Studio Voices
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (youTubersTabSelected) AmberContainer else ObsidianDeep.copy(alpha = 0.52f)
                        )
                        .border(
                            1.dp,
                            if (youTubersTabSelected) AmberGold.copy(alpha = 0.7f) else GlassBorderSubtle,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTabMode(true) }
                        .testTag("tts_tab_youtubers"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = if (youTubersTabSelected) AmberGold else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.tts_tab_youtubers),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (youTubersTabSelected) AmberSoft else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (!youTubersTabSelected) AmberContainer else ObsidianDeep.copy(alpha = 0.52f)
                        )
                        .border(
                            1.dp,
                            if (!youTubersTabSelected) AmberGold.copy(alpha = 0.7f) else GlassBorderSubtle,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectTabMode(false) }
                        .testTag("tts_tab_studio"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = if (!youTubersTabSelected) AmberGold else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.tts_tab_studio),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!youTubersTabSelected) AmberSoft else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Horizontal Avatar Gallery with Real Official YouTube Channel Avatars
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(activeRoster, key = { it.id }) { creator ->
                    CreatorAvatarTile(
                        creator = creator,
                        selected = creator.id == selectedCreator.id,
                        onClick = { onSelectCreator(creator) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Creator Spotlight Card with Avatar + AI Script Generator
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                selectedAccent.copy(alpha = 0.14f),
                                ObsidianDeep.copy(alpha = 0.78f)
                            )
                        )
                    )
                    .border(1.dp, selectedAccent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CreatorChannelAvatar(
                        creator = selectedCreator,
                        size = 54.dp,
                        borderColor = selectedAccent
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedCreator.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${selectedCreator.handle} • ${selectedCreator.categoryTag}",
                            style = MaterialTheme.typography.bodySmall,
                            color = selectedAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = ObsidianDeep.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorderBright),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTextChange(selectedCreator.sampleIntroLine) }
                            .testTag("tts_apply_sample_line")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.tts_sample_line_btn),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = selectedAccent.copy(alpha = 0.20f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, selectedAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isGeneratingAiScript && !isGenerating) {
                                onGenerateAiScript()
                            }
                            .testTag("tts_ai_write_script_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isGeneratingAiScript) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = selectedAccent,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = selectedAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isGeneratingAiScript) {
                                    stringResource(R.string.tts_ai_writing)
                                } else {
                                    stringResource(R.string.tts_ai_write_btn)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = selectedAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Arabic Script Input
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            accentBorderColor = AmberGold.copy(alpha = 0.35f)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.tts_input_hint),
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                minLines = 3,
                maxLines = 6,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberGold,
                    unfocusedBorderColor = GlassBorderBright,
                    focusedContainerColor = ObsidianDeep.copy(alpha = 0.55f),
                    unfocusedContainerColor = ObsidianDeep.copy(alpha = 0.40f),
                    cursorColor = AmberGold
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tts_text_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${text.length} حرف",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = if (useCloudAiVoice) "نطق طبيعي واقعي بالذكاء الاصطناعي" else "توليد محلي سريع بدون إنترنت",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSoft
                )
            }
        }

        // Card 3: Voice Controls, Tone & Realistic Generation CTA
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            StudioSliderRow(
                label = stringResource(R.string.tts_rate_label),
                valueText = String.format(Locale.US, "%.2fx", rate),
                value = rate,
                valueRange = 0.7f..1.5f,
                onValueChange = onRateChange,
                accentColor = AmberGold,
                icon = Icons.Rounded.Speed,
                testTag = "tts_rate_slider"
            )

            StudioSliderRow(
                label = stringResource(R.string.tts_pitch_label),
                valueText = String.format(Locale.US, "%.2fx", pitch),
                value = pitch,
                valueRange = 0.75f..1.35f,
                onValueChange = onPitchChange,
                accentColor = AmberSoft,
                icon = Icons.Rounded.GraphicEq,
                testTag = "tts_pitch_slider"
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tones = listOf(
                    TtsTone.CLEAR to R.string.tts_tone_clear,
                    TtsTone.WARM to R.string.tts_tone_warm,
                    TtsTone.ENERGETIC to R.string.tts_tone_energetic
                )
                tones.forEach { (t, resId) ->
                    val selected = tone == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AmberContainer else ObsidianDeep.copy(alpha = 0.55f))
                            .border(
                                1.dp,
                                if (selected) AmberGold.copy(alpha = 0.65f) else GlassBorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectTone(t) }
                            .testTag("tts_tone_${t.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(resId),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) AmberSoft else TextSecondary
                        )
                    }
                }
            }

            AnimatedVisibility(visible = aiTtsError != null) {
                aiTtsError?.let { err ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CrimsonContainer.copy(alpha = 0.85f))
                            .border(1.dp, CrimsonPulse.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonPulse
                        )
                        if (useCloudAiVoice && ttsReady) {
                            OutlinedButton(
                                onClick = { onToggleCloudAiVoice(false) },
                                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(38.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.tts_switch_to_local_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberGold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val buttonEnabled = !isGenerating && (useCloudAiVoice || ttsReady)
            Button(
                onClick = onGenerateAndPlay,
                enabled = buttonEnabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (useCloudAiVoice) selectedAccent else AmberGold,
                    contentColor = ObsidianDeep
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("tts_generate_button")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ObsidianDeep,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (useCloudAiVoice) {
                            stringResource(R.string.tts_ai_generating)
                        } else {
                            stringResource(R.string.tts_generating)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useCloudAiVoice) {
                            "توليد بصوت ${selectedCreator.displayName}"
                        } else {
                            stringResource(R.string.tts_generate_btn)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Card 4: Generated Audio Result Player & Studio Routing
        AnimatedVisibility(visible = generatedClip != null) {
            generatedClip?.let { clip ->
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
                        Text(
                            text = clip.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onTogglePlay,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberSoft
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("tts_play_result_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPlaying) "إيقاف" else "تشغيل")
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
                            .height(42.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onShareClip(clip) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GlassBorderBright),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("tts_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(stringResource(R.string.tts_share_btn), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }

                        FilledTonalButton(
                            onClick = { onSendToVoiceChanger(clip) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GlassSurfaceStrong,
                                contentColor = AmberSoft
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("tts_to_voice_changer_btn")
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("تغيير الصوت", style = MaterialTheme.typography.labelMedium)
                        }

                        FilledTonalButton(
                            onClick = { onSendToEffects(clip) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberSoft
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("tts_to_effects_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("المؤثرات", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun EngineModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) accent.copy(alpha = 0.65f) else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else TextSecondary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) accent else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CreatorAvatarTile(
    creator: CreatorVoiceProfile,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(creator.accentColorHex)
    val shape = remember { RoundedCornerShape(18.dp) }
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .studioPressScale(interaction)
            .width(118.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.22f), ObsidianDeep.copy(alpha = 0.90f))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(GlassSurfaceStrong, ObsidianDeep.copy(alpha = 0.72f))
                    )
                }
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else GlassBorderSubtle,
                shape = shape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(10.dp)
            .testTag("tts_creator_${creator.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            CreatorChannelAvatar(
                creator = creator,
                size = 58.dp,
                borderColor = if (selected) accent else GlassBorderBright
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ObsidianDeep)
                        .padding(1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = creator.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = creator.handle,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CreatorChannelAvatar(
    creator: CreatorVoiceProfile,
    size: Dp,
    borderColor: Color
) {
    val accent = Color(creator.accentColorHex)
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.30f), ObsidianDeep)
                )
            )
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (creator.avatarUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(creator.avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = creator.displayName,
                contentScale = ContentScale.Crop,
                loading = {
                    CreatorMonogramFallback(creator = creator, accent = accent)
                },
                error = {
                    CreatorMonogramFallback(creator = creator, accent = accent)
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CreatorMonogramFallback(creator = creator, accent = accent)
        }
    }
}

@Composable
private fun CreatorMonogramFallback(
    creator: CreatorVoiceProfile,
    accent: Color
) {
    val initial = creator.displayName.trim().firstOrNull()?.toString() ?: "ص"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.32f), ObsidianDeep)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleLarge,
            color = accent
        )
    }
}
