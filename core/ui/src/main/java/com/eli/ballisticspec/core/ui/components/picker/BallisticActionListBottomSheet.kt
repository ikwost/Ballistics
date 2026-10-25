package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

data class BallisticActionListItem(
    val id: String,
    val title: String,
    val icon: ImageVector? = null,
    val isDestructive: Boolean = false
)

/**
 * List-based action sheet composable using BallisticSpecBottomSheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticActionListBottomSheet(
    title: String,
    actions: List<BallisticActionListItem>,
    onActionSelected: (BallisticActionListItem) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = title
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            actions.forEach { action ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onActionSelected(action)
                            onDismiss()
                        }
                        .padding(vertical = 14.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (action.icon != null) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = if (action.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                    }

                    Text(
                        text = action.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (action.isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticActionListBottomSheetLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticActionListBottomSheet(
            title = "Profile Actions",
            actions = listOf(
                BallisticActionListItem("1", "Set as Active Profile"),
                BallisticActionListItem("2", "Edit Profile"),
                BallisticActionListItem("3", "Delete Profile", isDestructive = true)
            ),
            onActionSelected = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticActionListBottomSheetDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticActionListBottomSheet(
            title = "Profile Actions",
            actions = listOf(
                BallisticActionListItem("1", "Set as Active Profile"),
                BallisticActionListItem("2", "Edit Profile"),
                BallisticActionListItem("3", "Delete Profile", isDestructive = true)
            ),
            onActionSelected = {},
            onDismiss = {}
        )
    }
}

