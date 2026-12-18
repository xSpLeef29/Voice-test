package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioClip
import com.example.model.VoiceArchetype
import com.example.model.VoiceCharacter
import com.example.ui.components.CartoonCharacterAvatar
import com.example.ui.components.EmptyClipPromptCard
import com.example.ui.components.FlowSpectrumVisualizer
import com.example.ui.components.GlassCard
import com.example.ui.components.StudioScreenHeader
import com.example.ui.components.StudioSliderRow
import com.example.ui.components.studioPressScale
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private data class CharacterMeta(
    val character: VoiceCharacter,
    val titleRes: Int,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun VoiceChangerScreen(
    activeClip: AudioClip?,
    selectedCharacter: VoiceCharacter,
    wetDryMix: Float,
    isProcessing: Boolean,
    isPlaying: Boolean,
    playbackSpectrumFlow: StateFlow<List<Float>>,
    onSelectCharacter: (VoiceCharacter) -> Unit,
    onWetDryChange: (Float) -> Unit,
    onPreviewToggle: () -> Unit,
    onSaveClip: () -> Unit,
    onSaveAndSendToEffects: () -> Unit,
    onGoToRecord: () -> Unit,
    onImportFile: () -> Unit,
    onGoToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val characters = remember {
        listOf(
            CharacterMeta(VoiceCharacter.WOMAN, R.string.vc_char_woman, Icons.Rounded.Face3, AmberSoft),
            CharacterMeta(VoiceCharacter.CHILD, R.string.vc_char_child, Icons.Rounded.ChildCare, AmberGold),
            CharacterMeta(VoiceCharacter.MAN, R.string.vc_char_man, Icons.Rounded.Face, AmberSoft),
            CharacterMeta(VoiceCharacter.ROBOT, R.string.vc_char_robot, Icons.Rounded.SmartToy, AmberGold),
            CharacterMeta(VoiceCharacter.MONSTER, R.string.vc_char_monster, Icons.Rounded.Whatshot, AmberSoft),
            CharacterMeta(VoiceCharacter.CINEMATIC, R.string.vc_char_cinematic, Icons.Rounded.Movie, AmberGold),
            CharacterMeta(VoiceCharacter.CLASSIC_RADIO, R.string.vc_char_radio, Icons.Rounded.Radio, AmberSoft),
            CharacterMeta(VoiceCharacter.ALIEN_SPACE, R.string.vc_char_space, Icons.Rounded.RocketLaunch, AmberGold),
            CharacterMeta(VoiceCharacter.CHIPMUNK_FAST, R.string.vc_char_chipmunk, Icons.Rounded.Bolt, AmberSoft),
            CharacterMeta(VoiceCharacter.ORIGINAL, R.string.vc_char_original, Icons.Rounded.GraphicEq, AmberGold)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StudioScreenHeader(
            title = stringResource(R.string.vc_screen_title),
            subtitle = "",
            icon = Icons.Rounded.RecordVoiceOver,
            accentColor = AmberGold
        )

        if (activeClip == null) {
            EmptyClipPromptCard(
                title = "اختر مقطعاً أولاً",
                description = "سجّل صوتاً أو استورد ملفاً لتطبيق شخصيات الصوت",
                onGoToRecord = onGoToRecord,
                onImportFile = onImportFile,
                onGoToLibrary = onGoToLibrary
            )
        } else {
            // Clean 2-column character cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                characters.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { item ->
                            VoiceCharacterCard(
                                meta = item,
                                selected = selectedCharacter == item.character,
                                onClick = { onSelectCharacter(item.character) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Preview & Save Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                accentBorderColor = AmberGold.copy(alpha = 0.40f)
            ) {
                StudioSliderRow(
                    label = stringResource(R.string.vc_wet_dry_label),
                    valueText = "${(wetDryMix * 100).roundToInt()}%",
                    value = wetDryMix,
                    valueRange = 0f..1f,
                    onValueChange = onWetDryChange,
                    accentColor = AmberGold,
                    icon = Icons.Rounded.AutoFixHigh,
                    testTag = "voice_wet_dry_slider"
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowSpectrumVisualizer(
                    spectrumFlow = playbackSpectrumFlow,
                    isActive = isPlaying,
                    primaryColor = AmberGold,
                    secondaryColor = AmberSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onPreviewToggle,
                    enabled = !isProcessing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = ObsidianDeep
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("voice_preview_button")
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianDeep, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) stringResource(R.string.vc_stop_preview_btn)
                            else stringResource(R.string.vc_preview_btn),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onSaveClip,
                        enabled = !isProcessing,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = AmberContainer,
                            contentColor = AmberSoft
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("voice_save_clip_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.vc_save_clip_btn), style = MaterialTheme.typography.labelMedium)
                    }

                    OutlinedButton(
                        onClick = onSaveAndSendToEffects,
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("voice_send_effects_button")
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.send_to_effects), style = MaterialTheme.typography.labelMedium, color = AmberSoft)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun VoiceCharacterCard(
    meta: CharacterMeta,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "char_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) meta.accent else GlassBorderSubtle,
        label = "char_border"
    )
    val shape = remember { RoundedCornerShape(20.dp) }
    val interaction = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .studioPressScale(interaction)
            .scale(scale)
            .height(74.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(meta.accent.copy(alpha = 0.22f), GlassSurface))
                } else {
                    Brush.horizontalGradient(listOf(GlassSurface, ObsidianDeep.copy(alpha = 0.78f)))
                }
            )
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp)
            .testTag("voice_character_${meta.character.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val cartoonArchetype = when (meta.character) {
            VoiceCharacter.WOMAN -> VoiceArchetype.YOUNG_WOMAN
            VoiceCharacter.CHILD -> VoiceArchetype.BOY
            VoiceCharacter.MAN -> VoiceArchetype.YOUNG_MAN
            else -> null
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(meta.accent.copy(alpha = if (selected) 0.24f else 0.13f))
                .border(1.dp, meta.accent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (cartoonArchetype != null) {
                CartoonCharacterAvatar(
                    archetype = cartoonArchetype,
                    seedKey = meta.character.id,
                    accentColor = meta.accent,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = meta.icon,
                    contentDescription = stringResource(meta.titleRes),
                    tint = meta.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = stringResource(meta.titleRes),
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
