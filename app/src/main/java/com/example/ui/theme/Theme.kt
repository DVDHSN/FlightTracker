package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SkyTraceDarkColorScheme = darkColorScheme(
    primary = PrimaryWhite,
    onPrimary = OnPrimaryObsidian,
    primaryContainer = PrimaryWhite,
    onPrimaryContainer = OnPrimaryObsidian,
    secondary = SignalOrange,
    onSecondary = OnPrimaryObsidian,
    secondaryContainer = SignalOrange,
    onSecondaryContainer = OnPrimaryObsidian,
    tertiary = OnSurfaceVariantZinc,
    onTertiary = OnPrimaryObsidian,
    tertiaryContainer = SurfaceContainerHighest,
    onTertiaryContainer = OnSurfaceWhite,
    error = SignalOrange,
    onError = OnPrimaryObsidian,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerLight,
    background = BackgroundObsidian,
    onBackground = OnSurfaceWhite,
    surface = BackgroundObsidian,
    onSurface = OnSurfaceWhite,
    surfaceVariant = SurfaceContainerHighest,
    onSurfaceVariant = OnSurfaceVariantZinc,
    surfaceContainerLowest = SurfaceContainerLowest,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    surfaceContainerHighest = SurfaceContainerHighest,
    outline = OutlineSilver,
    outlineVariant = OutlineVariantBorder,
    inverseSurface = PrimaryWhite,
    inverseOnSurface = OnPrimaryObsidian,
    inversePrimary = OnPrimaryObsidian
)

private val SkyTraceLightColorScheme = lightColorScheme(
    primary = LightPrimaryInk,
    onPrimary = LightOnPrimarySnow,
    primaryContainer = LightPrimaryInk,
    onPrimaryContainer = LightOnPrimarySnow,
    secondary = SignalOrangeLight,
    onSecondary = LightOnPrimarySnow,
    secondaryContainer = SignalOrangeLight,
    onSecondaryContainer = LightOnPrimarySnow,
    tertiary = LightOnSurfaceVariantSlate,
    onTertiary = LightOnPrimarySnow,
    tertiaryContainer = LightSurfaceContainerHighest,
    onTertiaryContainer = LightOnSurfaceInk,
    error = SignalOrangeLight,
    onError = LightOnPrimarySnow,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundPaper,
    onBackground = LightOnSurfaceInk,
    surface = BackgroundPaper,
    onSurface = LightOnSurfaceInk,
    surfaceVariant = LightSurfaceContainerHighest,
    onSurfaceVariant = LightOnSurfaceVariantSlate,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutlineSlate,
    outlineVariant = LightOutlineVariantBorder,
    inverseSurface = LightPrimaryInk,
    inverseOnSurface = LightOnPrimarySnow,
    inversePrimary = LightOnPrimarySnow
)

@Immutable
data class SkyTraceRadarColors(
    val isDark: Boolean,
    val signalAccent: Color,
    val mapLandmassFill: Color,
    val mapSeaFill: Color,
    val mapLandmassStroke: Color,
    val mapRingInner: Color,
    val spectrumMid: Color,
    val spectrumLow: Color,
    val vfrGreen: Color,
    val mvfrBlue: Color,
    val lifrRed: Color
)

private val DarkRadarColors = SkyTraceRadarColors(
    isDark = true,
    signalAccent = SignalOrange,
    mapLandmassFill = MapLandmassFill,
    mapSeaFill = MapSeaFill,
    mapLandmassStroke = MapLandmassStroke,
    mapRingInner = MapRingInner,
    spectrumMid = Color(0xFFA78BFA),
    spectrumLow = Color(0xFF38BDF8),
    vfrGreen = Color(0xFF22C55E),
    mvfrBlue = Color(0xFF38BDF8),
    lifrRed = Color(0xFFF43F5E)
)

private val LightRadarColors = SkyTraceRadarColors(
    isDark = false,
    signalAccent = SignalOrangeLight,
    mapLandmassFill = LightMapLandmassFill,
    mapSeaFill = LightMapSeaFill,
    mapLandmassStroke = LightMapLandmassStroke,
    mapRingInner = LightMapRingInner,
    spectrumMid = Color(0xFF7C3AED),
    spectrumLow = Color(0xFF0284C7),
    vfrGreen = Color(0xFF16A34A),
    mvfrBlue = Color(0xFF0284C7),
    lifrRed = Color(0xFFE11D48)
)

val LocalSkyTraceRadarColors = staticCompositionLocalOf { DarkRadarColors }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

val SkyTraceShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SkyTraceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SkyTraceDarkColorScheme else SkyTraceLightColorScheme
    val radarColors = if (darkTheme) DarkRadarColors else LightRadarColors
    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalSkyTraceRadarColors provides radarColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SkyTraceTypography,
            shapes = SkyTraceShapes,
            content = content
        )
    }
}
