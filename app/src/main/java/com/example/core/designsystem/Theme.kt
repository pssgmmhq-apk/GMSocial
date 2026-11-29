package com.example.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class PssgmmExtendedColors(
    val heritageBronze: Color,
    val heritageBronzeContainer: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val border: Color,
    val mutedSage: Color,
    val cardElevated: Color
)

@Immutable
data class PssgmmSpacing(
    val xxs: Dp = 4.dp,
    val xs: Dp = 8.dp,
    val sm: Dp = 12.dp,
    val md: Dp = 16.dp,
    val lg: Dp = 24.dp,
    val xl: Dp = 32.dp
)

private val LightExtendedColors = PssgmmExtendedColors(
    heritageBronze = PssgmmColors.HeritageBronze,
    heritageBronzeContainer = PssgmmColors.HeritageBronzeContainer,
    success = PssgmmColors.Success,
    successContainer = PssgmmColors.SuccessContainer,
    warning = PssgmmColors.Warning,
    warningContainer = PssgmmColors.WarningContainer,
    border = PssgmmColors.Border,
    mutedSage = PssgmmColors.MutedSage,
    cardElevated = PssgmmColors.CorporateWhite
)

private val DarkExtendedColors = PssgmmExtendedColors(
    heritageBronze = PssgmmColors.DarkBronze,
    heritageBronzeContainer = Color(0xFF2B2418),
    success = Color(0xFF4ADE80),
    successContainer = Color(0xFF143425),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF332611),
    border = PssgmmColors.DarkBorder,
    mutedSage = PssgmmColors.DarkSage,
    cardElevated = PssgmmColors.DarkSurfaceElevated
)

val LocalPssgmmColors = staticCompositionLocalOf { LightExtendedColors }
val LocalPssgmmSpacing = staticCompositionLocalOf { PssgmmSpacing() }

private val PssgmmLightColorScheme = lightColorScheme(
    primary = PssgmmColors.InstitutionalForestGreen,
    onPrimary = PssgmmColors.CorporateWhite,
    primaryContainer = PssgmmColors.MutedSage,
    onPrimaryContainer = PssgmmColors.DeepHeritageGreen,
    secondary = PssgmmColors.HeritageBronze,
    onSecondary = PssgmmColors.CorporateWhite,
    secondaryContainer = PssgmmColors.HeritageBronzeContainer,
    onSecondaryContainer = PssgmmColors.CharcoalText,
    tertiary = PssgmmColors.DeepHeritageGreen,
    onTertiary = PssgmmColors.CorporateWhite,
    background = PssgmmColors.WarmIvory,
    onBackground = PssgmmColors.CharcoalText,
    surface = PssgmmColors.CorporateWhite,
    onSurface = PssgmmColors.CharcoalText,
    surfaceVariant = PssgmmColors.SoftIvorySurface,
    onSurfaceVariant = PssgmmColors.SecondaryText,
    outline = PssgmmColors.Border,
    outlineVariant = PssgmmColors.MutedSage,
    error = PssgmmColors.Error,
    onError = PssgmmColors.CorporateWhite,
    errorContainer = PssgmmColors.ErrorContainer,
    onErrorContainer = PssgmmColors.Error
)

private val PssgmmDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4EA88D),
    onPrimary = PssgmmColors.DarkBackground,
    primaryContainer = PssgmmColors.DarkSage,
    onPrimaryContainer = PssgmmColors.DarkTextPrimary,
    secondary = PssgmmColors.DarkBronze,
    onSecondary = PssgmmColors.DarkBackground,
    secondaryContainer = Color(0xFF2B2418),
    onSecondaryContainer = PssgmmColors.DarkTextPrimary,
    tertiary = PssgmmColors.MutedSage,
    onTertiary = PssgmmColors.DeepHeritageGreen,
    background = PssgmmColors.DarkBackground,
    onBackground = PssgmmColors.DarkTextPrimary,
    surface = PssgmmColors.DarkSurface,
    onSurface = PssgmmColors.DarkTextPrimary,
    surfaceVariant = PssgmmColors.DarkSurfaceElevated,
    onSurfaceVariant = PssgmmColors.DarkTextSecondary,
    outline = PssgmmColors.DarkBorder,
    outlineVariant = PssgmmColors.DarkBorder,
    error = Color(0xFFF97066),
    onError = PssgmmColors.DarkBackground,
    errorContainer = Color(0xFF3E1816),
    onErrorContainer = Color(0xFFFEE4E2)
)

enum class ThemeMode { LIGHT, DARK, SYSTEM }

@Composable
fun PssgmmTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) PssgmmDarkColorScheme else PssgmmLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalPssgmmColors provides extendedColors,
        LocalPssgmmSpacing provides PssgmmSpacing()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PssgmmTypography,
            shapes = PssgmmShapes,
            content = content
        )
    }
}
