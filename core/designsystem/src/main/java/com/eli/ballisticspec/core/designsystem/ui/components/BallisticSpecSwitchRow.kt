package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment

@Composable
fun BallisticSpecSwitchRow(
    label: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Switch
            )
            .padding(vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@BallisticThemePreviews
@Composable
private fun BallisticSpecSwitchRow_Toggle_Preview() {
    BallisticPreviewEnvironment(darkTheme = false, fullScreen = false) {
        Column(modifier = Modifier.padding(16.dp)) {
            BallisticSpecSwitchRow(
                label = "AMOLED Dark Mode",
                description = "Force true pitch black backgrounds for tactical night vision",
                checked = true,
                onCheckedChange = {}
            )
            Spacer(modifier = Modifier.height(8.dp))
            BallisticSpecSwitchRow(
                label = "Transonic Warning",
                description = "Alert when projectile decays below Mach 1.2",
                checked = false,
                onCheckedChange = {}
            )
        }
    }
}
