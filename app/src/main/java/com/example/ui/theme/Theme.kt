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

private val MihrabLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = BrassGold,
    onSecondary = InkDark,
    secondaryContainer = BrassGoldSoft,
    onSecondaryContainer = BrassGoldMuted,
    tertiary = EmeraldMedium,
    onTertiary = Color.White,
    background = ParchmentBg,
    onBackground = InkDark,
    surface = ParchmentCard,
    onSurface = InkDark,
    surfaceVariant = ParchmentWarm,
    onSurfaceVariant = InkMuted,
    outline = ParchmentBorder,
    outlineVariant = Color(0xFFECE4D5),
    error = StatusError,
    onError = Color.White,
)

private val MihrabDarkColorScheme = darkColorScheme(
    primary = EmeraldLight,
    onPrimary = EmeraldNight,
    primaryContainer = EmeraldPrimary,
    onPrimaryContainer = InkOnDark,
    secondary = BrassGoldBright,
    onSecondary = EmeraldNight,
    secondaryContainer = Color(0xFF3B3014),
    onSecondaryContainer = BrassGoldBright,
    tertiary = EmeraldMedium,
    onTertiary = InkOnDark,
    background = EmeraldNight,
    onBackground = InkOnDark,
    surface = EmeraldNightSurface,
    onSurface = InkOnDark,
    surfaceVariant = EmeraldNightElevated,
    onSurfaceVariant = InkOnDarkMuted,
    outline = Color(0xFF214A3E),
    outlineVariant = Color(0xFF193C31),
    error = Color(0xFFE57373),
    onError = EmeraldNight,
)

val MihrabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MihrabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) MihrabDarkColorScheme else MihrabLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MihrabTypography,
        shapes = MihrabShapes,
        content = content,
    )
}
