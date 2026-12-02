package com.personalos.core.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalOSThemeTokensTest {
    @Test
    fun lightColorTokens_matchDesignSystemSpec() {
        assertEquals(Color(0xFFF6F8FA), LightPersonalOSColors.background)
        assertEquals(Color(0xFFFFFFFF), LightPersonalOSColors.surface)
        assertEquals(Color(0xFFDDF0FC), LightPersonalOSColors.elevatedSurface)
        assertEquals(Color(0xFFCCE0EE), LightPersonalOSColors.border)
        assertEquals(Color(0xFF3D83BD), LightPersonalOSColors.primary)
        assertEquals(Color(0xFFFFFFFF), LightPersonalOSColors.onPrimary)
        assertEquals(Color(0xFF75B9E7), LightPersonalOSColors.accent)
        assertEquals(Color(0xFFD8ECFA), LightPersonalOSColors.secondaryAccent)
        assertEquals(Color(0xFF263746), LightPersonalOSColors.textPrimary)
        assertEquals(Color(0xFF4E6578), LightPersonalOSColors.textSecondary)
        assertEquals(Color(0xFFD8ECFA), LightPersonalOSColors.heroHeaderBackground)
        assertEquals(Color(0xFF3D83BD), LightPersonalOSColors.heroCardBackground)
        assertEquals(Color(0xFF263746), LightPersonalOSColors.primaryButtonContainer)
        assertEquals(Color(0xFFFFFFFF), LightPersonalOSColors.primaryButtonContent)
        assertEquals(Color(0xFFA9DCC8), LightPersonalOSColors.categoryWellbeing)
        assertEquals(Color(0xFFF3D98B), LightPersonalOSColors.categoryPersonal)
        assertEquals(Color(0xFFC8B9E8), LightPersonalOSColors.categoryLearning)
        assertEquals(Color(0xFFF5C9A9), LightPersonalOSColors.categoryNotes)
        assertEquals(Color(0xFF263746), LightPersonalOSColors.onCategoryChip)
        assertEquals(Color(0xFF2E7D5B), LightPersonalOSColors.success)
        assertEquals(Color(0xFF9A6B16), LightPersonalOSColors.warning)
        assertEquals(Color(0xFFB84A39), LightPersonalOSColors.error)
        assertEquals(Color(0xFF3D83BD), LightPersonalOSColors.info)
        assertEquals(Color(0xFFD8ECFA), LightPersonalOSColors.pageGradientStart)
        assertEquals(Color(0xFFF6F8FA), LightPersonalOSColors.pageGradientMid)
        assertEquals(Color(0xFFF6F8FA), LightPersonalOSColors.pageGradientEnd)
        assertEquals(0.45f, LightPersonalOSColors.pageGradientMidStop, 0.001f)
        assertEquals(Color(0xFF3D83BD), LightPersonalOSColors.heroCardGradientStart)
        assertEquals(Color(0xFF2B6AA0), LightPersonalOSColors.heroCardGradientEnd)
        assertFalse(LightPersonalOSColors.isNight)
    }

    @Test
    fun nightColorTokens_matchDesignSystemSpec() {
        assertEquals(Color(0xFF15202B), NightPersonalOSColors.background)
        assertEquals(Color(0xFF213242), NightPersonalOSColors.surface)
        assertEquals(Color(0xFF263746), NightPersonalOSColors.elevatedSurface)
        assertEquals(Color(0xFF354C61), NightPersonalOSColors.border)
        assertEquals(Color(0xFF75B9E7), NightPersonalOSColors.primary)
        assertEquals(Color(0xFF15202B), NightPersonalOSColors.onPrimary)
        assertEquals(Color(0xFF75B9E7), NightPersonalOSColors.accent)
        assertEquals(Color(0xFF3D83BD), NightPersonalOSColors.secondaryAccent)
        assertEquals(Color(0xFFF6F8FA), NightPersonalOSColors.textPrimary)
        assertEquals(Color(0xFF9CB3C7), NightPersonalOSColors.textSecondary)
        assertEquals(Color(0xFF15202B), NightPersonalOSColors.heroHeaderBackground)
        assertEquals(Color(0xFF213242), NightPersonalOSColors.heroCardBackground)
        assertEquals(Color(0xFF3D83BD), NightPersonalOSColors.heroCardBorder)
        assertEquals(Color(0xFF75B9E7), NightPersonalOSColors.primaryButtonContainer)
        assertEquals(Color(0xFF15202B), NightPersonalOSColors.primaryButtonContent)
        assertEquals(Color(0xFFA9DCC8), NightPersonalOSColors.categoryWellbeing)
        assertEquals(Color(0xFFF3D98B), NightPersonalOSColors.categoryPersonal)
        assertEquals(Color(0xFFC8B9E8), NightPersonalOSColors.categoryLearning)
        assertEquals(Color(0xFFF5C9A9), NightPersonalOSColors.categoryNotes)
        assertEquals(Color(0xFFA9DCC8), NightPersonalOSColors.success)
        assertEquals(Color(0xFFF3D98B), NightPersonalOSColors.warning)
        assertEquals(Color(0xFFF5C9A9), NightPersonalOSColors.error)
        assertEquals(Color(0xFF75B9E7), NightPersonalOSColors.info)
        assertEquals(Color(0xFF15202B), NightPersonalOSColors.pageGradientStart)
        assertEquals(Color(0xFF1B2936), NightPersonalOSColors.pageGradientMid)
        assertEquals(Color(0xFF15202B), NightPersonalOSColors.pageGradientEnd)
        assertEquals(0.55f, NightPersonalOSColors.pageGradientMidStop, 0.001f)
        assertEquals(Color(0xFF263746), NightPersonalOSColors.heroCardGradientStart)
        assertEquals(Color(0xFF1E2D3B), NightPersonalOSColors.heroCardGradientEnd)
        assertTrue(NightPersonalOSColors.isNight)
    }

    @Test
    fun typeScale_matchesDesignSystemSpec() {
        val scale = DefaultPersonalOSTypeScale
        assertEquals(32.sp, scale.display.fontSize)
        assertEquals(FontWeight.Bold, scale.display.fontWeight)
        assertEquals(40.sp, scale.display.lineHeight)
        assertEquals((-0.5).sp, scale.display.letterSpacing)

        assertEquals(28.sp, scale.h1.fontSize)
        assertEquals(FontWeight.Bold, scale.h1.fontWeight)
        assertEquals(36.sp, scale.h1.lineHeight)

        assertEquals(24.sp, scale.h2.fontSize)
        assertEquals(FontWeight.SemiBold, scale.h2.fontWeight)
        assertEquals(32.sp, scale.h2.lineHeight)

        assertEquals(20.sp, scale.h3.fontSize)
        assertEquals(FontWeight.SemiBold, scale.h3.fontWeight)
        assertEquals(28.sp, scale.h3.lineHeight)

        assertEquals(18.sp, scale.h4.fontSize)
        assertEquals(FontWeight.SemiBold, scale.h4.fontWeight)
        assertEquals(26.sp, scale.h4.lineHeight)

        assertEquals(16.sp, scale.bodyLarge.fontSize)
        assertEquals(FontWeight.Normal, scale.bodyLarge.fontWeight)
        assertEquals(24.sp, scale.bodyLarge.lineHeight)

        assertEquals(14.sp, scale.body.fontSize)
        assertEquals(FontWeight.Normal, scale.body.fontWeight)
        assertEquals(21.sp, scale.body.lineHeight)

        assertEquals(14.sp, scale.label.fontSize)
        assertEquals(FontWeight.Medium, scale.label.fontWeight)
        assertEquals(20.sp, scale.label.lineHeight)

        assertEquals(12.sp, scale.caption.fontSize)
        assertEquals(FontWeight.Normal, scale.caption.fontWeight)
        assertEquals(16.sp, scale.caption.lineHeight)

        assertEquals(11.sp, scale.overline.fontSize)
        assertEquals(FontWeight.SemiBold, scale.overline.fontWeight)
        assertEquals(16.sp, scale.overline.lineHeight)
        assertEquals(0.6.sp, scale.overline.letterSpacing)
    }

    @Test
    fun spacingAndDimensions_follow4dpBaseGrid() {
        val spacing = DefaultPersonalOSSpacing
        assertEquals(4.dp, spacing.space4)
        assertEquals(8.dp, spacing.space8)
        assertEquals(12.dp, spacing.space12)
        assertEquals(16.dp, spacing.space16)
        assertEquals(24.dp, spacing.space24)
        assertEquals(32.dp, spacing.space32)
        assertEquals(40.dp, spacing.space40)
        assertEquals(20.dp, spacing.pageHorizontalPadding)
        assertEquals(16.dp, spacing.cardInternalPadding)
        assertEquals(12.dp, spacing.cardSpacing)

        val dims = DefaultPersonalOSDimensions
        assertEquals(36.dp, dims.smallButtonHeight)
        assertEquals(48.dp, dims.standardButtonHeight)
        assertEquals(56.dp, dims.largeButtonHeight)
        assertEquals(52.dp, dims.textInputMinHeight)
        assertEquals(32.dp, dims.chipHeight)
        assertEquals(48.dp, dims.iconTouchTarget)
    }

    @Test
    fun shouldUseNightTheme_resolvesAllModesAccurately() {
        assertFalse(shouldUseNightTheme(ThemeMode.SYSTEM, isSystemInDarkTheme = false))
        assertTrue(shouldUseNightTheme(ThemeMode.SYSTEM, isSystemInDarkTheme = true))
        assertFalse(shouldUseNightTheme(ThemeMode.LIGHT, isSystemInDarkTheme = true))
        assertTrue(shouldUseNightTheme(ThemeMode.NIGHT, isSystemInDarkTheme = false))
    }
}
