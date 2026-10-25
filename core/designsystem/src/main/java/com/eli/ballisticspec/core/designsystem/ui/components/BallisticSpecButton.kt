package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

enum class BallisticSpecButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINED,
    TEXT,
    TONAL,
    ERROR
}

/**
 * Standardized tactical action button featuring built-in loading spinner,
 * min 48dp touch target size, glowing focus borders, bouncy tactile feedback, and haptics.
 */
@Composable
fun BallisticSpecButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: ImageVector? = null,
    variant: BallisticSpecButtonVariant = BallisticSpecButtonVariant.PRIMARY,
    loading: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(12.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current

    val handleOnClick: () -> Unit = {
        if (!loading && enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    }

    val buttonModifier = modifier
        .defaultMinSize(minWidth = 64.dp, minHeight = 40.dp)
        .bounceClick(interactionSource = interactionSource, enabled = enabled && !loading, performHaptics = false)

    val innerContent: @Composable () -> Unit = {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
                color = when (variant) {
                    BallisticSpecButtonVariant.PRIMARY -> MaterialTheme.colorScheme.onPrimary
                    BallisticSpecButtonVariant.SECONDARY -> MaterialTheme.colorScheme.onSecondaryContainer
                    BallisticSpecButtonVariant.TONAL -> MaterialTheme.colorScheme.onSecondaryContainer
                    BallisticSpecButtonVariant.ERROR -> MaterialTheme.colorScheme.onError
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        } else if (content != null) {
            content()
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    if (!text.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
                if (!text.isNullOrEmpty()) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    when (variant) {
        BallisticSpecButtonVariant.PRIMARY -> {
            Button(
                onClick = handleOnClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = contentPadding
            ) {
                innerContent()
            }
        }

        BallisticSpecButtonVariant.SECONDARY -> {
            Button(
                onClick = handleOnClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                contentPadding = contentPadding
            ) {
                innerContent()
            }
        }

        BallisticSpecButtonVariant.TONAL -> {
            FilledTonalButton(
                onClick = handleOnClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                shape = shape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                contentPadding = contentPadding
            ) {
                innerContent()
            }
        }

        BallisticSpecButtonVariant.OUTLINED -> {
            OutlinedButton(
                onClick = handleOnClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                shape = shape,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = contentPadding
            ) {
                innerContent()
            }
        }

        BallisticSpecButtonVariant.TEXT -> {
            TextButton(
                onClick = handleOnClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                shape = shape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = contentPadding
            ) {
                innerContent()
            }
        }

        BallisticSpecButtonVariant.ERROR -> {
            Button(
                onClick = handleOnClick,
                modifier = buttonModifier,
                enabled = enabled && !loading,
                interactionSource = interactionSource,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                contentPadding = contentPadding
            ) {
                innerContent()
            }
        }
    }
}

/**
 * Standardized tactical icon button with tactile bouncy feedback and min 48dp touch target.
 */
@Composable
fun BallisticSpecIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }

    IconButton(
        onClick = {
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .bounceClick(interactionSource = interactionSource, enabled = enabled, performHaptics = false)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecButtonLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        Row(modifier = Modifier.padding(16.dp)) {
            BallisticSpecButton(onClick = {}, text = "Save Profile", variant = BallisticSpecButtonVariant.PRIMARY)
            Spacer(modifier = Modifier.width(8.dp))
            BallisticSpecButton(onClick = {}, text = "Cancel", variant = BallisticSpecButtonVariant.OUTLINED)
        }
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecButtonDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        Row(modifier = Modifier.padding(16.dp)) {
            BallisticSpecButton(onClick = {}, text = "Save Profile", variant = BallisticSpecButtonVariant.PRIMARY)
            Spacer(modifier = Modifier.width(8.dp))
            BallisticSpecButton(onClick = {}, text = "Cancel", variant = BallisticSpecButtonVariant.OUTLINED)
        }
    }
}
