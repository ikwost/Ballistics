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
import com.eli.ballisticspec.core.model.RangeEnvironment
import kotlinx.collections.immutable.toImmutableList

@Composable
fun RangeEnvDialog(
    currentEnv: RangeEnvironment,
    onSelectEnv: (RangeEnvironment) -> Unit,
    onDismiss: () -> Unit
) {
    val envs = remember { RangeEnvironment.entries.toImmutableList() }
    val labelOutdoor = stringResource(R.string.shot_timer_env_outdoor)
    val labelIndoor = stringResource(R.string.shot_timer_env_indoor)
    val labelSuppressed = stringResource(R.string.shot_timer_env_suppressed)

    BallisticSpecSelectionListBottomSheet(
        title = stringResource(R.string.shot_timer_range_env_title),
        items = envs,
        selectedItem = currentEnv,
        onItemSelected = {
            onSelectEnv(it)
            onDismiss()
        },
        itemLabel = { env ->
            when (env) {
                RangeEnvironment.OUTDOOR_FAST -> labelOutdoor
                RangeEnvironment.INDOOR_REVERB -> labelIndoor
                RangeEnvironment.SUPPRESSED_22LR -> labelSuppressed
            }
        },
        itemLeadingIcon = {
            Icon(
                imageVector = BallisticIcons.Shield,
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
private fun RangeEnvDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        RangeEnvDialog(
            currentEnv = RangeEnvironment.OUTDOOR_FAST,
            onSelectEnv = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun RangeEnvDialogDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        RangeEnvDialog(
            currentEnv = RangeEnvironment.INDOOR_REVERB,
            onSelectEnv = {},
            onDismiss = {}
        )
    }
}

