package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.core.model.WindSpeedUnit

/**
 * Dedicated Modal Bottom Sheet for full 360° tactical wind setup.
 * Houses the precision [WindRoseDial] needle drag, cardinal direction quick-presets,
 * azimuth reference locking, and mirage assistant shortcut.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WindSetupBottomSheet(
    windBracket: WindBracket,
    windSpeedUnit: WindSpeedUnit,
    windReferenceMode: WindReferenceMode,
    isWindDirectionLocked: Boolean,
    aerodynamicJumpMil: Float,
    onWindDirectionChanged: (Float) -> Unit,
    onWindSpeedChanged: (Float, Float) -> Unit,
    onToggleReferenceMode: () -> Unit,
    onToggleWindLock: (Boolean) -> Unit,
    onOpenMirageGuide: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.sniper_wind_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onDismiss()
                        onOpenMirageGuide()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.tools_mirage_title),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Cardinal Presets Row
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = windBracket.directionClockHour == 12f,
                    onClick = { onWindDirectionChanged(12f) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = { Text(stringResource(R.string.sniper_wind_headwind), style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = windBracket.directionClockHour == 3f,
                    onClick = { onWindDirectionChanged(3f) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = { Text(stringResource(R.string.sniper_wind_crosswind_right_to_left), style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = windBracket.directionClockHour == 6f,
                    onClick = { onWindDirectionChanged(6f) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = { Text(stringResource(R.string.sniper_wind_tailwind), style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = windBracket.directionClockHour == 9f,
                    onClick = { onWindDirectionChanged(9f) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = { Text(stringResource(R.string.sniper_wind_crosswind_left_to_right), style = MaterialTheme.typography.labelSmall) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive 360° Wind Rose Dial
            WindRoseDial(
                windBracket = windBracket,
                windSpeedUnit = windSpeedUnit,
                windReferenceMode = windReferenceMode,
                isWindDirectionLocked = isWindDirectionLocked,
                aerodynamicJumpMil = aerodynamicJumpMil,
                onToggleReferenceMode = onToggleReferenceMode,
                onToggleWindLock = onToggleWindLock,
                onWindDirectionChanged = onWindDirectionChanged,
                onWindSpeedChanged = onWindSpeedChanged,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
