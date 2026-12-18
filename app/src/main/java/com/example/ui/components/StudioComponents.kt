package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AudioClip
import com.example.model.AudioMarker
import com.example.model.ClipSourceType
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceStrong
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.max

fun formatDurationMs(ms: Long, includeTenths: Boolean = false): String {
    val safeMs = max(0L, ms)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (includeTenths) {
        val tenths = (safeMs % 1000L) / 100L
        String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun Modifier.studioPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "press_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun StudioAtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianDeep)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(ObsidianBase, ObsidianDeep)
                )
            )
            // Subtle champagne gold studio aura top-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AmberGold.copy(alpha = 0.13f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.08f),
                radius = size.width * 0.72f
            )
            // Subtle warm gold aura bottom-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AmberSoft.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.84f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.12f, size.height * 0.84f),
                radius = size.width * 0.65f
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false,
    accentBorderColor: Color? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bgBrush = remember(elevated) {
        Brush.verticalGradient(
            colors = if (elevated) {
                listOf(GlassSurfaceStrong, GlassSurface)
            } else {
                listOf(GlassSurface, ObsidianBase.copy(alpha = 0.82f))
            }
        )
    }
    val borderBrush = remember(accentBorderColor) {
        if (accentBorderColor != null) {
            Brush.linearGradient(
                listOf(accentBorderColor.copy(alpha = 0.62f), accentBorderColor.copy(alpha = 0.18f))
            )
        } else {
            Brush.linearGradient(
                listOf(GlassBorderBright, GlassBorderSubtle)
            )
        }
    }

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun StudioScreenHeader(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color = AmberGold,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentColor.copy(alpha = 0.14f))
                .border(1.dp, accentColor.copy(alpha = 0.38f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SourceTypeBadge(sourceType: ClipSourceType, modifier: Modifier = Modifier) {
    val (label, tint, bg) = when (sourceType) {
        ClipSourceType.RECORDED -> Triple(stringResource(R.string.source_recorded_tag), AmberSoft, AmberContainer)
        ClipSourceType.IMPORTED -> Triple(stringResource(R.string.source_imported_tag), TextPrimary, ObsidianElevated)
        ClipSourceType.TTS -> Triple(stringResource(R.string.source_tts_tag), AmberGold, AmberContainer)
        ClipSourceType.PROCESSED -> Triple(stringResource(R.string.source_processed_tag), AmberSoft, GlassSurfaceStrong)
    }
    Surface(
        modifier = modifier,
        color = bg.copy(alpha = 0.88f),
        shape = RoundedCornerShape(50),
        border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = 0.32f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun FlowDurationText(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    modifier: Modifier = Modifier,
    color: Color = TextSecondary
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    Text(
        text = "${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}",
        style = MaterialTheme.typography.labelSmall,
        color = color,
        modifier = modifier
    )
}

@Composable
fun ActiveSourceBanner(
    activeClip: AudioClip?,
    isPlaying: Boolean,
    positionMsFlow: StateFlow<Long>,
    onTogglePlay: () -> Unit,
    onQuickImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        elevated = true,
        contentPadding = 12.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeClip != null) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(AmberGold.copy(alpha = 0.16f))
                        .border(1.dp, AmberGold.copy(alpha = 0.45f), CircleShape)
                        .testTag("active_banner_play_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                        tint = AmberGold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = activeClip.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        SourceTypeBadge(sourceType = activeClip.sourceType)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    FlowDurationText(
                        positionMsFlow = positionMsFlow,
                        durationMs = activeClip.durationMs
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(GlassSurfaceStrong),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = TextMuted
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.source_active_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = stringResource(R.string.source_none_selected),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            FilledTonalButton(
                onClick = onQuickImport,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = AmberContainer,
                    contentColor = AmberSoft
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("quick_import_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_import_quick),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun FlowSpectrumVisualizer(
    spectrumFlow: StateFlow<List<Float>>,
    isActive: Boolean,
    primaryColor: Color = AmberGold,
    secondaryColor: Color = AmberSoft,
    modifier: Modifier = Modifier
) {
    val spectrum by spectrumFlow.collectAsStateWithLifecycle()
    LiveSpectrumVisualizer(
        spectrum = spectrum,
        isActive = isActive,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        modifier = modifier
    )
}

@Composable
fun LiveSpectrumVisualizer(
    spectrum: List<Float>,
    isActive: Boolean,
    primaryColor: Color = AmberGold,
    secondaryColor: Color = AmberSoft,
    modifier: Modifier = Modifier
) {
    val barCount = spectrum.size.coerceAtLeast(1)
    val primaryDim = remember(primaryColor) { primaryColor.copy(alpha = 0.42f) }
    val secondaryDim = remember(secondaryColor) { secondaryColor.copy(alpha = 0.48f) }

    Canvas(modifier = modifier) {
        val totalWidth = size.width
        val totalHeight = size.height
        val slotWidth = totalWidth / barCount
        val barWidth = (slotWidth * 0.56f).coerceAtLeast(3.dp.toPx())
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val minBarH = 6.dp.toPx()

        for (i in 0 until barCount) {
            val rawAmp = if (isActive) spectrum[i].coerceIn(0.06f, 1f) else 0.08f
            val barH = max(minBarH, rawAmp * totalHeight * 0.92f)
            val x = i * slotWidth + (slotWidth - barWidth) / 2f
            val y = (totalHeight - barH) / 2f
            val topColor = if (rawAmp > 0.68f) secondaryColor else primaryColor
            val bottomColor = if (rawAmp > 0.68f) secondaryDim else primaryDim
            drawRoundRect(
                color = bottomColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = radius
            )
            drawRoundRect(
                color = topColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH * 0.68f),
                cornerRadius = radius
            )
        }
    }
}

@Composable
fun FlowWaveformView(
    peaks: List<Float>,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    markers: List<AudioMarker> = emptyList(),
    accentColor: Color = AmberGold,
    onSeekFraction: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    InteractiveWaveformView(
        peaks = peaks,
        progressFraction = progress,
        durationMs = durationMs,
        markers = markers,
        accentColor = accentColor,
        onSeekFraction = onSeekFraction,
        modifier = modifier
    )
}

@Composable
fun InteractiveWaveformView(
    peaks: List<Float>,
    progressFraction: Float,
    durationMs: Long,
    markers: List<AudioMarker> = emptyList(),
    accentColor: Color = AmberGold,
    onSeekFraction: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val safePeaks = if (peaks.isEmpty()) List(48) { 0.14f } else peaks
    val clampedProgress = progressFraction.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianDeep.copy(alpha = 0.65f))
            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
            .then(
                if (onSeekFraction != null) {
                    Modifier
                        .pointerInput(safePeaks) {
                            detectTapGestures { offset ->
                                val frac = (1f - (offset.x / size.width)).coerceIn(0f, 1f)
                                onSeekFraction(frac)
                            }
                        }
                        .pointerInput(safePeaks) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (1f - (change.position.x / size.width)).coerceIn(0f, 1f)
                                onSeekFraction(frac)
                            }
                        }
                } else Modifier
            )
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val count = safePeaks.size
            val slotW = size.width / count
            val barW = (slotW * 0.58f).coerceAtLeast(2.dp.toPx())
            val midY = size.height / 2f

            for (i in 0 until count) {
                val frac = i.toFloat() / count.toFloat()
                val visualIndex = count - 1 - i
                val amp = safePeaks[i].coerceIn(0.08f, 1f)
                val barH = max(5.dp.toPx(), amp * size.height * 0.88f)
                val x = visualIndex * slotW + (slotW - barW) / 2f
                val y = midY - barH / 2f
                val isPlayed = frac <= clampedProgress

                drawRoundRect(
                    color = if (isPlayed) accentColor else TextMuted.copy(alpha = 0.42f),
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }

            if (durationMs > 0L) {
                markers.forEach { marker ->
                    val mf = (marker.timestampMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    val mx = (1f - mf) * size.width
                    drawLine(
                        color = AmberSoft,
                        start = Offset(mx, 0f),
                        end = Offset(mx, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            val playX = (1f - clampedProgress) * size.width
            drawLine(
                color = TextPrimary,
                start = Offset(playX, 0f),
                end = Offset(playX, size.height),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

@Composable
fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accentColor: Color = AmberGold,
    icon: ImageVector? = null,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
            }
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = TextMuted.copy(alpha = 0.25f)
            ),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
fun EmptyClipPromptCard(
    title: String,
    description: String,
    onGoToRecord: () -> Unit,
    onImportFile: () -> Unit,
    onGoToLibrary: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        elevated = true,
        accentBorderColor = AmberGold.copy(alpha = 0.38f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(AmberContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = AmberGold,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGoToRecord,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianDeep),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_prompt_record_btn")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تسجيل صوت", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onImportFile,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("empty_prompt_import_btn")
                ) {
                    Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("استيراد ملف", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            FilledTonalButton(
                onClick = onGoToLibrary,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = GlassSurfaceStrong,
                    contentColor = TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_prompt_library_btn")
            ) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("اختيار من المكتبة الصوتية", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
