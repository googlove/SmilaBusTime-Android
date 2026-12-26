package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val bgBase: Color,
    val bgOrbTop: Color,
    val bgOrbMid: Color,
    val bgOrbBottom: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassSurfaceSubtle: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val specularHighlight: Color,
    val liveTint: Color,
    val liveContainer: Color,
    val liveOnContainer: Color
)

val LightGlassPalette = GlassPalette(
    isDark = false,
    bgBase = LightBgBase,
    bgOrbTop = LightBgTopOrb,
    bgOrbMid = LightBgMidOrb,
    bgOrbBottom = LightBgBottomOrb,
    glassSurface = LightGlassSurface,
    glassSurfaceStrong = LightGlassSurfaceStrong,
    glassSurfaceSubtle = LightGlassSurfaceSubtle,
    glassBorderTop = LightGlassBorderTop,
    glassBorderBottom = LightGlassBorderBottom,
    specularHighlight = Color(0x99FFFFFF),
    liveTint = LiveEmerald,
    liveContainer = Color(0xCCDCFCE7),
    liveOnContainer = Color(0xFF065F46)
)

val DarkGlassPalette = GlassPalette(
    isDark = true,
    bgBase = DarkBgBase,
    bgOrbTop = DarkBgTopOrb,
    bgOrbMid = DarkBgMidOrb,
    bgOrbBottom = DarkBgBottomOrb,
    glassSurface = DarkGlassSurface,
    glassSurfaceStrong = DarkGlassSurfaceStrong,
    glassSurfaceSubtle = DarkGlassSurfaceSubtle,
    glassBorderTop = DarkGlassBorderTop,
    glassBorderBottom = DarkGlassBorderBottom,
    specularHighlight = Color(0x28FFFFFF),
    liveTint = LiveEmeraldDark,
    liveContainer = Color(0x66064E3B),
    liveOnContainer = Color(0xFF6EE7B7)
)

val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }

private val DarkColorScheme = darkColorScheme(
    primary = BusCyanGlow,
    onPrimary = Color(0xFF00253D),
    primaryContainer = Color(0xFF0C3B66),
    onPrimaryContainer = Color(0xFFCCE8FF),
    secondary = AccentGoldSoft,
    onSecondary = Color(0xFF3E2800),
    background = DarkBgBase,
    surface = Color(0xFF132036),
    surfaceVariant = Color(0xFF1F2F4C),
    onBackground = DarkOnSurface,
    onSurface = DarkOnSurface,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = Color(0xFF334155),
    outlineVariant = Color(0x47FFFFFF)
)

private val LightColorScheme = lightColorScheme(
    primary = BusBluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8EEFF),
    onPrimaryContainer = BusBlueDeep,
    secondary = AccentGold,
    onSecondary = Color.White,
    background = LightBgBase,
    surface = Color(0xFFF5F9FF),
    surfaceVariant = Color(0xFFE3EEF9),
    onBackground = LightOnSurface,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0x6694A3B8)
)

@Composable
fun SmilaBusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography
    ) {
        CompositionLocalProvider(
            LocalGlassPalette provides glassPalette,
            androidx.compose.material3.LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}
