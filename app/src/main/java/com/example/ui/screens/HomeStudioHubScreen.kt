package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AudioClip
import com.example.model.StudioTab
import com.example.ui.components.FlowDurationText
import com.example.ui.components.SourceTypeBadge
import com.example.ui.components.studioPressScale
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow

private data class HubCardSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun HomeStudioHubScreen(
    userDisplayName: String,
    userPhotoUrl: String?,
    activeClip: AudioClip?,
    clipsCount: Int,
    cloudProjectsCount: Int,
    isPlaying: Boolean,
    playbackPositionMsFlow: StateFlow<Long>,
    onTogglePlay: () -> Unit,
    onOpenTab: (StudioTab) -> Unit,
    onImportAudioDirect: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cards = remember(clipsCount, cloudProjectsCount, onOpenTab, onImportAudioDirect) {
        listOf(
            HubCardSpec(
                title = "أصوات اليوتيوبرز AI",
                subtitle = "يوري، أمير سلاو، إيستيوب والمزيد",
                icon = Icons.Rounded.AutoAwesome,
                accent = AmberGold,
                tag = "hub_card_tts",
                onClick = { onOpenTab(StudioTab.TTS) }
            ),
            HubCardSpec(
                title = "التسجيل",
                subtitle = "سجّل صوتك بنقاء",
                icon = Icons.Rounded.Mic,
                accent = AmberSoft,
                tag = "hub_card_record",
                onClick = { onOpenTab(StudioTab.RECORD) }
            ),
            HubCardSpec(
                title = "تغيير الصوت",
                subtitle = "10 شخصيات صوتية مبتكرة",
                icon = Icons.Rounded.RecordVoiceOver,
                accent = AmberGold,
                tag = "hub_card_voice_changer",
                onClick = { onOpenTab(StudioTab.VOICE_CHANGER) }
            ),
            HubCardSpec(
                title = "استيراد ملف",
                subtitle = "اختر صوتاً من جهازك",
                icon = Icons.Rounded.FileOpen,
                accent = AmberSoft,
                tag = "hub_card_import",
                onClick = onImportAudioDirect
            ),
            HubCardSpec(
                title = "المؤثرات",
                subtitle = "الحرم، سينما، إذاعة و3D",
                icon = Icons.Rounded.Tune,
                accent = AmberGold,
                tag = "hub_card_effects",
                onClick = { onOpenTab(StudioTab.EFFECTS) }
            ),
            HubCardSpec(
                title = "المكتبة",
                subtitle = when {
                    clipsCount > 0 -> "$clipsCount ملفات • $cloudProjectsCount سحابياً"
                    cloudProjectsCount > 0 -> "$cloudProjectsCount مشاريع سحابية"
                    else -> "ملفاتك والقص والدمج"
                },
                icon = Icons.Rounded.LibraryMusic,
                accent = AmberSoft,
                tag = "hub_card_library",
                onClick = { onOpenTab(StudioTab.LIBRARY) }
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Real Photography Studio Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .border(1.dp, GlassBorderBright, RoundedCornerShape(26.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.studio_hero_gold_1797017764624),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.46f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianDeep.copy(alpha = 0.45f),
                                ObsidianDeep.copy(alpha = 0.90f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(AmberGold, AmberSoft)),
                                CircleShape
                            )
                    ) {
                        if (!userPhotoUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(userPhotoUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = userDisplayName,
                                contentScale = ContentScale.Crop,
                                error = {
                                    Image(
                                        painter = painterResource(id = R.drawable.studio_mic_emblem_1797017763247),
                                        contentDescription = stringResource(R.string.app_name),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.studio_mic_emblem_1797017763247),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "أهلاً، $userDisplayName",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        color = ObsidianDeep.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onSignOut)
                            .testTag("hub_signout_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "تسجيل الخروج",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "خروج",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                if (activeClip != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianDeep.copy(alpha = 0.80f))
                            .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AmberGold)
                                .testTag("hub_active_play_btn")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "تشغيل",
                                tint = ObsidianDeep
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeClip.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            FlowDurationText(
                                positionMsFlow = playbackPositionMsFlow,
                                durationMs = activeClip.durationMs,
                                color = AmberSoft
                            )
                        }
                        SourceTypeBadge(sourceType = activeClip.sourceType)
                    }
                }
            }
        }

        // Clean 2-Column Symmetrical Cards
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            cards.chunked(2).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowCards.forEach { card ->
                        DedicatedStudioCard(
                            spec = card,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun DedicatedStudioCard(
    spec: HubCardSpec,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(24.dp) }
    val interaction = remember { MutableInteractionSource() }
    val bgBrush = remember {
        Brush.verticalGradient(
            colors = listOf(GlassSurface, ObsidianDeep.copy(alpha = 0.88f))
        )
    }
    val borderBrush = remember(spec.accent) {
        Brush.linearGradient(
            listOf(spec.accent.copy(alpha = 0.40f), GlassBorderSubtle)
        )
    }

    Box(
        modifier = modifier
            .studioPressScale(interaction)
            .height(148.dp)
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(interactionSource = interaction, indication = null, onClick = spec.onClick)
            .testTag(spec.tag)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(spec.accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.82f, size.height * 0.18f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.82f, size.height * 0.18f),
                radius = size.width * 0.65f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(spec.accent.copy(alpha = 0.14f))
                    .border(1.dp, spec.accent.copy(alpha = 0.36f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.title,
                    tint = spec.accent,
                    modifier = Modifier.size(23.dp)
                )
            }

            Column {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
