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
import com.eli.ballisticspec.core.model.StartDelayMode
import kotlinx.collections.immutable.toImmutableList

@Composable
fun DelayModeDialog(
    currentMode: StartDelayMode,
    onSelectMode: (StartDelayMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = remember { StartDelayMode.entries.toImmutableList() }
    val labelRandom = stringResource(R.string.shot_timer_delay_random)
    val labelRandom14s = stringResource(R.string.shot_timer_delay_random_1_4s)
    val labelFixed2s = stringResource(R.string.shot_timer_delay_2s)
    val labelFixed3s = stringResource(R.string.shot_timer_delay_3s)
    val labelInstant = stringResource(R.string.shot_timer_delay_instant)

    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.shot_timer_start_delay_title),
        items = modes,
        selectedItem = currentMode,
        onItemSelected = {
            onSelectMode(it)
            onDismiss()
        },
        itemLabel = { mode ->
            when (mode) {
                StartDelayMode.RANDOM_1_3S -> labelRandom
                StartDelayMode.RANDOM_1_4S -> labelRandom14s
                StartDelayMode.FIXED_2S -> labelFixed2s
                StartDelayMode.FIXED_3S -> labelFixed3s
                StartDelayMode.INSTANT_0S -> labelInstant
            }
        },
        itemLeadingIcon = {
            Icon(
                imageVector = BallisticIcons.Tune,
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
private fun DelayModeDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        DelayModeDialog(
            currentMode = StartDelayMode.RANDOM_1_3S,
            onSelectMode = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun DelayModeDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        DelayModeDialog(
            currentMode = StartDelayMode.FIXED_2S,
            onSelectMode = {},
            onDismiss = {}
        )
    }
}

