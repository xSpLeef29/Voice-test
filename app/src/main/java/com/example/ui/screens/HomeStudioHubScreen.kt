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
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.model.ArabDialect
import com.example.model.AudioClip
import com.example.model.StudioTab
import com.example.model.VoiceArchetype
import com.example.ui.components.CartoonCharacterAvatar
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
    isGuest: Boolean = false,
    activeClip: AudioClip?,
    clipsCount: Int,
    cloudProjectsCount: Int,
    isPlaying: Boolean,
    playbackPositionMsFlow: StateFlow<Long>,
    onTogglePlay: () -> Unit,
    onOpenTab: (StudioTab) -> Unit,
    onImportAudioDirect: () -> Unit,
    onLinkGoogleAccount: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cards = remember(clipsCount, cloudProjectsCount, isGuest, onOpenTab, onImportAudioDirect) {
        listOf(
            HubCardSpec(
                title = "أصوات واللهجات AI",
                subtitle = "58 صوتاً • 18 لهجة، نساء وأطفال",
                icon = Icons.Rounded.AutoAwesome,
                accent = AmberGold,
                tag = "hub_card_tts",
                onClick = { onOpenTab(StudioTab.TTS) }
            ),
            HubCardSpec(
                title = "التسجيل",
                subtitle = "سجّل صوتك بنقاء وعزل ذكي",
                icon = Icons.Rounded.Mic,
                accent = AmberSoft,
                tag = "hub_card_record",
                onClick = { onOpenTab(StudioTab.RECORD) }
            ),
            HubCardSpec(
                title = "تغيير الصوت",
                subtitle = "10 شخصيات كرتونية واحترافية",
                icon = Icons.Rounded.RecordVoiceOver,
                accent = AmberGold,
                tag = "hub_card_voice_changer",
                onClick = { onOpenTab(StudioTab.VOICE_CHANGER) }
            ),
            HubCardSpec(
                title = "استيراد ملف",
                subtitle = "اختر صوتاً من جهازك للمعالجة",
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
                    isGuest && clipsCount > 0 -> "$clipsCount ملفات محلية"
                    isGuest -> "محلية مؤقتة • قص ودمج"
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Compact Luxury Studio Account & Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, GlassBorderBright, RoundedCornerShape(24.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.studio_hero_gold_1797017764624),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.38f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianDeep.copy(alpha = 0.52f),
                                ObsidianDeep.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(AmberGold, AmberSoft)),
                                CircleShape
                            )
                    ) {
                        val fallbackAvatar: @Composable () -> Unit = {
                            CartoonCharacterAvatar(
                                archetype = if (isGuest) VoiceArchetype.YOUNG_MAN else VoiceArchetype.NARRATOR_PRO,
                                dialect = ArabDialect.SA,
                                seedKey = userDisplayName,
                                accentColor = AmberGold,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (!userPhotoUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(userPhotoUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = userDisplayName,
                                contentScale = ContentScale.Crop,
                                loading = { fallbackAvatar() },
                                error = { fallbackAvatar() },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            fallbackAvatar()
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = userDisplayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = if (isGuest) {
                                    ObsidianDeep.copy(alpha = 0.72f)
                                } else {
                                    AmberGold.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(50),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isGuest) GlassBorderBright else AmberGold.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isGuest) Icons.Rounded.PersonOutline else Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (isGuest) TextSecondary else AmberGold,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = stringResource(
                                            if (isGuest) R.string.hub_account_guest else R.string.hub_account_synced
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isGuest) TextSecondary else AmberSoft
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianDeep.copy(alpha = 0.68f))
                            .border(1.dp, GlassBorderBright, CircleShape)
                            .testTag("hub_signout_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "تسجيل الخروج",
                            tint = AmberSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (isGuest) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianDeep.copy(alpha = 0.78f))
                            .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.hub_guest_banner),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = AmberGold,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(34.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onLinkGoogleAccount)
                                .testTag("hub_guest_google_btn")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.hub_guest_link_google),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ObsidianDeep
                                )
                            }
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
                            modifier = Modifier.testTag("hub_active_play_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(AmberGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "تشغيل",
                                    tint = ObsidianDeep
                                )
                            }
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
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
