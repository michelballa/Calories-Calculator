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
import com.example.domain.model.ThemeMode

private val CalorieFitLightColorScheme = lightColorScheme(
    primary = BrandGreen,
    onPrimary = Color.White,
    primaryContainer = SoftMint,
    onPrimaryContainer = BrandGreenDark,
    secondary = BrandGreenLight,
    onSecondary = Color.White,
    secondaryContainer = SoftMint,
    onSecondaryContainer = DarkText,
    tertiary = CarbsAmber,
    onTertiary = Color.White,
    background = CleanWhite,
    onBackground = DarkText,
    surface = CleanWhite,
    onSurface = DarkText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MutedTextLight,
    outline = LightOutline,
    outlineVariant = SoftMintBorder,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedBg,
    onErrorContainer = ErrorRed
)

private val CalorieFitDarkColorScheme = darkColorScheme(
    primary = BrandGreenLight,
    onPrimary = Color.White,
    primaryContainer = DarkSoftMint,
    onPrimaryContainer = Color(0xFFA7F3C8),
    secondary = BrandGreenBright,
    onSecondary = Color(0xFF042412),
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = LightText,
    tertiary = CarbsAmber,
    onTertiary = Color(0xFF281800),
    background = DarkBackground,
    onBackground = LightText,
    surface = DarkSurface,
    onSurface = LightText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = MutedTextDark,
    outline = DarkOutline,
    outlineVariant = Color(0xFF214A34),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3F1515),
    onErrorContainer = Color(0xFFFECACA)
)

val CalorieFitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CalorieFitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) CalorieFitDarkColorScheme else CalorieFitLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CalorieFitTypography,
        shapes = CalorieFitShapes,
        content = content
    )
}
