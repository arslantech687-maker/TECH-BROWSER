package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DevPulseDarkColorScheme = darkColorScheme(
    primary = CobaltPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = CobaltOnContainerDark,
    secondary = CyanSecondaryDark,
    onSecondary = Color(0xFF042F38),
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = CyanOnContainerDark,
    tertiary = EmeraldTertiaryDark,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = EmeraldOnContainerDark,
    error = CoralBadgeDark,
    onError = Color(0xFF450A0A),
    background = MidnightBg,
    onBackground = SlateOnDark,
    surface = SlateSurfaceDark,
    onSurface = SlateOnDark,
    surfaceVariant = SlateContainerHighDark,
    onSurfaceVariant = SlateOnVariantDark,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = SlateContainerLowDark,
    surfaceContainer = SlateContainerDark,
    surfaceContainerHigh = SlateContainerHighDark,
    surfaceContainerHighest = SlateContainerHighestDark,
    outline = SlateOutlineDark,
    outlineVariant = SlateOutlineVariantDark,
)

private val DevPulseLightColorScheme = lightColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = CobaltOnContainerLight,
    secondary = CyanSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = CyanOnContainerLight,
    tertiary = EmeraldTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = EmeraldOnContainerLight,
    error = CoralBadgeLight,
    onError = Color.White,
    background = LightBg,
    onBackground = LightOn,
    surface = LightSurface,
    onSurface = LightOn,
    surfaceVariant = LightContainerHigh,
    onSurfaceVariant = LightOnVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightContainerLow,
    surfaceContainer = LightContainer,
    surfaceContainerHigh = LightContainerHigh,
    surfaceContainerHighest = LightContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

val DevPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun DevPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DevPulseDarkColorScheme else DevPulseLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DevPulseTypography,
        shapes = DevPulseShapes,
        content = content,
    )
}
