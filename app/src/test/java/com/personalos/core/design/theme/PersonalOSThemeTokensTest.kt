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
        assertEquals(Color(0xFFF3F5F6), LightPersonalOSColors.background)
        assertEquals(Color(0xFFFFFFFF), LightPersonalOSColors.surface)
        assertEquals(Color(0xFFE4EAED), LightPersonalOSColors.elevatedSurface)
        assertEquals(Color(0xFFDCE5E9), LightPersonalOSColors.border)
        assertEquals(Color(0xFF7F929D), LightPersonalOSColors.primary)
        assertEquals(Color(0xFFA9BBC6), LightPersonalOSColors.accent)
        assertEquals(Color(0xFFC4CDD4), LightPersonalOSColors.secondaryAccent)
        assertEquals(Color(0xFF344652), LightPersonalOSColors.textPrimary)
        assertEquals(Color(0xFF71818A), LightPersonalOSColors.textSecondary)
        assertEquals(Color(0xFFD5DDD4), LightPersonalOSColors.categoryWellbeing)
        assertEquals(Color(0xFFE8DDD2), LightPersonalOSColors.categoryPersonal)
        assertEquals(Color(0xFFDED9E5), LightPersonalOSColors.categoryLearning)
        assertEquals(Color(0xFFE5D8D5), LightPersonalOSColors.categoryNotes)
        assertEquals(Color(0xFF6F927D), LightPersonalOSColors.success)
        assertEquals(Color(0xFFC49B62), LightPersonalOSColors.warning)
        assertEquals(Color(0xFFB97878), LightPersonalOSColors.error)
        assertEquals(Color(0xFF7F9EAF), LightPersonalOSColors.info)
        assertFalse(LightPersonalOSColors.isNight)
    }

    @Test
    fun nightColorTokens_matchDesignSystemSpec() {
        assertEquals(Color(0xFF171F27), NightPersonalOSColors.background)
        assertEquals(Color(0xFF202C37), NightPersonalOSColors.surface)
        assertEquals(Color(0xFF293744), NightPersonalOSColors.elevatedSurface)
        assertEquals(Color(0xFF344653), NightPersonalOSColors.border)
        assertEquals(Color(0xFF8FA9B8), NightPersonalOSColors.primary)
        assertEquals(Color(0xFF8FA9B8), NightPersonalOSColors.accent)
        assertEquals(Color(0xFF526B7C), NightPersonalOSColors.secondaryAccent)
        assertEquals(Color(0xFFDCE5E9), NightPersonalOSColors.textPrimary)
        assertEquals(Color(0xFFA9BBC6), NightPersonalOSColors.textSecondary)
        assertEquals(Color(0xFF8EB69A), NightPersonalOSColors.success)
        assertEquals(Color(0xFFD5B17A), NightPersonalOSColors.warning)
        assertEquals(Color(0xFFD69A9A), NightPersonalOSColors.error)
        assertEquals(Color(0xFF91B3C5), NightPersonalOSColors.info)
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
