package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSelectionListBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DrillPreset
import kotlinx.collections.immutable.toImmutableList
import java.util.Locale

@Composable
fun DrillPresetsDialog(
    currentPreset: DrillPreset,
    onSelectPreset: (DrillPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = remember { DrillPreset.entries.toImmutableList() }

    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.shot_timer_competitive_drills),
        items = presets,
        selectedItem = currentPreset,
        onItemSelected = {
            onSelectPreset(it)
            onDismiss()
        },
        itemLabel = { it.displayName },
        itemSupportingText = { preset ->
            val defaultPar = preset.defaultParMs
            val parInfo = if (defaultPar != null) {
                " • Par: ${String.format(Locale.US, "%.1fs", defaultPar / 1000.0)}" +
                        (preset.targetShots?.let { " ($it shots)" } ?: "")
            } else ""
            "${preset.description}$parInfo"
        },
        itemLeadingIcon = {
            Icon(
                imageVector = BallisticIcons.Analytics,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        },
        onDismiss = onDismiss
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun DrillPresetsDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        DrillPresetsDialog(
            currentPreset = DrillPreset.BILL_DRILL,
            onSelectPreset = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun DrillPresetsDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        DrillPresetsDialog(
            currentPreset = DrillPreset.EL_PRESIDENTE,
            onSelectPreset = {},
            onDismiss = {}
        )
    }
}

