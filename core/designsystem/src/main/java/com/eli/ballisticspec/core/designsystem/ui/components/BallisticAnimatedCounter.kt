package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits

/**
 * Modern Telegram-style vertical flipping rolling digit counter for ballistic metrics.
 *
 * Each character in [value] smoothly transitions with vertical slide-and-fade physics
 * when numbers or text update, providing satisfying tactile visual continuity.
 */
@Composable
fun BallisticAnimatedCounter(
    value: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.semantics(mergeDescendants = true) {
                if (value.length > 1) {
                    text = AnnotatedString(value)
                }
                contentDescription = value
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            val effectiveStyle = style.withTabularDigits()
            value.forEachIndexed { index, char ->
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        (slideInVertically(
                            initialOffsetY = { height -> height },
                            animationSpec = BallisticMotion.telegramSpatialSpring()
                        ) + fadeIn(
                            animationSpec = BallisticMotion.fastEffectsSpring()
                        )).togetherWith(
                            slideOutVertically(
                                targetOffsetY = { height -> -height },
                                animationSpec = BallisticMotion.telegramSpatialSpring()
                            ) + fadeOut(
                                animationSpec = BallisticMotion.fastEffectsSpring()
                            )
                        )
                    },
                    label = "AnimatedDigitCounter_$index"
                ) { targetChar ->
                    Text(
                        text = targetChar.toString(),
                        style = effectiveStyle,
                        color = color,
                        fontWeight = fontWeight
                    )
                }
            }
        }
    }
}

@BallisticThemePreviews
@Composable
private fun BallisticAnimatedCounter_Nominal_Preview() {
    BallisticPreviewEnvironment(darkTheme = false, fullScreen = false) {
        BallisticAnimatedCounter(
            value = "1,420.50 m/s",
            style = androidx.compose.material3.MaterialTheme.typography.headlineMedium
        )
    }
}
