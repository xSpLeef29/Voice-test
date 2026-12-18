package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.ArabDialect
import com.example.model.AudioClip
import com.example.model.CreatorVoiceCatalog
import com.example.model.CreatorVoiceProfile
import com.example.model.DialectDepth
import com.example.model.StudioVoiceRoom
import com.example.model.TtsCategoryTab
import com.example.model.TtsQualityMode
import com.example.model.TtsTone
import com.example.model.VoiceAgeGroup
import com.example.model.VoiceGender
import com.example.ui.components.CartoonCharacterAvatar
import com.example.ui.components.DialectFlagBadge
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
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TtsStudioScreen(
    text: String,
    selectedCreator: CreatorVoiceProfile,
    categoryTab: TtsCategoryTab,
    genderFilter: VoiceGender?,
    ageFilter: VoiceAgeGroup?,
    dialectFilter: ArabDialect?,
    dialectDepth: DialectDepth,
    studioRoom: StudioVoiceRoom,
    qualityMode: TtsQualityMode,
    warmthBoost: Float,
    clarityBoost: Float,
    useCloudAiVoice: Boolean,
    tone: TtsTone,
    rate: Float,
    pitch: Float,
    ttsReady: Boolean,
    isGenerating: Boolean,
    isGeneratingAiScript: Boolean,
    previewingCreatorId: String?,
    previewLoadingCreatorId: String?,
    aiTtsError: String?,
    generatedClip: AudioClip?,
    isPlaying: Boolean,
    playbackSpectrumFlow: StateFlow<List<Float>>,
    onTextChange: (String) -> Unit,
    onSelectCreator: (CreatorVoiceProfile) -> Unit,
    onSelectCategoryTab: (TtsCategoryTab) -> Unit,
    onSelectGenderFilter: (VoiceGender?) -> Unit,
    onSelectAgeFilter: (VoiceAgeGroup?) -> Unit,
    onSelectDialectFilter: (ArabDialect?) -> Unit,
    onSelectDialectDepth: (DialectDepth) -> Unit,
    onSelectStudioRoom: (StudioVoiceRoom) -> Unit,
    onSelectQualityMode: (TtsQualityMode) -> Unit,
    onApplyQuickTemplate: (String) -> Unit,
    onWarmthChange: (Float) -> Unit,
    onClarityChange: (Float) -> Unit,
    onResetTuning: () -> Unit,
    onToggleCloudAiVoice: (Boolean) -> Unit,
    onPreviewVoice: (CreatorVoiceProfile) -> Unit,
    onGenerateAiScript: (Boolean) -> Unit,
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
    var showAdvancedTuning by rememberSaveable { mutableStateOf(false) }

    val baseRoster = when (categoryTab) {
        TtsCategoryTab.DIALECTS -> CreatorVoiceCatalog.dialectVoices
        TtsCategoryTab.STUDIO -> CreatorVoiceCatalog.studioProVoices
    }
    val activeRoster = remember(categoryTab, genderFilter, ageFilter, dialectFilter) {
        baseRoster.filter { voice ->
            val genderOk = genderFilter == null || voice.gender == genderFilter
            val ageOk = ageFilter == null || voice.ageGroup == ageFilter
            val dialectOk = categoryTab != TtsCategoryTab.DIALECTS ||
                dialectFilter == null ||
                voice.dialect == dialectFilter
            genderOk && ageOk && dialectOk
        }.ifEmpty {
            baseRoster.filter {
                categoryTab != TtsCategoryTab.DIALECTS || dialectFilter == null || it.dialect == dialectFilter
            }.ifEmpty { baseRoster }
        }
    }

    val isSelectedPreviewing = previewingCreatorId == selectedCreator.id && isPlaying
    val isSelectedPreviewLoading = previewLoadingCreatorId == selectedCreator.id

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

        // Card 1: Engine Switch, Categories, Dialect Flags & Per-Voice Instant Preview Gallery
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            accentBorderColor = AmberGold.copy(alpha = 0.40f)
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

            // Ultra-Fast vs Studio HD Speed Switcher
            AnimatedVisibility(visible = useCloudAiVoice) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipPill(
                        label = stringResource(R.string.tts_quality_fast),
                        icon = Icons.Rounded.Bolt,
                        selected = qualityMode == TtsQualityMode.FAST,
                        onClick = { onSelectQualityMode(TtsQualityMode.FAST) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tts_quality_fast_btn")
                    )
                    FilterChipPill(
                        label = stringResource(R.string.tts_quality_hd),
                        icon = Icons.Rounded.GraphicEq,
                        selected = qualityMode == TtsQualityMode.STUDIO_HD,
                        onClick = { onSelectQualityMode(TtsQualityMode.STUDIO_HD) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tts_quality_hd_btn")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2 Clean Category Tabs: Arab Dialects | Studio Pro
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryTabChip(
                    label = stringResource(R.string.tts_tab_dialects),
                    icon = Icons.Rounded.Public,
                    selected = categoryTab == TtsCategoryTab.DIALECTS,
                    onClick = { onSelectCategoryTab(TtsCategoryTab.DIALECTS) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tts_tab_dialects")
                )
                CategoryTabChip(
                    label = stringResource(R.string.tts_tab_studio),
                    icon = Icons.Rounded.Mic,
                    selected = categoryTab == TtsCategoryTab.STUDIO,
                    onClick = { onSelectCategoryTab(TtsCategoryTab.STUDIO) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tts_tab_studio")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Clean Single-Row Age & Gender Filter (All, Men, Women, Kids, Elders)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                item(key = "filter_all") {
                    FilterChipPill(
                        label = "${stringResource(R.string.tts_filter_all)} (${baseRoster.size})",
                        selected = genderFilter == null && ageFilter == null,
                        onClick = {
                            onSelectGenderFilter(null)
                            onSelectAgeFilter(null)
                        },
                        modifier = Modifier.testTag("tts_gender_all")
                    )
                }
                item(key = "filter_male") {
                    FilterChipPill(
                        label = stringResource(R.string.tts_filter_male),
                        selected = genderFilter == VoiceGender.MALE && ageFilter == null,
                        onClick = {
                            onSelectGenderFilter(VoiceGender.MALE)
                            onSelectAgeFilter(null)
                        },
                        modifier = Modifier.testTag("tts_gender_male")
                    )
                }
                item(key = "filter_female") {
                    FilterChipPill(
                        label = stringResource(R.string.tts_filter_female),
                        selected = genderFilter == VoiceGender.FEMALE && ageFilter == null,
                        onClick = {
                            onSelectGenderFilter(VoiceGender.FEMALE)
                            onSelectAgeFilter(null)
                        },
                        modifier = Modifier.testTag("tts_gender_female")
                    )
                }
                item(key = "filter_child") {
                    FilterChipPill(
                        label = stringResource(R.string.tts_filter_child),
                        selected = ageFilter == VoiceAgeGroup.CHILD,
                        onClick = {
                            onSelectAgeFilter(VoiceAgeGroup.CHILD)
                            onSelectGenderFilter(null)
                        },
                        modifier = Modifier.testTag("tts_age_child")
                    )
                }
                item(key = "filter_elder") {
                    FilterChipPill(
                        label = stringResource(R.string.tts_filter_elder),
                        selected = ageFilter == VoiceAgeGroup.ELDER,
                        onClick = {
                            onSelectAgeFilter(VoiceAgeGroup.ELDER)
                            onSelectGenderFilter(null)
                        },
                        modifier = Modifier.testTag("tts_age_elder")
                    )
                }
            }

            // Dialect Flag Picker Row (only when Dialects tab is active)
            AnimatedVisibility(visible = categoryTab == TtsCategoryTab.DIALECTS) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item(key = "all_dialects") {
                            val selected = dialectFilter == null
                            Surface(
                                color = if (selected) AmberContainer else ObsidianDeep.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AmberGold.copy(alpha = 0.72f) else GlassBorderSubtle
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDialectFilter(null) }
                                    .testTag("dialect_filter_all")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = if (selected) AmberGold else TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "كل الدول",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) AmberSoft else TextSecondary
                                    )
                                }
                            }
                        }

                        items(ArabDialect.entries, key = { it.code }) { dialect ->
                            val selected = dialectFilter == dialect
                            Surface(
                                color = if (selected) AmberContainer else ObsidianDeep.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AmberGold.copy(alpha = 0.72f) else GlassBorderSubtle
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectDialectFilter(dialect) }
                                    .testTag("dialect_filter_${dialect.code.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DialectFlagBadge(dialect = dialect, width = 22.dp, height = 15.dp)
                                    Text(
                                        text = dialect.labelAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) AmberSoft else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Voice Cards Gallery — each card has Cartoon Portrait + Flag + Instant Preview Button
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = activeRoster,
                    key = { it.id },
                    contentType = { "creator_tile" }
                ) { creator ->
                    CreatorAvatarTile(
                        creator = creator,
                        selected = creator.id == selectedCreator.id,
                        isPreviewing = previewingCreatorId == creator.id && isPlaying,
                        isPreviewLoading = previewLoadingCreatorId == creator.id,
                        onClick = { onSelectCreator(creator) },
                        onPreviewClick = { onPreviewVoice(creator) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Selected Voice Spotlight Card with Flag, Instant Preview & AI Dialect Tools
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                AmberGold.copy(alpha = 0.14f),
                                ObsidianDeep.copy(alpha = 0.80f)
                            )
                        )
                    )
                    .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
                        borderColor = AmberGold
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DialectFlagBadge(dialect = selectedCreator.dialect, width = 26.dp, height = 18.dp)
                            Text(
                                text = selectedCreator.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${selectedCreator.dialect.labelAr} • ${selectedCreator.gender.labelAr} • ${selectedCreator.categoryTag}",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberSoft,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Dedicated Spotlight Preview Button
                    Surface(
                        color = if (isSelectedPreviewing) AmberGold else AmberContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isGenerating) { onPreviewVoice(selectedCreator) }
                            .testTag("tts_spotlight_preview_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSelectedPreviewLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = AmberSoft,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isSelectedPreviewing) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.tts_preview_btn),
                                    tint = if (isSelectedPreviewing) ObsidianDeep else AmberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isSelectedPreviewLoading -> "تحميل"
                                    isSelectedPreviewing -> stringResource(R.string.tts_preview_stop)
                                    else -> stringResource(R.string.tts_preview_btn)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelectedPreviewing) ObsidianDeep else AmberSoft
                            )
                        }
                    }
                }

                if (selectedCreator.dialect != ArabDialect.MSA) {
                    Text(
                        text = "نطق ومفردات اللهجة: ${selectedCreator.dialect.signatureVocabulary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = ObsidianDeep.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorderBright),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTextChange(selectedCreator.sampleIntroLine) }
                            .testTag("tts_apply_sample_line")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.tts_sample_line_btn),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        color = AmberGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.58f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isGeneratingAiScript && !isGenerating) {
                                onGenerateAiScript(false)
                            }
                            .testTag("tts_ai_write_script_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isGeneratingAiScript) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = AmberGold,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (isGeneratingAiScript) {
                                    stringResource(R.string.tts_ai_writing)
                                } else {
                                    stringResource(R.string.tts_ai_write_btn)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberSoft,
                                maxLines = 1
                            )
                        }
                    }

                    if (text.isNotBlank()) {
                        Surface(
                            color = AmberContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isGeneratingAiScript && !isGenerating) {
                                    onGenerateAiScript(true)
                                }
                                .testTag("tts_ai_adapt_dialect_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.tts_ai_adapt_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberSoft,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Arabic Script Input + Quick Natural Pause Chips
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

            Spacer(modifier = Modifier.height(10.dp))

            // Quick cadence & instant 1-tap script templates
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "tpl_ad") {
                    QuickTextChip(label = stringResource(R.string.tts_template_ad), highlighted = true, onClick = { onApplyQuickTemplate("ad") })
                }
                item(key = "tpl_story") {
                    QuickTextChip(label = stringResource(R.string.tts_template_story), highlighted = true, onClick = { onApplyQuickTemplate("story") })
                }
                item(key = "tpl_youtube") {
                    QuickTextChip(label = stringResource(R.string.tts_template_youtube), highlighted = true, onClick = { onApplyQuickTemplate("youtube") })
                }
                item(key = "tpl_eid") {
                    QuickTextChip(label = stringResource(R.string.tts_template_eid), highlighted = true, onClick = { onApplyQuickTemplate("eid") })
                }
                item(key = "pause_comma") {
                    QuickTextChip(label = "، وقفة", onClick = { onTextChange(text.trimEnd() + "، ") })
                }
                item(key = "pause_dots") {
                    QuickTextChip(label = "… تأمل", onClick = { onTextChange(text.trimEnd() + "... ") })
                }
                item(key = "pause_exclaim") {
                    QuickTextChip(label = "! حماس", onClick = { onTextChange(text.trimEnd() + "! ") })
                }
                if (text.isNotEmpty()) {
                    item(key = "clear_text") {
                        QuickTextChip(label = "مسح النص", onClick = { onTextChange("") })
                    }
                }
            }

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
                    text = if (useCloudAiVoice) {
                        "نطق واقعي • ${selectedCreator.dialect.labelAr}"
                    } else {
                        "توليد محلي سريع بدون إنترنت"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSoft
                )
            }
        }

        // Card 3: Expressive Delivery Style, Expandable Pro Studio Controls & Generate CTA
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.tts_tone_label),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))

            val tones = listOf(
                TtsTone.CLEAR to R.string.tts_tone_clear,
                TtsTone.WARM to R.string.tts_tone_warm,
                TtsTone.ENERGETIC to R.string.tts_tone_energetic,
                TtsTone.DOCUMENTARY to R.string.tts_tone_documentary,
                TtsTone.NEWSCASTER to R.string.tts_tone_news,
                TtsTone.WHISPER to R.string.tts_tone_whisper
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tones.forEach { (t, resId) ->
                    val selected = tone == t
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AmberContainer else ObsidianDeep.copy(alpha = 0.55f))
                            .border(
                                1.dp,
                                if (selected) AmberGold.copy(alpha = 0.72f) else GlassBorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectTone(t) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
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

            Spacer(modifier = Modifier.height(12.dp))

            // Expandable Pro Studio Controls Header (clean & zero clutter until opened)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianDeep.copy(alpha = 0.58f))
                    .border(1.dp, GlassBorderBright, RoundedCornerShape(14.dp))
                    .clickable { showAdvancedTuning = !showAdvancedTuning }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("tts_advanced_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = AmberGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.tts_advanced_toggle),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
                Icon(
                    imageVector = if (showAdvancedTuning) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = AmberSoft
                )
            }

            AnimatedVisibility(
                visible = showAdvancedTuning,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Dialect Depth Selector
                    Text(
                        text = stringResource(R.string.tts_dialect_depth_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberSoft
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DialectDepth.entries.forEach { depth ->
                            val selected = dialectDepth == depth
                            FilterChipPill(
                                label = depth.labelAr,
                                selected = selected,
                                onClick = { onSelectDialectDepth(depth) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tts_depth_${depth.name.lowercase()}")
                            )
                        }
                    }

                    // Studio Acoustic Room Preset
                    Text(
                        text = stringResource(R.string.tts_studio_room_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberSoft
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(StudioVoiceRoom.entries, key = { it.name }) { room ->
                            val selected = studioRoom == room
                            Surface(
                                color = if (selected) AmberContainer else ObsidianDeep.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AmberGold.copy(alpha = 0.72f) else GlassBorderSubtle
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectStudioRoom(room) }
                                    .testTag("tts_room_${room.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = room.labelAr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) AmberSoft else TextSecondary
                                    )
                                }
                            }
                        }
                    }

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

                    StudioSliderRow(
                        label = stringResource(R.string.tts_warmth_label),
                        valueText = "${(warmthBoost / 0.65f * 100f).roundToInt()}%",
                        value = warmthBoost,
                        valueRange = 0f..0.65f,
                        onValueChange = onWarmthChange,
                        accentColor = AmberGold,
                        icon = Icons.Rounded.VolumeUp,
                        testTag = "tts_warmth_slider"
                    )

                    StudioSliderRow(
                        label = stringResource(R.string.tts_clarity_label),
                        valueText = "${(clarityBoost / 0.70f * 100f).roundToInt()}%",
                        value = clarityBoost,
                        valueRange = 0f..0.70f,
                        onValueChange = onClarityChange,
                        accentColor = AmberSoft,
                        icon = Icons.Rounded.AutoAwesome,
                        testTag = "tts_clarity_slider"
                    )

                    OutlinedButton(
                        onClick = onResetTuning,
                        border = BorderStroke(1.dp, GlassBorderBright),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("tts_reset_tuning_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.tts_reset_tuning),
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberSoft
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
                    containerColor = AmberGold,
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

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onShareClip(clip) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GlassBorderBright),
                            modifier = Modifier
                                .heightIn(min = 46.dp)
                                .testTag("tts_share_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.tts_share_btn), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }

                        FilledTonalButton(
                            onClick = { onSendToVoiceChanger(clip) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GlassSurfaceStrong,
                                contentColor = AmberSoft
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 46.dp)
                                .testTag("tts_to_voice_changer_btn")
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تغيير الصوت", style = MaterialTheme.typography.labelMedium)
                        }

                        FilledTonalButton(
                            onClick = { onSendToEffects(clip) },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = AmberContainer,
                                contentColor = AmberSoft
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 46.dp)
                                .testTag("tts_to_effects_btn")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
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
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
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
private fun CategoryTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) AmberContainer else ObsidianDeep.copy(alpha = 0.52f))
            .border(
                1.dp,
                if (selected) AmberGold.copy(alpha = 0.72f) else GlassBorderSubtle,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) AmberGold else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) AmberSoft else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) AmberGold.copy(alpha = 0.22f) else ObsidianDeep.copy(alpha = 0.50f))
            .border(
                1.dp,
                if (selected) AmberGold.copy(alpha = 0.72f) else GlassBorderSubtle,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) AmberGold else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) AmberSoft else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickTextChip(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        color = if (highlighted) AmberContainer.copy(alpha = 0.65f) else ObsidianDeep.copy(alpha = 0.65f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (highlighted) AmberGold.copy(alpha = 0.45f) else GlassBorderSubtle),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) AmberGold else AmberSoft
            )
        }
    }
}

