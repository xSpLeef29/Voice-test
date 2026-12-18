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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioClip
import com.example.ui.components.EmptyClipPromptCard
import com.example.ui.components.FlowWaveformView
import com.example.ui.components.GlassCard
import com.example.ui.components.SourceTypeBadge
import com.example.ui.components.StudioScreenHeader
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsLibraryScreen(
    activeClip: AudioClip?,
    clips: List<AudioClip>,
    isPlaying: Boolean,
    playbackPositionMsFlow: StateFlow<Long>,
    playbackDurationMs: Long,
    trimStart: Float,
    trimEnd: Float,
    joinSecondClip: AudioClip?,
    isToolBusy: Boolean,
    lastNormalizeInfo: String?,
    onTrimRangeChange: (Float, Float) -> Unit,
    onApplyTrim: () -> Unit,
    onSelectJoinSecondClip: (AudioClip?) -> Unit,
    onApplyJoin: () -> Unit,
    onApplyNormalize: () -> Unit,
    onSelectAndPlayClip: (AudioClip) -> Unit,
    onLoadClipIntoEffects: (AudioClip) -> Unit,
    onRenameClip: (AudioClip, String) -> Unit,
    onExportWav: (AudioClip) -> Unit,
    onExportM4a: (AudioClip) -> Unit,
    onShareClip: (AudioClip) -> Unit,
    onDeleteClip: (AudioClip) -> Unit,
    onGoToRecord: () -> Unit = {},
    onImportFile: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Library, 1 = Trim/Join/Normalize
    var clipPendingRename by remember { mutableStateOf<AudioClip?>(null) }
    var renameText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        StudioScreenHeader(
            title = stringResource(R.string.lib_screen_title),
            subtitle = "",
            icon = Icons.Rounded.LibraryMusic,
            accentColor = AmberGold
        )

        // Clean 2-Card Segmented Switcher (Library vs Editing Tools)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianDeep.copy(alpha = 0.78f))
                .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selectedSubTab == 0) AmberGold else Color.Transparent)
                    .clickable { selectedSubTab = 0 }
                    .testTag("subtab_library"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "الملفات (${clips.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selectedSubTab == 0) ObsidianDeep else TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selectedSubTab == 1) AmberGold else Color.Transparent)
                    .clickable { selectedSubTab = 1 }
                    .testTag("subtab_tools"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "القص والدمج",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selectedSubTab == 1) ObsidianDeep else TextSecondary
                )
            }
        }

        AnimatedContent(
            targetState = selectedSubTab,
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
            label = "tools_library_switch"
        ) { tab ->
            if (tab == 0) {
                // LIBRARY CARDS
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (clips.isEmpty()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(46.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.library_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.library_empty_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    } else {
                        clips.forEach { clip ->
                            key(clip.id) {
                                val isCurrentActive = activeClip?.id == clip.id
                                GlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    elevated = isCurrentActive,
                                    accentBorderColor = if (isCurrentActive) AmberGold.copy(alpha = 0.58f) else null
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(if (isCurrentActive && isPlaying) AmberGold else AmberContainer)
                                                .clickable { onSelectAndPlayClip(clip) }
                                                .testTag("library_play_${clip.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isCurrentActive && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = "تشغيل",
                                                tint = if (isCurrentActive && isPlaying) ObsidianDeep else AmberGold
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = clip.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                SourceTypeBadge(sourceType = clip.sourceType)
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = "المدة: ${formatDurationMs(clip.durationMs)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                clipPendingRename = clip
                                                renameText = clip.title
                                            },
                                            modifier = Modifier.testTag("library_rename_${clip.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DriveFileRenameOutline,
                                                contentDescription = stringResource(R.string.library_rename),
                                                tint = TextSecondary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onLoadClipIntoEffects(clip) },
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = AmberContainer,
                                                contentColor = AmberSoft
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(42.dp)
                                        ) {
                                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(stringResource(R.string.library_load_studio), style = MaterialTheme.typography.labelSmall)
                                        }

                                        OutlinedButton(
                                            onClick = { onExportWav(clip) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
                                            modifier = Modifier.height(42.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(stringResource(R.string.library_export_wav), style = MaterialTheme.typography.labelSmall, color = AmberSoft)
                                        }

                                        OutlinedButton(
                                            onClick = { onExportM4a(clip) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
                                            modifier = Modifier.height(42.dp)
                                        ) {
                                            Icon(Icons.Rounded.Download, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(stringResource(R.string.library_export_m4a), style = MaterialTheme.typography.labelSmall, color = AmberSoft)
                                        }

                                        OutlinedButton(
                                            onClick = { onShareClip(clip) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderBright),
                                            modifier = Modifier.height(42.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(stringResource(R.string.library_share), style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                        }

                                        IconButton(
                                            onClick = { onDeleteClip(clip) },
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(GlassSurfaceStrong)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.library_delete),
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // EDITING TOOLS CARDS
                if (activeClip == null) {
                    EmptyClipPromptCard(
                        title = "اختر مقطعاً للتعديل",
                        description = "حدّد مقطعاً من المكتبة أو سجّل صوتاً لاستخدام أدوات القص والدمج والتطبيع",
                        onGoToRecord = onGoToRecord,
                        onImportFile = onImportFile,
                        onGoToLibrary = { selectedSubTab = 0 }
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Trim Card
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorderColor = AmberGold.copy(alpha = 0.35f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = AmberGold)
                                Text(
                                    text = stringResource(R.string.tools_trim_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            FlowWaveformView(
                                peaks = activeClip.waveformPeaks,
                                positionMsFlow = playbackPositionMsFlow,
                                durationMs = playbackDurationMs.takeIf { it > 0L } ?: activeClip.durationMs,
                                accentColor = AmberGold
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            RangeSlider(
                                value = trimStart..trimEnd,
                                onValueChange = { range ->
                                    onTrimRangeChange(range.start, range.endInclusive)
                                },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AmberGold,
                                    activeTrackColor = AmberGold,
                                    inactiveTrackColor = TextMuted.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.testTag("trim_range_slider")
                            )

                            val startMs = (trimStart * activeClip.durationMs).roundToLong()
                            val endMs = (trimEnd * activeClip.durationMs).roundToLong()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "البداية: ${formatDurationMs(startMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "النهاية: ${formatDurationMs(endMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = onApplyTrim,
                                enabled = !isToolBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("apply_trim_button")
                            ) {
                                if (isToolBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = ObsidianDeep, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.tools_trim_apply), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        // Join Card
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.MergeType, contentDescription = null, tint = AmberGold)
                                Text(
                                    text = stringResource(R.string.tools_join_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.tools_join_pick),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            if (clips.isEmpty()) {
                                Text(
                                    text = "لا توجد مقاطع أخرى متاحة للدمج حالياً",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    clips.forEach { candidate ->
                                        val selected = joinSecondClip?.id == candidate.id
                                        Surface(
                                            color = if (selected) AmberContainer else ObsidianDeep.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp),
                                            border = androidx.compose.foundation.BorderStroke(
                                                1.dp,
                                                if (selected) AmberGold else GlassBorderSubtle
                                            ),
                                            modifier = Modifier.clickable {
                                                onSelectJoinSecondClip(if (selected) null else candidate)
                                            }
                                        ) {
                                            Text(
                                                text = "${candidate.title} (${formatDurationMs(candidate.durationMs)})",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) AmberSoft else TextSecondary,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                FilledTonalButton(
                                    onClick = onApplyJoin,
                                    enabled = joinSecondClip != null && !isToolBusy,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = AmberContainer,
                                        contentColor = AmberSoft
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("apply_join_button")
                                ) {
                                    Icon(Icons.Rounded.MergeType, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.tools_join_apply), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        // Normalize Card
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentBorderColor = AmberGold.copy(alpha = 0.35f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AmberContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = AmberGold)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.tools_normalize_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = lastNormalizeInfo ?: stringResource(R.string.tools_normalize_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (lastNormalizeInfo != null) AmberSoft else TextSecondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            FilledTonalButton(
                                onClick = onApplyNormalize,
                                enabled = !isToolBusy,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = AmberContainer,
                                    contentColor = AmberSoft
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("apply_normalize_button")
                            ) {
                                Icon(Icons.Rounded.AutoGraph, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.tools_normalize_apply), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }

    clipPendingRename?.let { targetClip ->
        AlertDialog(
            onDismissRequest = { clipPendingRename = null },
            containerColor = ObsidianElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.dialog_rename_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberGold,
                        unfocusedBorderColor = GlassBorderBright,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_clip_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameClip(targetClip, renameText)
                        clipPendingRename = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep)
                ) {
                    Text(stringResource(R.string.dialog_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { clipPendingRename = null }) {
                    Text(stringResource(R.string.dialog_cancel), color = TextSecondary)
                }
            }
        )
    }
}
