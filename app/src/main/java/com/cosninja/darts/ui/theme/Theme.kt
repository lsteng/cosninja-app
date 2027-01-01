package com.cosninja.darts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.Typography as TvTypography
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme

private val CosNinjaDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = TextPrimary,
    secondary = GoldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = DojoSurfaceHigh,
    onSecondaryContainer = GoldSoft,
    tertiary = JadeReady,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = DojoSurface,
    onSurface = TextPrimary,
    surfaceVariant = DojoSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    outline = DojoBorder
)

private val CosNinjaTvColorScheme = tvDarkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = TextPrimary,
    secondary = GoldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = DojoSurfaceHigh,
    onSecondaryContainer = GoldSoft,
    tertiary = JadeReady,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = DojoSurface,
    onSurface = TextPrimary,
    surfaceVariant = DojoSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    border = DojoBorder
)

private val CosNinjaTvTypography = TvTypography(
    displayLarge = CosNinjaTypography.displayLarge,
    displayMedium = CosNinjaTypography.displayMedium,
    headlineLarge = CosNinjaTypography.headlineLarge,
    headlineMedium = CosNinjaTypography.headlineMedium,
    titleLarge = CosNinjaTypography.titleLarge,
    titleMedium = CosNinjaTypography.titleMedium,
    bodyLarge = CosNinjaTypography.bodyLarge,
    bodyMedium = CosNinjaTypography.bodyMedium,
    labelLarge = CosNinjaTypography.labelLarge,
    labelMedium = CosNinjaTypography.labelMedium
)

@Composable
fun CosNinjaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CosNinjaDarkColorScheme,
        typography = CosNinjaTypography,
        content = content
    )
}

@Composable
fun CosNinjaTvTheme(content: @Composable () -> Unit) {
    TvMaterialTheme(
        colorScheme = CosNinjaTvColorScheme,
        typography = CosNinjaTvTypography
    ) {
        MaterialTheme(
            colorScheme = CosNinjaDarkColorScheme,
            typography = CosNinjaTypography,
            content = content
        )
    }
}
