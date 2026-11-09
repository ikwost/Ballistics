package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import com.eli.ballisticspec.core.designsystem.ui.theme.DialogShape
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

/**
 * Universal tactical modal popup dialog wrapper with Telegram-style elastic scale-pop entrance.
 */
@Composable
fun BallisticSpecDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    message: String? = null,
    confirmText: String = "OK",
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit,
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    shape: Shape = DialogShape,
    content: (@Composable () -> Unit)? = null
) {
    BallisticSpecDialogWindow(
        onDismissRequest = onDismissRequest, title = title, modifier = modifier,
        icon = icon, message = message, confirmText = confirmText,
        confirmEnabled = confirmEnabled, onConfirm = onConfirm,
        dismissText = dismissText, onDismiss = onDismiss, shape = shape,
        adaptiveActions = false, scrollState = null, content = content
    )
}

/** Shares window/animation ownership without changing the legacy dialog's defaults. */
@Composable
internal fun BallisticSpecDialogWindow(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier,
    icon: ImageVector?,
    message: String?,
    confirmText: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    dismissText: String?,
    onDismiss: (() -> Unit)?,
    shape: Shape,
    adaptiveActions: Boolean,
    scrollState: ScrollState?,
    content: (@Composable () -> Unit)?
) {
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        isVisible = true
    }

    Dialog(onDismissRequest = onDismissRequest) {
        AnimatedVisibility(
            visible = isVisible,
            enter = scaleIn(
                initialScale = 0.82f,
                animationSpec = BallisticMotion.telegramBouncySpring()
            ) + fadeIn(
                animationSpec = BallisticMotion.fastEffectsSpring()
            ),
            exit = scaleOut(
                targetScale = 0.82f,
                animationSpec = BallisticMotion.fastSpatialSpring()
            ) + fadeOut(
                animationSpec = BallisticMotion.fastEffectsSpring()
            )
        ) {
            BallisticSpecDialogContent(
                title = title,
                modifier = modifier,
                icon = icon,
                message = message,
                confirmText = confirmText,
                confirmEnabled = confirmEnabled,
                onConfirm = onConfirm,
                dismissText = dismissText,
                onDismiss = onDismiss,
                shape = shape,
                content = content,
                adaptiveActions = adaptiveActions,
                scrollState = scrollState
            )
        }
    }
}

/** Shared visual shell; optional scrolling is owned only by the new input-dialog caller. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BallisticSpecDialogContent(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    message: String? = null,
    confirmText: String = "",
    confirmEnabled: Boolean = true,
    onConfirm: () -> Unit = {},
    dismissText: String? = null,
    onDismiss: (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    adaptiveActions: Boolean = false,
    scrollState: ScrollState? = null,
    content: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (scrollState != null) Modifier.verticalScroll(scrollState) else Modifier)
                .padding(20.dp)
        ) {
            // Header Row
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!message.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (content != null) {
                Spacer(modifier = Modifier.height(14.dp))
                content()
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Both layouts retain the same action order, variants and callback ownership.
            val actions: @Composable () -> Unit = {
                if (dismissText != null && onDismiss != null) {
                    BallisticSpecButton(
                        onClick = onDismiss,
                        text = dismissText,
                        variant = BallisticSpecButtonVariant.OUTLINED
                    )
                    if (!adaptiveActions) Spacer(modifier = Modifier.width(8.dp))
                }
                BallisticSpecButton(
                    onClick = onConfirm,
                    text = confirmText,
                    enabled = confirmEnabled,
                    variant = BallisticSpecButtonVariant.PRIMARY
                )
            }
            if (adaptiveActions) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) { actions() }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) { actions() }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticSpecDialog(
            onDismissRequest = {},
            title = "Custom Value",
            message = "Enter custom distance value in meters",
            onConfirm = {},
            dismissText = "Cancel"
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticSpecDialog(
            onDismissRequest = {},
            title = "Custom Value",
            message = "Enter custom distance value in meters",
            onConfirm = {},
            dismissText = "Cancel"
        )
    }
}
