package com.eli.ballisticspec.core.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticNightVisionPalette
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalNightVisionActive
import com.eli.ballisticspec.core.model.NightVisionColor
import kotlin.math.roundToInt

/**
 * Ordered 22-color phosphor spectrum for the Night Vision gradient slider.
 */
private val orderedNightVisionColors = NightVisionColor.entries

/**
 * Night Vision theme color picker modeled after [BallisticDotColorGradientSlider],
 * providing a smooth continuous gradient line slider across 22 Night Vision spectrum stops.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticNightVisionColorSlider(
    title: String,
    selectedColor: NightVisionColor,
    onColorSelected: (NightVisionColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val isNightVisionActive = LocalNightVisionActive.current

    val targetIndex = remember(selectedColor) {
        orderedNightVisionColors.indexOf(selectedColor).coerceAtLeast(0).toFloat()
    }
    val maxIndex = (orderedNightVisionColors.size - 1).toFloat()
    val sliderState = rememberSliderState(
        value = targetIndex,
        trackRange = 0f..maxIndex
    )
    var lastEmittedColor by remember { mutableStateOf(selectedColor) }

    LaunchedEffect(selectedColor) {
        lastEmittedColor = selectedColor
        val currentNearestIndex = sliderState.value.roundToInt().coerceIn(0, orderedNightVisionColors.lastIndex)
        if (orderedNightVisionColors[currentNearestIndex] != selectedColor) {
            sliderState.value = targetIndex
        }
    }

    val gradientColors = remember {
        orderedNightVisionColors.map { Color(it.hex) }
    }
    val displayGradientColors = remember(gradientColors, isRtl) {
        if (isRtl) gradientColors.reversed() else gradientColors
    }

    val clampedPos = sliderState.value.coerceIn(0f, maxIndex)
    val lowerIndex = clampedPos.toInt().coerceIn(0, orderedNightVisionColors.lastIndex)
    val upperIndex = (lowerIndex + 1).coerceAtMost(orderedNightVisionColors.lastIndex)
    val fraction = clampedPos - lowerIndex

    val targetScrubColor = lerp(
        start = Color(orderedNightVisionColors[lowerIndex].hex),
        stop = Color(orderedNightVisionColors[upperIndex].hex),
        fraction = fraction
    )

    val animatedColor by animateColorAsState(
        targetValue = targetScrubColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "NightVisionColorSliderAnimation"
    )

    val thumbBorderColor = when {
        animatedColor.luminance() > 0.65f -> MaterialTheme.colorScheme.outline
        isNightVisionActive -> MaterialTheme.colorScheme.onSurface
        else -> Color.White
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(animatedColor)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
            )
        }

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
                state = sliderState,
                onValueChange = { newPos ->
                    sliderState.value = newPos
                    val newNearestIndex = newPos.roundToInt().coerceIn(0, orderedNightVisionColors.lastIndex)
                    val newPreset = orderedNightVisionColors[newNearestIndex]
                    if (newPreset != lastEmittedColor) {
                        lastEmittedColor = newPreset
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onColorSelected(newPreset)
                    }
                },
                onValueChangeFinished = {
                    val snappedIndex = sliderState.value.roundToInt().coerceIn(0, orderedNightVisionColors.lastIndex)
                    val snappedPreset = orderedNightVisionColors[snappedIndex]
                    sliderState.value = snappedIndex.toFloat()
                    if (snappedPreset != lastEmittedColor) {
                        lastEmittedColor = snappedPreset
                        onColorSelected(snappedPreset)
                    }
                },
                colors = SliderDefaults.colors(
                    thumbColor = animatedColor,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent
                ),
                thumb = { _ ->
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
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = title
                    }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BallisticNightVisionColorSliderPreview() {
    BallisticSpecTheme(
        darkTheme = true,
        nightVision = true,
        nightVisionPalette = BallisticNightVisionPalette.GREEN
    ) {
        Surface {
            BallisticNightVisionColorSlider(
                title = "Night Vision Color",
                selectedColor = NightVisionColor.GREEN,
                onColorSelected = {},
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
