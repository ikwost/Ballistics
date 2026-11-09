package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick

enum class BallisticSpecFabSize { SMALL, REGULAR, LARGE }

/** Native Material activation/ripple, one shared press source and one activation haptic. */
@Composable
fun BallisticSpecFab(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: BallisticSpecFabSize = BallisticSpecFabSize.REGULAR,
    enabled: Boolean = true,
    loading: Boolean = false,
    performHaptics: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    shape: Shape? = null
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val active = enabled && !loading
    val diameter = when (size) {
        BallisticSpecFabSize.SMALL -> 48.dp
        BallisticSpecFabSize.REGULAR -> 56.dp
        BallisticSpecFabSize.LARGE -> 96.dp
    }
    val resolvedShape = shape ?: when (size) {
        BallisticSpecFabSize.SMALL -> FloatingActionButtonDefaults.smallShape
        BallisticSpecFabSize.REGULAR -> FloatingActionButtonDefaults.shape
        BallisticSpecFabSize.LARGE -> FloatingActionButtonDefaults.largeShape
    }
    val sizedModifier = modifier.size(diameter)
    if (!active) {
        Surface(
            modifier = sizedModifier.clearAndSetSemantics {
                role = Role.Button
                this.contentDescription = contentDescription
                disabled()
                if (loading) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
            shape = resolvedShape,
            color = if (containerColor == Color.Unspecified) MaterialTheme.colorScheme.surfaceContainerHighest else containerColor,
            contentColor = when {
                contentColor != Color.Unspecified -> contentColor
                containerColor != Color.Unspecified -> contentColorFor(containerColor)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (loading) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp,
                    color = when {
                        contentColor != Color.Unspecified -> contentColor
                        containerColor != Color.Unspecified -> contentColorFor(containerColor)
                        else -> MaterialTheme.colorScheme.primary
                    })
                else Icon(imageVector = icon, contentDescription = null,
                    modifier = Modifier.size(if (size == BallisticSpecFabSize.LARGE) 36.dp else 24.dp))
            }
        }
        return
    }
    val activation = {
        if (enabled && !loading) {
            if (performHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    }
    val animatedModifier = sizedModifier
        .bounceClick(interactionSource = source, performHaptics = false)
    val content: @Composable () -> Unit = {
        Icon(imageVector = icon, contentDescription = contentDescription,
            modifier = Modifier.size(if (size == BallisticSpecFabSize.LARGE) 36.dp else 24.dp))
    }
    val activeContainer = if (containerColor == Color.Unspecified) FloatingActionButtonDefaults.containerColor else containerColor
    val activeContent = if (contentColor == Color.Unspecified) contentColorFor(activeContainer) else contentColor
    when (size) {
        BallisticSpecFabSize.SMALL -> SmallFloatingActionButton(
            onClick = activation, modifier = animatedModifier, interactionSource = source,
            shape = resolvedShape, containerColor = activeContainer, contentColor = activeContent, content = content
        )
        BallisticSpecFabSize.REGULAR -> FloatingActionButton(
            onClick = activation, modifier = animatedModifier, interactionSource = source,
            shape = resolvedShape, containerColor = activeContainer, contentColor = activeContent, content = content
        )
        BallisticSpecFabSize.LARGE -> LargeFloatingActionButton(
            onClick = activation, modifier = animatedModifier, interactionSource = source,
            shape = resolvedShape, containerColor = activeContainer, contentColor = activeContent, content = content
        )
    }
}

/** Text FAB with the same activation policy; the caller owns the localized label. */
@Composable
fun BallisticSpecExtendedFab(
    onClick: () -> Unit,
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    performHaptics: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    shape: Shape = FloatingActionButtonDefaults.extendedFabShape,
    expanded: Boolean = true
) {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val active = enabled && !loading
    val inactiveContainer = if (containerColor == Color.Unspecified) MaterialTheme.colorScheme.surfaceContainerHighest else containerColor
    val inactiveContent = when {
        contentColor != Color.Unspecified -> contentColor
        containerColor != Color.Unspecified -> contentColorFor(containerColor)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    val indicatorColor = when {
        contentColor != Color.Unspecified -> contentColor
        containerColor != Color.Unspecified -> contentColorFor(containerColor)
        else -> MaterialTheme.colorScheme.primary
    }
    val fabIcon: @Composable () -> Unit = {
        if (loading) CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp,
            color = indicatorColor)
        else Icon(imageVector = icon, contentDescription = text, modifier = Modifier.size(24.dp))
    }
    if (!active) {
        Surface(
            modifier = modifier.sizeIn(minWidth = if (expanded) 80.dp else 56.dp, minHeight = 56.dp).clearAndSetSemantics {
                role = Role.Button
                contentDescription = text
                disabled()
                if (loading) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
            shape = shape,
            color = inactiveContainer,
            contentColor = inactiveContent
        ) {
            // Match the installed icon/text overload's expanded and collapsed content geometry.
            Row(
                modifier = Modifier.padding(start = if (expanded) 16.dp else 0.dp,
                    end = if (expanded) 20.dp else 0.dp),
                horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                fabIcon()
                if (expanded) {
                    Spacer(Modifier.width(12.dp))
                    Text(text = text, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    } else {
        ExtendedFloatingActionButton(
            onClick = {
                if (enabled && !loading) {
                    if (performHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            },
            modifier = modifier.bounceClick(interactionSource = source, performHaptics = false),
            interactionSource = source,
            text = { Text(text = text, style = MaterialTheme.typography.labelLarge) },
            icon = fabIcon,
            expanded = expanded,
            shape = shape,
            containerColor = if (containerColor == Color.Unspecified) FloatingActionButtonDefaults.containerColor else containerColor,
            contentColor = if (contentColor == Color.Unspecified) contentColorFor(
                if (containerColor == Color.Unspecified) FloatingActionButtonDefaults.containerColor else containerColor
            ) else contentColor
        )
    }
}
