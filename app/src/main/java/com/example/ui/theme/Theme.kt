package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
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

val SkyTraceShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun SkyTraceTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkyTraceDarkColorScheme,
        typography = SkyTraceTypography,
        shapes = SkyTraceShapes,
        content = content
    )
}
