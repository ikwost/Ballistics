package com.eli.testai.core.designsystem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme

/**
 * High-contrast tactical notification banner for toasts and inline alert notifications.
 */
@Composable
fun BallisticSpecSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecSnackbarLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticSpecSnackbar(
            message = "Profile saved successfully to favorites.",
            actionText = "VIEW",
            onActionClick = {},
            onDismissClick = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecSnackbarDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticSpecSnackbar(
            message = "Profile saved successfully to favorites.",
            actionText = "VIEW",
            onActionClick = {},
            onDismissClick = {}
        )
    }
}
