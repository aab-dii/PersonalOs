package com.personalos.core.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class PersonalOSSpacing(
    val space4: Dp = 4.dp,
    val space8: Dp = 8.dp,
    val space12: Dp = 12.dp,
    val space16: Dp = 16.dp,
    val space24: Dp = 24.dp,
    val space32: Dp = 32.dp,
    val space40: Dp = 40.dp,
    val pageHorizontalPadding: Dp = 20.dp,
    val cardInternalPadding: Dp = 16.dp,
    val cardSpacing: Dp = 12.dp,
)

@Immutable
data class PersonalOSDimensions(
    val smallButtonHeight: Dp = 36.dp,
    val standardButtonHeight: Dp = 48.dp,
    val largeButtonHeight: Dp = 56.dp,
    val textInputMinHeight: Dp = 52.dp,
    val chipHeight: Dp = 32.dp,
    val iconTouchTarget: Dp = 48.dp,
)

val DefaultPersonalOSSpacing = PersonalOSSpacing()
val DefaultPersonalOSDimensions = PersonalOSDimensions()

val LocalPersonalOSSpacing = staticCompositionLocalOf { DefaultPersonalOSSpacing }
val LocalPersonalOSDimensions = staticCompositionLocalOf { DefaultPersonalOSDimensions }
