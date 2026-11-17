package com.personalos.core.design.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class PersonalOSShapes(
    val smallCard: Shape = RoundedCornerShape(16.dp),
    val standardCard: Shape = RoundedCornerShape(20.dp),
    val largeCard: Shape = RoundedCornerShape(24.dp),
    val bottomSheetTop: Shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    val input: Shape = RoundedCornerShape(16.dp),
    val button: Shape = RoundedCornerShape(16.dp),
    val pill: Shape = CircleShape,
)

val DefaultPersonalOSShapes = PersonalOSShapes()

val PersonalOSMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

val LocalPersonalOSShapes = staticCompositionLocalOf { DefaultPersonalOSShapes }
