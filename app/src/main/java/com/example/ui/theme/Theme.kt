package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = BullishGreen,
    onPrimary = OnBullishGreen,
    primaryContainer = BullishGreenDim,
    onPrimaryContainer = BullishGreen,
    secondary = BlueAccent,
    onSecondary = OnBlue,
    secondaryContainer = BlueDim,
    onSecondaryContainer = BlueAccent,
    tertiary = GoldAccent,
    onTertiary = OnGold,
    tertiaryContainer = GoldDim,
    onTertiaryContainer = GoldAccent,
    background = BgMidnight,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextMuted,
    outline = BorderSlate,
    error = BearishRed,
    onError = TextPrimary,
    errorContainer = BearishRedDim,
    onErrorContainer = BearishRed
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun BabyTastingCoinTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