@Composable
private fun CreatorAvatarTile(
    creator: CreatorVoiceProfile,
    selected: Boolean,
    isPreviewing: Boolean,
    isPreviewLoading: Boolean,
    onClick: () -> Unit,
    onPreviewClick: () -> Unit
) {
    val accent = Color(creator.accentColorHex)
    val shape = remember { RoundedCornerShape(18.dp) }
    val interaction = remember { MutableInteractionSource() }
    val ageOrGenderLabel = remember(creator.ageGroup, creator.gender) {
        when (creator.ageGroup) {
            VoiceAgeGroup.CHILD -> if (creator.gender == VoiceGender.FEMALE) "طفلة" else "طفل"
            VoiceAgeGroup.ELDER -> if (creator.gender == VoiceGender.FEMALE) "كبيرة" else "شايب"
            VoiceAgeGroup.YOUTH -> creator.gender.labelAr
        }
    }
    Column(
        modifier = Modifier
            .studioPressScale(interaction)
            .width(148.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.24f), ObsidianDeep.copy(alpha = 0.92f))
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(GlassSurfaceStrong, ObsidianDeep.copy(alpha = 0.74f))
                    )
                }
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else GlassBorderSubtle,
                shape = shape
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(12.dp)
            .testTag("tts_creator_${creator.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Flag + Age/Gender badge row at top of card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DialectFlagBadge(dialect = creator.dialect, width = 24.dp, height = 16.dp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = ageOrGenderLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) AmberSoft else TextMuted
            )
        }

        Box(contentAlignment = Alignment.BottomEnd) {
            CreatorChannelAvatar(
                creator = creator,
                size = 54.dp,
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

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = creator.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = creator.dialect.labelAr,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Dedicated Per-Voice Instant Preview Button
        Surface(
            color = if (isPreviewing) AmberGold else ObsidianDeep.copy(alpha = 0.80f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(
                1.dp,
                if (isPreviewing || isPreviewLoading) AmberGold else GlassBorderBright
            ),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onPreviewClick)
                .testTag("tts_preview_${creator.id}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isPreviewLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        color = AmberGold,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.tts_preview_btn),
                        tint = if (isPreviewing) ObsidianDeep else AmberGold,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when {
                        isPreviewLoading -> "تحميل"
                        isPreviewing -> stringResource(R.string.tts_preview_stop)
                        else -> stringResource(R.string.tts_preview_btn)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPreviewing) ObsidianDeep else AmberSoft
                )
            }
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
        val cartoonFallback: @Composable () -> Unit = {
            CartoonCharacterAvatar(
                archetype = creator.archetype,
                dialect = creator.dialect,
                seedKey = creator.id,
                accentColor = accent,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (creator.avatarUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(creator.avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = creator.displayName,
                contentScale = ContentScale.Crop,
                loading = { cartoonFallback() },
                error = { cartoonFallback() },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            cartoonFallback()
        }
    }
}
