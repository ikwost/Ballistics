package com.eli.testai.ui.target.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.ui.target.AnalysisMode
import com.eli.testai.ui.target.TargetAnalysisUiAction

/**
 * Contextual Instruction Banner Sub-Composable
 */
@Composable
fun ModeInstructionBanner(
    mode: AnalysisMode,
    calibration: TargetCalibration,
    activeGroup: ShotGroup?,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    val isCalibrated = mode == AnalysisMode.CALIBRATE_SCALE &&
            calibration.referenceP1 != null && calibration.referenceP2 != null
    val hasAimPoint = mode == AnalysisMode.SET_AIM_POINT &&
            (activeGroup?.aimPoint != null || calibration.aimPoint != null)

    if (isCalibrated) {
        val calLengthText = if (calibration.unit == MeasurementUnit.INCHES) {
            "${calibration.referenceLength} in"
        } else {
            "${calibration.referenceLength} cm"
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT)) },
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.calibrated_format, calLengthText),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.calibrated_format, calLengthText),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Button(
                    onClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT)) },
                    modifier = Modifier.height(32.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_continue),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.btn_continue),
                        modifier = Modifier.size(14.dp).padding(start = 4.dp)
                    )
                }
            }
        }
    } else if (hasAimPoint) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS)) },
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = stringResource(R.string.aim_point_set),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.aim_point_set),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Button(
                    onClick = { onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS)) },
                    modifier = Modifier.height(32.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_continue),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(R.string.btn_continue),
                        modifier = Modifier.size(14.dp).padding(start = 4.dp)
                    )
                }
            }
        }
    } else {
        val modeInstruction = when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> stringResource(R.string.instruction_calibrate)
            AnalysisMode.MARK_IMPACTS -> stringResource(R.string.instruction_mark_impacts)
            AnalysisMode.SET_AIM_POINT -> stringResource(R.string.instruction_set_aim_point)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = modeInstruction,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
