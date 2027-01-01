package com.mistrialog.fieldsofmistria.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val DarkColorScheme = darkColorScheme(
    primary = CaldarusPrimaryDark,
    onPrimary = CaldarusOnPrimaryDark,
    primaryContainer = CaldarusPrimaryContainerDark,
    onPrimaryContainer = CaldarusOnPrimaryContainerDark,
    secondary = CaldarusSecondaryDark,
    onSecondary = CaldarusOnSecondaryDark,
    secondaryContainer = CaldarusSecondaryContainerDark,
    onSecondaryContainer = CaldarusOnSecondaryContainerDark,
    tertiary = CaldarusTertiaryDark,
    onTertiary = CaldarusOnTertiaryDark,
    tertiaryContainer = CaldarusTertiaryContainerDark,
    onTertiaryContainer = CaldarusOnTertiaryContainerDark,
    error = CaldarusErrorDark,
    onError = CaldarusOnErrorDark,
    errorContainer = CaldarusErrorContainerDark,
    onErrorContainer = CaldarusOnErrorContainerDark,
    background = CaldarusSurfaceDark,
    onBackground = CaldarusOnSurfaceDark,
    surface = CaldarusSurfaceDark,
    onSurface = CaldarusOnSurfaceDark,
    surfaceVariant = CaldarusSurfaceContainerHighDark,
    onSurfaceVariant = CaldarusOnSurfaceVariantDark,
    surfaceContainerLowest = CaldarusSurfaceDark,
    surfaceContainerLow = CaldarusSurfaceContainerLowDark,
    surfaceContainer = CaldarusSurfaceContainerDark,
    surfaceContainerHigh = CaldarusSurfaceContainerHighDark,
    outline = CaldarusOutlineDark,
    outlineVariant = CaldarusOutlineVariantDark,
)

private val LightColorScheme = lightColorScheme(
    primary = MistriaPrimaryLight,
    onPrimary = MistriaOnPrimaryLight,
    primaryContainer = MistriaPrimaryContainerLight,
    onPrimaryContainer = MistriaOnPrimaryContainerLight,
    secondary = MistriaSecondaryLight,
    onSecondary = MistriaOnSecondaryLight,
    secondaryContainer = MistriaSecondaryContainerLight,
    onSecondaryContainer = MistriaOnSecondaryContainerLight,
    tertiary = MistriaTertiaryLight,
    onTertiary = MistriaOnTertiaryLight,
    tertiaryContainer = MistriaTertiaryContainerLight,
    onTertiaryContainer = MistriaOnTertiaryContainerLight,
    error = MistriaErrorLight,
    onError = MistriaOnErrorLight,
    errorContainer = MistriaErrorContainerLight,
    onErrorContainer = MistriaOnErrorContainerLight,
    background = MistriaSurfaceLight,
    onBackground = MistriaOnSurfaceLight,
    surface = MistriaSurfaceLight,
    onSurface = MistriaOnSurfaceLight,
    surfaceVariant = MistriaSurfaceContainerHighLight,
    onSurfaceVariant = MistriaOnSurfaceVariantLight,
    surfaceContainerLowest = MistriaSurfaceLight,
    surfaceContainerLow = MistriaSurfaceContainerLowLight,
    surfaceContainer = MistriaSurfaceContainerLight,
    surfaceContainerHigh = MistriaSurfaceContainerHighLight,
    outline = MistriaOutlineLight,
    outlineVariant = MistriaOutlineVariantLight,
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun MistriaLogTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val glassPalette = if (isDark) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(LocalMistriaGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MistriaTypography,
            content = content,
        )
    }
}
