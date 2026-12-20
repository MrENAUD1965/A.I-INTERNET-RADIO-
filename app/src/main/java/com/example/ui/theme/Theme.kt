package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WaveScanDarkColorScheme = darkColorScheme(
    primary = SignalAmber,
    onPrimary = ObsidianCanvas,
    primaryContainer = SignalAmberDim,
    onPrimaryContainer = SignalAmberBright,
    secondary = PhosphorMint,
    onSecondary = ObsidianCanvas,
    secondaryContainer = PhosphorMintDim,
    onSecondaryContainer = PhosphorMint,
    tertiary = WorldAzure,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = WorldAzureDim,
    onTertiaryContainer = WorldAzure,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = ReceiverSurface,
    onSurface = TextPrimary,
    surfaceVariant = BezelElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ReceiverSurface,
    surfaceContainer = BezelElevated,
    surfaceContainerHigh = BezelHighlight,
    surfaceContainerHighest = BezelHighlight,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder.copy(alpha = 0.55f),
    error = LiveCrimson,
    onError = ObsidianCanvas
)

private val WaveScanShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WaveScanTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WaveScanDarkColorScheme,
        typography = WaveScanTypography,
        shapes = WaveScanShapes,
        content = content
    )
}
