package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import kotlinx.collections.immutable.persistentListOf

/** Mode choices retain readable text in the compact HUD toolbar. */
@Composable
fun ModeSegmentedSelector(
    currentMode: ReticleDisplayMode,
    onSelectMode: (ReticleDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = persistentListOf(
        ReticleDisplayMode.RETICLE_VIEW,
        ReticleDisplayMode.LARGE_DIAL_VIEW,
        ReticleDisplayMode.RANGE_CARD_VIEW
    )
    BallisticSpecSegmentedControl(
        items = modes,
        selectedIndex = modes.indexOf(currentMode).coerceAtLeast(0),
        onItemSelected = { onSelectMode(modes[it]) },
        modifier = modifier,
        itemLabel = { mode ->
            stringResource(when (mode) {
                ReticleDisplayMode.RETICLE_VIEW -> R.string.sniper_mode_reticle
                ReticleDisplayMode.LARGE_DIAL_VIEW -> R.string.sniper_mode_turrets
                ReticleDisplayMode.RANGE_CARD_VIEW -> R.string.sniper_mode_table
            })
        }
    )
}
