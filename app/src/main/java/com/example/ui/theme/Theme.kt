package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ColorContainerBlue = Color(0xFF15284E)
private val ColorOutlineSubtle = Color(0xFF1E2D4A)

private val MikasaDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ColorContainerBlue,
    onPrimaryContainer = TextPrimary,
    secondary = MikasaCrimson,
    onSecondary = TextPrimary,
    secondaryContainer = MikasaRoseDark,
    onSecondaryContainer = TextPrimary,
    tertiary = NeonEmerald,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianDeep,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = CharcoalElevated,
    surfaceContainerHighest = CharcoalCard,
    outline = GlassBorder,
    outlineVariant = ColorOutlineSubtle,
    error = ErrorRed,
    onError = TextPrimary
)

val MikasaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun companionAccentColor(companionId: String?): Color =
    if (companionId.equals("eren", ignoreCase = true)) ErenAzure else MikasaCrimson

@Composable
fun MikasaAITheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MikasaDarkColorScheme,
        typography = MikasaTypography,
        shapes = MikasaShapes,
        content = content
    )
}
