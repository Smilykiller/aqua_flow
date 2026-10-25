package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightAquaColorScheme = lightColorScheme(
    primary = OceanBluePrimary,
    onPrimary = OceanBlueOnPrimary,
    primaryContainer = OceanBlueContainer,
    onPrimaryContainer = OceanBlueOnContainer,
    secondary = TropicalTealSecondary,
    onSecondary = OceanBlueOnPrimary,
    secondaryContainer = TropicalTealContainer,
    onSecondaryContainer = TropicalTealOnContainer,
    tertiary = RoseCoralTertiary,
    onTertiary = OceanBlueOnPrimary,
    tertiaryContainer = RoseCoralContainer,
    onTertiaryContainer = RoseCoralOnContainer,
    background = AquaBackground,
    onBackground = AquaOnBackground,
    surface = AquaSurface,
    onSurface = AquaOnSurface,
    surfaceVariant = AquaSurfaceVariant,
    outline = AquaOutline
)

private val DarkAquaColorScheme = darkColorScheme(
    primary = AquaDarkPrimary,
    onPrimary = AquaDarkOnPrimary,
    primaryContainer = AquaDarkPrimaryContainer,
    onPrimaryContainer = AquaDarkOnPrimaryContainer,
    secondary = AquaDarkSecondary,
    onSecondary = AquaDarkOnPrimary,
    secondaryContainer = AquaDarkSecondaryContainer,
    onSecondaryContainer = AquaDarkOnSecondaryContainer,
    tertiary = CoralDarkTertiary,
    onTertiary = OceanBlueOnPrimary,
    tertiaryContainer = CoralDarkTertiaryContainer,
    onTertiaryContainer = CoralDarkOnTertiaryContainer,
    background = AquaDarkBackground,
    onBackground = AquaDarkOnBackground,
    surface = AquaDarkSurface,
    onSurface = AquaDarkOnSurface,
    surfaceVariant = AquaDarkSurfaceVariant,
    outline = AquaDarkOutline
)

private val HighContrastColorScheme = darkColorScheme(
    primary = HighContrastPrimary,
    onPrimary = HighContrastOnPrimary,
    primaryContainer = HighContrastPrimary,
    onPrimaryContainer = HighContrastOnPrimary,
    secondary = HighContrastSecondary,
    onSecondary = HighContrastOnPrimary,
    background = HighContrastBackground,
    onBackground = HighContrastOnSurface,
    surface = HighContrastSurface,
    onSurface = HighContrastOnSurface,
    outline = HighContrastOutline
)

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    HIGH_CONTRAST
}

@Composable
fun AquaFlowTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val context = LocalContext.current

    val colorScheme = when (themeMode) {
        AppThemeMode.HIGH_CONTRAST -> HighContrastColorScheme
        AppThemeMode.DARK -> DarkAquaColorScheme
        AppThemeMode.LIGHT -> LightAquaColorScheme
        AppThemeMode.SYSTEM -> {
            if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isSystemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (isSystemDark) DarkAquaColorScheme else LightAquaColorScheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Retain alias for existing previews or tests
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    AquaFlowTheme(
        themeMode = if (darkTheme) AppThemeMode.DARK else AppThemeMode.LIGHT,
        dynamicColor = dynamicColor,
        content = content
    )
}
