package com.eli.ballisticspec.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalNightVisionActive
import com.eli.ballisticspec.core.model.DotColorPreset
import kotlin.math.roundToInt

/**
 * Ordered spectrum palette for the gradient line slider.
 */
private val orderedPresets = listOf(
    DotColorPreset.CRIMSON_RED,
    DotColorPreset.TANGERINE_ORANGE,
    DotColorPreset.AMBER_GOLD,
    DotColorPreset.SIGNAL_YELLOW,
    DotColorPreset.NEON_GREEN,
    DotColorPreset.ELECTRIC_BLUE,
    DotColorPreset.HOT_PINK,
    DotColorPreset.BRIGHT_WHITE
)

/**
 * A modern, continuous Full HSV Rainbow Spectrum + White Gradient Line Slider component
 * for selecting target canvas dot colors in Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticDotColorGradientSlider(
    title: String,
    selectedColor: DotColorPreset,
    onColorSelected: (DotColorPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val isNightVisionActive = LocalNightVisionActive.current

    val targetIndex = remember(selectedColor) {
        orderedPresets.indexOf(selectedColor).coerceAtLeast(0).toFloat()
    }
    var sliderPosition by remember { mutableFloatStateOf(targetIndex) }

    LaunchedEffect(selectedColor) {
        val currentNearestIndex = sliderPosition.roundToInt().coerceIn(0, orderedPresets.lastIndex)
        if (orderedPresets[currentNearestIndex] != selectedColor) {
            sliderPosition = targetIndex
        }
    }

    val gradientColors = remember {
        orderedPresets.map { Color(it.hex) }
    }
    val displayGradientColors = remember(gradientColors, isRtl) {
        if (isRtl) gradientColors.reversed() else gradientColors
    }

    val maxIndex = (orderedPresets.size - 1).toFloat()
    val clampedPos = sliderPosition.coerceIn(0f, maxIndex)
    val lowerIndex = clampedPos.toInt().coerceIn(0, orderedPresets.lastIndex)
    val upperIndex = (lowerIndex + 1).coerceAtMost(orderedPresets.lastIndex)
    val fraction = clampedPos - lowerIndex

    val targetScrubColor = lerp(
        start = Color(orderedPresets[lowerIndex].hex),
        stop = Color(orderedPresets[upperIndex].hex),
        fraction = fraction
    )

    val animatedColor by animateColorAsState(
        targetValue = targetScrubColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "ColorSliderAnimation"
    )

    val nearestPresetIndex = clampedPos.roundToInt().coerceIn(0, orderedPresets.lastIndex)
    val currentPreset = orderedPresets[nearestPresetIndex]
    val thumbBorderColor = when {
        currentPreset == DotColorPreset.BRIGHT_WHITE -> MaterialTheme.colorScheme.outline
        isNightVisionActive -> MaterialTheme.colorScheme.onSurface
        else -> Color.White
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // 12dp Compact Gradient Line Track (inset by 13dp thumb radius to track thumb center travel)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.horizontalGradient(displayGradientColors))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(6.dp)
                    )
            )

            // Transparent M3 Slider for Touch Handling & Thumb Rendering
            Slider(
                value = sliderPosition,
                onValueChange = { newPos ->
                    sliderPosition = newPos
                    val newNearestIndex = newPos.roundToInt().coerceIn(0, orderedPresets.lastIndex)
                    val newPreset = orderedPresets[newNearestIndex]
                    if (newPreset != selectedColor) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onColorSelected(newPreset)
                    }
                },
                valueRange = 0f..maxIndex,
                colors = SliderDefaults.colors(
                    thumbColor = animatedColor,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                ),
                thumb = {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(animatedColor)
                            .border(
                                width = 2.5.dp,
                                color = thumbBorderColor,
                                shape = CircleShape
                            )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticDotColorGradientSliderLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticDotColorGradientSlider(
            title = "Calibration Dot Color",
            selectedColor = DotColorPreset.ELECTRIC_BLUE,
            onColorSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticDotColorGradientSliderDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticDotColorGradientSlider(
            title = "Calibration Dot Color",
            selectedColor = DotColorPreset.ELECTRIC_BLUE,
            onColorSelected = {}
        )
    }
}
