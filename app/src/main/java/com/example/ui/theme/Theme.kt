package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = ObsidianDeep,
    primaryContainer = AmberContainer,
    onPrimaryContainer = AmberSoft,
    secondary = AmberSoft,
    onSecondary = ObsidianDeep,
    secondaryContainer = GlassSurfaceStrong,
    onSecondaryContainer = TextPrimary,
    tertiary = TextSecondary,
    onTertiary = ObsidianDeep,
    tertiaryContainer = ObsidianElevated,
    onTertiaryContainer = TextPrimary,
    background = ObsidianDeep,
    onBackground = TextPrimary,
    surface = ObsidianBase,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderBright,
    outlineVariant = GlassBorderSubtle,
    error = CrimsonPulse,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonPulse
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SadaStudioTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = StudioDarkColorScheme,
            typography = SadaTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}
