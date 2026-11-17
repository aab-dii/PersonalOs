package com.personalos.core.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light palette — Powder Blue identity
val CloudWhite = Color(0xFFF3F5F6)
val SurfaceWhite = Color(0xFFFFFFFF)
val MistBorderLight = Color(0xFFDCE5E9)
val PowderBlueLight = Color(0xFFA9BBC6)
val SilverBlue = Color(0xFFC4CDD4)
val SlateBluePrimary = Color(0xFF7F929D)
val DeepSlateText = Color(0xFF344652)
val SecondaryTextLight = Color(0xFF71818A)
val ElevatedSurfaceLight = Color(0xFFE4EAED)

// Night palette — Midnight Blue identity
val MidnightBackground = Color(0xFF171F27)
val DeepNavySurface = Color(0xFF202C37)
val ElevatedSurfaceNight = Color(0xFF293744)
val PowderBlueAccentNight = Color(0xFF8FA9B8)
val MistBlueNight = Color(0xFF526B7C)
val SoftTextNight = Color(0xFFDCE5E9)
val SecondaryTextNight = Color(0xFFA9BBC6)
val BorderNight = Color(0xFF344653)

// Supporting category colors (Light) & contrast-adjusted Night equivalents
val SageGrey = Color(0xFFD5DDD4)
val MutedSand = Color(0xFFE8DDD2)
val LavenderGrey = Color(0xFFDED9E5)
val DustyBlush = Color(0xFFE5D8D5)

val SageGreyNight = Color(0xFF2C3B34)
val MutedSandNight = Color(0xFF3F362C)
val LavenderGreyNight = Color(0xFF353140)
val DustyBlushNight = Color(0xFF3F3132)

// Semantic colors (initial candidates pending full contrast validation)
val SuccessLight = Color(0xFF6F927D)
val SuccessNight = Color(0xFF8EB69A)
val WarningLight = Color(0xFFC49B62)
val WarningNight = Color(0xFFD5B17A)
val ErrorLight = Color(0xFFB97878)
val ErrorNight = Color(0xFFD69A9A)
val InfoLight = Color(0xFF7F9EAF)
val InfoNight = Color(0xFF91B3C5)

@Immutable
data class PersonalOSColors(
    val isNight: Boolean,
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val categoryWellbeing: Color,
    val categoryPersonal: Color,
    val categoryLearning: Color,
    val categoryNotes: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val info: Color,
)

val LightPersonalOSColors = PersonalOSColors(
    isNight = false,
    background = CloudWhite,
    surface = SurfaceWhite,
    elevatedSurface = ElevatedSurfaceLight,
    border = MistBorderLight,
    primary = SlateBluePrimary,
    onPrimary = SurfaceWhite,
    accent = PowderBlueLight,
    secondaryAccent = SilverBlue,
    textPrimary = DeepSlateText,
    textSecondary = SecondaryTextLight,
    categoryWellbeing = SageGrey,
    categoryPersonal = MutedSand,
    categoryLearning = LavenderGrey,
    categoryNotes = DustyBlush,
    success = SuccessLight,
    warning = WarningLight,
    error = ErrorLight,
    info = InfoLight,
)

val NightPersonalOSColors = PersonalOSColors(
    isNight = true,
    background = MidnightBackground,
    surface = DeepNavySurface,
    elevatedSurface = ElevatedSurfaceNight,
    border = BorderNight,
    primary = PowderBlueAccentNight,
    onPrimary = MidnightBackground,
    accent = PowderBlueAccentNight,
    secondaryAccent = MistBlueNight,
    textPrimary = SoftTextNight,
    textSecondary = SecondaryTextNight,
    categoryWellbeing = SageGreyNight,
    categoryPersonal = MutedSandNight,
    categoryLearning = LavenderGreyNight,
    categoryNotes = DustyBlushNight,
    success = SuccessNight,
    warning = WarningNight,
    error = ErrorNight,
    info = InfoNight,
)

val LocalPersonalOSColors = staticCompositionLocalOf { LightPersonalOSColors }
