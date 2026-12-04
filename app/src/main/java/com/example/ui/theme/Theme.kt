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
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.ThemeMode

val CalorieFitLightColorScheme = lightColorScheme(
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
    tertiaryContainer = CarbsAmberSoft,
    onTertiaryContainer = WarningAmberOnBg,
    background = LightBackground,
    onBackground = DarkText,
    surface = LightSurfaceContainer,
    onSurface = DarkText,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MutedTextLight,
    outline = LightOutline,
    outlineVariant = SoftMintBorder,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorRedBg,
    onErrorContainer = ErrorRed
)

val CalorieFitDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = LightText,
    surface = DarkSurface,
    onSurface = LightText,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    surfaceVariant = DarkSurfaceContainerHighest,
    onSurfaceVariant = MutedTextDark,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRedDark,
    onError = Color(0xFF450A0A),
    errorContainer = ErrorRedBgDark,
    onErrorContainer = ErrorRedOnBgDark
)

@Immutable
data class CalorieFitSemanticColors(
    val isDark: Boolean,
    val brandAccent: Color,
    val brandAccentBright: Color,
    val brandSoftBg: Color,
    val onBrandSoftBg: Color,
    val proteinAccent: Color,
    val proteinSoftBg: Color,
    val carbsAccent: Color,
    val carbsSoftBg: Color,
    val fatAccent: Color,
    val fatSoftBg: Color,
    val warningAccent: Color,
    val warningBg: Color,
    val onWarningBg: Color,
    val errorAccent: Color,
    val errorBg: Color,
    val onErrorBg: Color,
    val maintainBlueAccent: Color,
    val maintainBlueBg: Color,
    val gainCoralAccent: Color,
    val gainCoralBg: Color,
    val breakfastTint: Color,
    val breakfastBg: Color,
    val lunchTint: Color,
    val lunchBg: Color,
    val dinnerTint: Color,
    val dinnerBg: Color,
    val snacksTint: Color,
    val snacksBg: Color
)

private val LightSemanticColors = CalorieFitSemanticColors(
    isDark = false,
    brandAccent = BrandGreen,
    brandAccentBright = BrandGreenBright,
    brandSoftBg = SoftMint,
    onBrandSoftBg = BrandGreenDark,
    proteinAccent = ProteinPurple,
    proteinSoftBg = ProteinPurpleSoft,
    carbsAccent = CarbsAmber,
    carbsSoftBg = CarbsAmberSoft,
    fatAccent = FatGold,
    fatSoftBg = FatGoldSoft,
    warningAccent = WarningAmber,
    warningBg = WarningAmberBg,
    onWarningBg = WarningAmberOnBg,
    errorAccent = ErrorRed,
    errorBg = ErrorRedBg,
    onErrorBg = ErrorRed,
    maintainBlueAccent = GoalMaintainBlue,
    maintainBlueBg = GoalMaintainSoft,
    gainCoralAccent = GoalGainCoral,
    gainCoralBg = GoalGainSoft,
    breakfastTint = Color(0xFFC2410C),
    breakfastBg = Color(0xFFFFEDD5),
    lunchTint = Color(0xFFB45309),
    lunchBg = Color(0xFFFEF3C7),
    dinnerTint = Color(0xFF4F46E5),
    dinnerBg = Color(0xFFE0E7FF),
    snacksTint = Color(0xFFDC2626),
    snacksBg = Color(0xFFFEE2E2)
)

private val DarkSemanticColors = CalorieFitSemanticColors(
    isDark = true,
    brandAccent = DarkPrimary,
    brandAccentBright = DarkSecondary,
    brandSoftBg = DarkPrimaryContainer,
    onBrandSoftBg = DarkOnPrimaryContainer,
    proteinAccent = ProteinPurpleDark,
    proteinSoftBg = ProteinPurpleSoftDark,
    carbsAccent = CarbsAmberDark,
    carbsSoftBg = CarbsAmberSoftDark,
    fatAccent = FatGoldDark,
    fatSoftBg = FatGoldSoftDark,
    warningAccent = WarningAmberDark,
    warningBg = WarningAmberBgDark,
    onWarningBg = WarningAmberOnBgDark,
    errorAccent = ErrorRedDark,
    errorBg = ErrorRedBgDark,
    onErrorBg = ErrorRedOnBgDark,
    maintainBlueAccent = GoalMaintainBlueDark,
    maintainBlueBg = GoalMaintainSoftDark,
    gainCoralAccent = GoalGainCoralDark,
    gainCoralBg = GoalGainSoftDark,
    breakfastTint = Color(0xFFFDBA74),
    breakfastBg = Color(0xFF3E2210),
    lunchTint = Color(0xFFFCD34D),
    lunchBg = Color(0xFF3B2A0A),
    dinnerTint = Color(0xFFA5B4FC),
    dinnerBg = Color(0xFF1E2448),
    snacksTint = Color(0xFFFCA5A5),
    snacksBg = Color(0xFF421A1D)
)

private val LocalCalorieFitColors = staticCompositionLocalOf { LightSemanticColors }

object CalorieFitTheme {
    val colors: CalorieFitSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCalorieFitColors.current
}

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
    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalCalorieFitColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CalorieFitTypography,
            shapes = CalorieFitShapes,
            content = content
        )
    }
}
