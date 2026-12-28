package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AmirDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = OnAccent,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueSoft,
    secondary = RoyalPurple,
    onSecondary = OnAccent,
    secondaryContainer = RoyalPurpleContainer,
    onSecondaryContainer = RoyalPurpleSoft,
    tertiary = CyanAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateCardHigh,
    surfaceContainerHighest = SlateCardHighest,
    outline = SlateBorder,
    outlineVariant = SlateBorderBright,
    error = StatusCoral,
    onError = OnAccent,
    errorContainer = StatusCoralContainer,
    onErrorContainer = StatusCoral,
)

private val AmirShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AmirCloudPhoneTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AmirDarkColorScheme,
        typography = AmirTypography,
        shapes = AmirShapes,
        content = content,
    )
}
