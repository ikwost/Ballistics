package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 Shape Scale for BallisticSpec.
 * Maps semantic shape tokens across all atomic and domain components.
 */
val BallisticShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val DialogShape = RoundedCornerShape(20.dp)
val SectionShape = RoundedCornerShape(16.dp)
val BottomSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val CircularPillShape = CircleShape
