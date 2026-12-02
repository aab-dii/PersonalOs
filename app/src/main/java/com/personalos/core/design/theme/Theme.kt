package com.personalos.core.design.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = OceanBluePrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = HeroSkyTintLight,
    onPrimaryContainer = DeepNavyText,
    secondary = SkyBlueAccent,
    onSecondary = DeepNavyText,
    secondaryContainer = ElevatedSkySurfaceLight,
    onSecondaryContainer = DeepNavyText,
    background = CloudBackgroundLight,
    onBackground = DeepNavyText,
    surface = SurfaceWhite,
    onSurface = DeepNavyText,
    surfaceVariant = ElevatedSkySurfaceLight,
    onSurfaceVariant = SlateNavySecondaryText,
    outline = SkyBorderLight,
    outlineVariant = HeroSkyTintLight,
    error = ErrorLight,
    onError = SurfaceWhite,
)

private val NightColorScheme = darkColorScheme(
    primary = SkyBluePrimaryNight,
    onPrimary = DeepNavyBackgroundNight,
    primaryContainer = OceanBlueSecondaryNight,
    onPrimaryContainer = CloudTextNight,
    secondary = OceanBlueSecondaryNight,
    onSecondary = CloudTextNight,
    secondaryContainer = ElevatedNavySurfaceNight,
    onSecondaryContainer = CloudTextNight,
    background = DeepNavyBackgroundNight,
    onBackground = CloudTextNight,
    surface = NavySurfaceNight,
    onSurface = CloudTextNight,
    surfaceVariant = ElevatedNavySurfaceNight,
    onSurfaceVariant = SoftSlateTextNight,
    outline = BorderNight,
    outlineVariant = OceanBlueSecondaryNight,
    error = ErrorNight,
    onError = DeepNavyBackgroundNight,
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

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useNight
                    isAppearanceLightNavigationBars = !useNight
                }
            }
        }
    }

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
