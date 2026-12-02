package com.personalos.core.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Light palette — Fresh Soft Minimal: Direction 2 (Lively Sky & Mint)
val CloudBackgroundLight = Color(0xFFF6F8FA)
val HeroSkyTintLight = Color(0xFFD8ECFA)
val SurfaceWhite = Color(0xFFFFFFFF)
val ElevatedSkySurfaceLight = Color(0xFFDDF0FC)
val SkyBorderLight = Color(0xFFCCE0EE)
val OceanBluePrimary = Color(0xFF3D83BD)
val OceanBlueGradientEndLight = Color(0xFF2B6AA0)
val OceanBlueDeepLight = Color(0xFF225684)
val ProfileHeroPillLight = Color(0xFF1B476E)
val ProfileAboutChipLight = Color(0xFFEEF4F8)
val ProfileSubtleDividerLight = Color(0xFFE6F0F7)
val SignOutBorderLight = Color(0xFFE8C4BE)
val SkyBlueAccent = Color(0xFF75B9E7)
val DeepNavyText = Color(0xFF263746)
val SlateNavySecondaryText = Color(0xFF4E6578)

// Night palette — Fresh Soft Minimal: Direction 3 (Deep Navy Night)
val DeepNavyBackgroundNight = Color(0xFF15202B)
val MidNavyGradientNight = Color(0xFF1B2936)
val NavySurfaceNight = Color(0xFF213242)
val ElevatedNavySurfaceNight = Color(0xFF263746)
val HeroCardGradientStartNight = Color(0xFF263746)
val HeroCardGradientEndNight = Color(0xFF1E2D3B)
val BorderNight = Color(0xFF354C61)
val ProfileSubtleDividerNight = Color(0xFF2E4254)
val SignOutBorderNight = Color(0xFF5A4640)
val SkyBluePrimaryNight = Color(0xFF75B9E7)
val OceanBlueSecondaryNight = Color(0xFF3D83BD)
val CloudTextNight = Color(0xFFF6F8FA)
val SoftSlateTextNight = Color(0xFF9CB3C7)

// Supporting category colors (selective pastel chips & states)
val MintCategory = Color(0xFFA9DCC8)
val ButterCategory = Color(0xFFF3D98B)
val LavenderCategory = Color(0xFFC8B9E8)
val PeachCategory = Color(0xFFF5C9A9)
val CategoryChipText = Color(0xFF263746)

// Semantic colors
val SuccessLight = Color(0xFF2E7D5B)
val SuccessNight = Color(0xFFA9DCC8)
val WarningLight = Color(0xFF9A6B16)
val WarningNight = Color(0xFFF3D98B)
val ErrorLight = Color(0xFFB84A39)
val ErrorNight = Color(0xFFF5C9A9)
val InfoLight = Color(0xFF3D83BD)
val InfoNight = Color(0xFF75B9E7)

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
    val heroHeaderBackground: Color = if (isNight) DeepNavyBackgroundNight else HeroSkyTintLight,
    val heroCardBackground: Color = if (isNight) NavySurfaceNight else OceanBluePrimary,
    val heroCardBorder: Color = if (isNight) OceanBlueSecondaryNight else OceanBluePrimary,
    val primaryButtonContainer: Color = if (isNight) SkyBluePrimaryNight else DeepNavyText,
    val primaryButtonContent: Color = if (isNight) DeepNavyBackgroundNight else SurfaceWhite,
    val accentButtonContainer: Color = if (isNight) SkyBluePrimaryNight else OceanBluePrimary,
    val accentButtonContent: Color = if (isNight) DeepNavyBackgroundNight else SurfaceWhite,
    val onCategoryChip: Color = CategoryChipText,
    val pageGradientStart: Color = if (isNight) DeepNavyBackgroundNight else HeroSkyTintLight,
    val pageGradientMid: Color = if (isNight) MidNavyGradientNight else CloudBackgroundLight,
    val pageGradientEnd: Color = if (isNight) DeepNavyBackgroundNight else CloudBackgroundLight,
    val pageGradientMidStop: Float = if (isNight) 0.55f else 0.45f,
    val heroCardGradientStart: Color = if (isNight) HeroCardGradientStartNight else OceanBluePrimary,
    val heroCardGradientEnd: Color = if (isNight) HeroCardGradientEndNight else OceanBlueGradientEndLight,
) {
    val pageBackgroundBrush: Brush
        get() = Brush.verticalGradient(
            0.0f to pageGradientStart,
            pageGradientMidStop to pageGradientMid,
            1.0f to pageGradientEnd,
        )

    val heroCardBrush: Brush
        get() = Brush.verticalGradient(
            0.0f to heroCardGradientStart,
            1.0f to heroCardGradientEnd,
        )
}

