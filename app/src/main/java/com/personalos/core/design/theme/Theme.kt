package com.personalos.core.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

private val LightColorScheme = lightColorScheme(
    primary = SlateBluePrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = PowderBlueLight,
    onPrimaryContainer = DeepSlateText,
    secondary = SilverBlue,
    onSecondary = DeepSlateText,
    secondaryContainer = ElevatedSurfaceLight,
    onSecondaryContainer = DeepSlateText,
    background = CloudWhite,
    onBackground = DeepSlateText,
    surface = SurfaceWhite,
    onSurface = DeepSlateText,
    surfaceVariant = ElevatedSurfaceLight,
    onSurfaceVariant = SecondaryTextLight,
    outline = MistBorderLight,
    outlineVariant = SilverBlue,
    error = ErrorLight,
    onError = SurfaceWhite,
)

private val NightColorScheme = darkColorScheme(
    primary = PowderBlueAccentNight,
    onPrimary = MidnightBackground,
    primaryContainer = MistBlueNight,
    onPrimaryContainer = SoftTextNight,
    secondary = MistBlueNight,
    onSecondary = SoftTextNight,
    secondaryContainer = ElevatedSurfaceNight,
    onSecondaryContainer = SoftTextNight,
    background = MidnightBackground,
    onBackground = SoftTextNight,
    surface = DeepNavySurface,
    onSurface = SoftTextNight,
    surfaceVariant = ElevatedSurfaceNight,
    onSurfaceVariant = SecondaryTextNight,
    outline = BorderNight,
    outlineVariant = MistBlueNight,
    error = ErrorNight,
    onError = MidnightBackground,
)

fun shouldUseNightTheme(
    themeMode: ThemeMode,
    isSystemInDarkTheme: Boolean,
): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme
    ThemeMode.LIGHT -> false
    ThemeMode.NIGHT -> true
}

@Composable
fun PersonalOSTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useNight = shouldUseNightTheme(
        themeMode = themeMode,
        isSystemInDarkTheme = isSystemInDarkTheme(),
    )
    val colors = if (useNight) NightPersonalOSColors else LightPersonalOSColors
    val colorScheme = if (useNight) NightColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalPersonalOSColors provides colors,
        LocalPersonalOSTypeScale provides DefaultPersonalOSTypeScale,
        LocalPersonalOSSpacing provides DefaultPersonalOSSpacing,
        LocalPersonalOSDimensions provides DefaultPersonalOSDimensions,
        LocalPersonalOSShapes provides DefaultPersonalOSShapes,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PersonalOSTypography,
            shapes = PersonalOSMaterialShapes,
            content = content,
        )
    }
}

object PersonalOSTheme {
    val colors: PersonalOSColors
        @Composable
        @ReadOnlyComposable
        get() = LocalPersonalOSColors.current

    val typography: PersonalOSTypeScale
        @Composable
        @ReadOnlyComposable
        get() = LocalPersonalOSTypeScale.current

    val spacing: PersonalOSSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalPersonalOSSpacing.current

    val dimensions: PersonalOSDimensions
        @Composable
        @ReadOnlyComposable
        get() = LocalPersonalOSDimensions.current

    val shapes: PersonalOSShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalPersonalOSShapes.current
}
