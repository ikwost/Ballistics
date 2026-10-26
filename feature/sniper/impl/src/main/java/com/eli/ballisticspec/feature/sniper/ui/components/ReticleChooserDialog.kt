package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.ui.mapper.displayNameRes

/**
 * Dialog for choosing between available scope reticles.
 */
@Composable
fun ReticleChooserDialog(
    reticles: List<ReticleDefinition>,
    selectedReticleId: String?,
    onSelectReticle: (String) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.reticle_chooser_title),
        icon = BallisticIcons.Target,
        confirmText = stringResource(R.string.btn_done),
        onConfirm = onDismissRequest,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            reticles.forEach { reticle ->
                val isSelected = selectedReticleId == reticle.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectReticle(reticle.id)
                            onDismissRequest()
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = {
                            onSelectReticle(reticle.id)
                            onDismissRequest()
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(reticle.type.displayNameRes),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.reticle_elements_format, reticle.unit, reticle.elements.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