val LightPersonalOSColors = PersonalOSColors(
    isNight = false,
    background = CloudBackgroundLight,
    surface = SurfaceWhite,
    elevatedSurface = ElevatedSkySurfaceLight,
    border = SkyBorderLight,
    primary = OceanBluePrimary,
    onPrimary = SurfaceWhite,
    accent = SkyBlueAccent,
    secondaryAccent = HeroSkyTintLight,
    textPrimary = DeepNavyText,
    textSecondary = SlateNavySecondaryText,
    categoryWellbeing = MintCategory,
    categoryPersonal = ButterCategory,
    categoryLearning = LavenderCategory,
    categoryNotes = PeachCategory,
    success = SuccessLight,
    warning = WarningLight,
    error = ErrorLight,
    info = InfoLight,
    heroHeaderBackground = HeroSkyTintLight,
    heroCardBackground = OceanBluePrimary,
    heroCardBorder = OceanBluePrimary,
    primaryButtonContainer = DeepNavyText,
    primaryButtonContent = SurfaceWhite,
    accentButtonContainer = OceanBluePrimary,
    accentButtonContent = SurfaceWhite,
    onCategoryChip = CategoryChipText,
    pageGradientStart = HeroSkyTintLight,
    pageGradientMid = CloudBackgroundLight,
    pageGradientEnd = CloudBackgroundLight,
    pageGradientMidStop = 0.45f,
    heroCardGradientStart = OceanBluePrimary,
    heroCardGradientEnd = OceanBlueGradientEndLight,
)

val NightPersonalOSColors = PersonalOSColors(
    isNight = true,
    background = DeepNavyBackgroundNight,
    surface = NavySurfaceNight,
    elevatedSurface = ElevatedNavySurfaceNight,
    border = BorderNight,
    primary = SkyBluePrimaryNight,
    onPrimary = DeepNavyBackgroundNight,
    accent = SkyBluePrimaryNight,
    secondaryAccent = OceanBlueSecondaryNight,
    textPrimary = CloudTextNight,
    textSecondary = SoftSlateTextNight,
    categoryWellbeing = MintCategory,
    categoryPersonal = ButterCategory,
    categoryLearning = LavenderCategory,
    categoryNotes = PeachCategory,
    success = SuccessNight,
    warning = WarningNight,
    error = ErrorNight,
    info = InfoNight,
    heroHeaderBackground = DeepNavyBackgroundNight,
    heroCardBackground = NavySurfaceNight,
    heroCardBorder = OceanBlueSecondaryNight,
    primaryButtonContainer = SkyBluePrimaryNight,
    primaryButtonContent = DeepNavyBackgroundNight,
    accentButtonContainer = SkyBluePrimaryNight,
    accentButtonContent = DeepNavyBackgroundNight,
    onCategoryChip = CategoryChipText,
    pageGradientStart = DeepNavyBackgroundNight,
    pageGradientMid = MidNavyGradientNight,
    pageGradientEnd = DeepNavyBackgroundNight,
    pageGradientMidStop = 0.55f,
    heroCardGradientStart = HeroCardGradientStartNight,
    heroCardGradientEnd = HeroCardGradientEndNight,
)

val LocalPersonalOSColors = staticCompositionLocalOf { LightPersonalOSColors }
