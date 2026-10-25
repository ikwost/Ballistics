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
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.collections.immutable.toImmutableList

@Composable
fun OperatingModeDialog(
    currentMode: TimerOperatingMode,
    onSelectMode: (TimerOperatingMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = remember { TimerOperatingMode.entries.toImmutableList() }
    val labelLive = stringResource(R.string.shot_timer_mode_live)
    val labelDry = stringResource(R.string.shot_timer_mode_dry)

    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.shot_timer_operating_mode_title),
        items = modes,
        selectedItem = currentMode,
        onItemSelected = {
            onSelectMode(it)
            onDismiss()
        },
        itemLabel = { mode ->
            when (mode) {
                TimerOperatingMode.LIVE_FIRE -> labelLive
                TimerOperatingMode.DRY_FIRE -> labelDry
            }
        },
        itemLeadingIcon = {
            Icon(
                imageVector = BallisticIcons.Adjust,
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
private fun OperatingModeDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        OperatingModeDialog(
            currentMode = TimerOperatingMode.LIVE_FIRE,
            onSelectMode = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun OperatingModeDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        OperatingModeDialog(
            currentMode = TimerOperatingMode.DRY_FIRE,
            onSelectMode = {},
            onDismiss = {}
        )
    }
}

