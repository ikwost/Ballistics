package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment

enum class BallisticSpecNoticeBannerVariant {
    PRIMARY,
    SURFACE,
    WARNING,
    ERROR
}

/** Presentation roles only; callers retain diagnostic meaning and localized copy. */
data class BallisticSpecNoticeBannerAppearance(
    val containerColor: Color,
    val borderColor: Color,
    val iconColor: Color,
    val titleColor: Color,
    val subtitleColor: Color,
    val iconContainerColor: Color? = null,
    val shape: Shape? = null,
    val borderWidth: Dp = 1.dp
)

/**
 * Universal Contextual Notice and Instruction Banner with spring-animated icons
 * and phase-deferred graphics layer rendering.
 */
@Composable
fun BallisticSpecNoticeBanner(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector = BallisticIcons.CheckCircle,
    variant: BallisticSpecNoticeBannerVariant = BallisticSpecNoticeBannerVariant.PRIMARY,
    buttonText: String? = null,
    buttonIcon: ImageVector? = BallisticIcons.ArrowForward,
    onButtonClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val containerColor = when (variant) {
        BallisticSpecNoticeBannerVariant.PRIMARY -> MaterialTheme.colorScheme.primaryContainer
        BallisticSpecNoticeBannerVariant.SURFACE -> MaterialTheme.colorScheme.surfaceContainerHigh
        BallisticSpecNoticeBannerVariant.WARNING -> MaterialTheme.colorScheme.tertiaryContainer
        BallisticSpecNoticeBannerVariant.ERROR -> MaterialTheme.colorScheme.errorContainer
    }

    val contentColor = when (variant) {
        BallisticSpecNoticeBannerVariant.PRIMARY -> MaterialTheme.colorScheme.onPrimaryContainer
        BallisticSpecNoticeBannerVariant.SURFACE -> MaterialTheme.colorScheme.onSurface
        BallisticSpecNoticeBannerVariant.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
        BallisticSpecNoticeBannerVariant.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }

    val iconColor = when (variant) {
        BallisticSpecNoticeBannerVariant.PRIMARY -> MaterialTheme.colorScheme.onPrimaryContainer
        BallisticSpecNoticeBannerVariant.SURFACE -> MaterialTheme.colorScheme.primary
        BallisticSpecNoticeBannerVariant.WARNING -> MaterialTheme.colorScheme.onTertiaryContainer
        BallisticSpecNoticeBannerVariant.ERROR -> MaterialTheme.colorScheme.onErrorContainer
    }

    BallisticSpecNoticeBanner(
        title = title,
        appearance = BallisticSpecNoticeBannerAppearance(
            containerColor = containerColor,
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            iconColor = iconColor,
            titleColor = contentColor,
            subtitleColor = contentColor.copy(alpha = 0.85f)
        ),
        modifier = modifier,
        subtitle = subtitle,
        icon = icon,
        buttonText = buttonText,
        buttonIcon = buttonIcon,
        onButtonClick = onButtonClick,
        onClick = onClick
    )
}

/** Explicit appearance is required so legacy positional and trailing-lambda calls stay unambiguous. */
@Composable
fun BallisticSpecNoticeBanner(
    title: String,
    appearance: BallisticSpecNoticeBannerAppearance,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector = BallisticIcons.CheckCircle,
    buttonText: String? = null,
    buttonIcon: ImageVector? = BallisticIcons.ArrowForward,
    onButtonClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val iconScale = remember { Animatable(0.4f) }
    LaunchedEffect(title, icon) {
        iconScale.snapTo(0.4f)
        iconScale.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Surface(
        shape = appearance.shape ?: MaterialTheme.shapes.medium,
        color = appearance.containerColor,
        contentColor = appearance.titleColor,
        border = BorderStroke(appearance.borderWidth, appearance.borderColor),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable { onClick() } else Modifier
            )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val bannerIcon: @Composable () -> Unit = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = appearance.iconColor,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                        }
                )
            }

            val iconContent: @Composable () -> Unit = {
                if (appearance.iconContainerColor != null) {
                    Surface(color = appearance.iconContainerColor, shape = CircleShape) {
                        Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) { bannerIcon() }
                    }
                } else {
                    bannerIcon()
                }
            }

            val textContent: @Composable () -> Unit = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = appearance.titleColor
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = appearance.subtitleColor
                        )
                    }
                }
            }

            val hasButton = buttonText != null && onButtonClick != null

            if (hasButton && maxWidth < 480.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        iconContent()
                        Box(modifier = Modifier.weight(1f)) {
                            textContent()
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        BallisticSpecButton(
                            onClick = onButtonClick,
                            text = buttonText,
                            icon = buttonIcon,
                            variant = BallisticSpecButtonVariant.PRIMARY
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        iconContent()
                        Box(modifier = Modifier.weight(1f)) {
                            textContent()
                        }
                    }

                    if (hasButton) {
                        BallisticSpecButton(
                            onClick = onButtonClick,
                            text = buttonText,
                            icon = buttonIcon,
                            variant = BallisticSpecButtonVariant.PRIMARY,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecNoticeBannerLightPreview() {
    BallisticPreviewEnvironment(darkTheme = false, fullScreen = false) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecNoticeBanner(
                title = "Scale Calibrated (1.0 in)",
                subtitle = "Reference line locked. Ready for Aim Point.",
                buttonText = "Next",
                onButtonClick = {}
            )
        }
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecNoticeBannerDarkPreview() {
    BallisticPreviewEnvironment(darkTheme = true, fullScreen = false) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BallisticSpecNoticeBanner(
                title = "Scale Calibrated (1.0 in)",
                subtitle = "Reference line locked. Ready for Aim Point.",
                buttonText = "Next",
                onButtonClick = {}
            )
        }
    }
}
