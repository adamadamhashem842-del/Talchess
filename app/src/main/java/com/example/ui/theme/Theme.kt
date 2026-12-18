package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val GambitDarkColorScheme = darkColorScheme(
    primary = TournamentEmerald,
    onPrimary = Color.White,
    primaryContainer = TournamentEmeraldContainer,
    onPrimaryContainer = Color(0xFF9DF0C4),
    secondary = GrandmasterGold,
    onSecondary = Color(0xFF1E1605),
    secondaryContainer = GrandmasterGoldContainer,
    onSecondaryContainer = Color(0xFFFBE2A8),
    tertiary = BrilliantTeal,
    onTertiary = Color(0xFF062521),
    background = ObsidianBg,
    onBackground = WarmIvory,
    surface = ObsidianSurface,
    onSurface = WarmIvory,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    surfaceContainerHigh = ObsidianElevated,
    outline = SubtleOutline,
    error = CheckCrimson,
    onError = Color.White,
    errorContainer = CheckCrimsonContainer,
    onErrorContainer = Color(0xFFFFB4B4)
)

private val GambitLightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = ForestEmeraldContainer,
    onPrimaryContainer = Color(0xFF0A3821),
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = AntiqueGoldContainer,
    onSecondaryContainer = Color(0xFF3A2500),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color.White,
    background = ParchmentBg,
    onBackground = InkCharcoal,
    surface = ParchmentSurface,
    onSurface = InkCharcoal,
    surfaceVariant = ParchmentSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFD5CEBE),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

val GambitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GambitClubTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GambitDarkColorScheme else GambitLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = GambitTypography,
        shapes = GambitShapes,
        content = content
    )
}
