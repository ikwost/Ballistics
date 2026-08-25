package com.eli.testai.core.designsystem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.testai.core.designsystem.ui.theme.AmberGold
import com.eli.testai.core.designsystem.ui.theme.NeonGreen
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme

/**
 * Visual semantic type for snackbar messages and toasts.
 */
enum class SnackbarVisualType {
    INFO,
    SUCCESS,
    WARNING,
    ERROR
}

/**
 * Custom Material 3 SnackbarVisuals implementation carrying tactical semantic types.
 */
class BallisticSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = true,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
    val visualType: SnackbarVisualType = SnackbarVisualType.INFO
) : SnackbarVisuals

/**
 * Tactical Material 3 SnackbarHost rendering high-contrast BallisticSpecSnackbar.
 */
@Composable
fun BallisticSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
    ) { snackbarData ->
        val customVisuals = snackbarData.visuals as? BallisticSnackbarVisuals
        val visualType = customVisuals?.visualType ?: SnackbarVisualType.INFO

        BallisticSpecSnackbar(
            message = snackbarData.visuals.message,
            visualType = visualType,
            actionText = snackbarData.visuals.actionLabel,
            onActionClick = if (snackbarData.visuals.actionLabel != null) {
                { snackbarData.performAction() }
            } else {
                null
            },
            onDismissClick = { snackbarData.dismiss() }
        )
    }
}

/**
 * High-contrast tactical notification banner for toasts and inline alert notifications.
 */
@Composable
fun BallisticSpecSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    visualType: SnackbarVisualType = SnackbarVisualType.INFO,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val (icon, iconTint, borderColor) = when (visualType) {
        SnackbarVisualType.INFO -> Triple(
            Icons.Default.Info,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        )
        SnackbarVisualType.SUCCESS -> Triple(
            Icons.Default.CheckCircle,
            NeonGreen,
            NeonGreen.copy(alpha = 0.6f)
        )
        SnackbarVisualType.WARNING -> Triple(
            Icons.Default.Warning,
            AmberGold,
            AmberGold.copy(alpha = 0.6f)
        )
        SnackbarVisualType.ERROR -> Triple(
            Icons.Default.Error,
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
        )
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = visualType.name,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )

            if (actionText != null && onActionClick != null) {
                Spacer(modifier = Modifier.width(8.dp))
                BallisticSpecButton(
                    onClick = onActionClick,
                    text = actionText,
                    variant = BallisticSpecButtonVariant.TEXT
                )
            }

            if (onDismissClick != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = onDismissClick) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss notification",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(name = "Light Mode - Success", showBackground = true)
@Composable
private fun BallisticSpecSnackbarLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticSpecSnackbar(
            message = "Profile saved successfully to favorites.",
            visualType = SnackbarVisualType.SUCCESS,
            actionText = "VIEW",
            onActionClick = {},
            onDismissClick = {}
        )
    }
}

@Preview(name = "Dark Mode - Warning", showBackground = true)
@Composable
private fun BallisticSpecSnackbarDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticSpecSnackbar(
            message = "Please calibrate scale first by tapping 2 points.",
            visualType = SnackbarVisualType.WARNING,
            onDismissClick = {}
        )
    }
}

@Preview(name = "Dark Mode - Error", showBackground = true)
@Composable
private fun BallisticSpecSnackbarErrorPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticSpecSnackbar(
            message = "Invalid custom distance. Please enter between 1 and 2000.",
            visualType = SnackbarVisualType.ERROR,
            onDismissClick = {}
        )
    }
}
