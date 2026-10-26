package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.UnitConverterUtil
import java.util.Locale

@Composable
internal fun TacticalTurretDialsSection(
    result: ShotGroupResult,
    calibration: TargetCalibration,
    isElevationConfirmed: Boolean,
    isWindageConfirmed: Boolean,
    onToggleElevationConfirm: () -> Unit,
    onToggleWindageConfirm: () -> Unit
) {
    val isArIronSights = calibration.gunType == GunTypePreset.AR15 && calibration.isRiserAbsent

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- ELEVATION DIAL (LEFT) ---
        val elevClicks = elevationPrescriptionClicks(result, calibration)
        val elevDirection = when {
            elevClicks > 0 -> TurretDirection.UP
            elevClicks < 0 -> TurretDirection.DOWN
            else -> TurretDirection.NONE
        }
        val elevDirLabel = if (elevClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down)

        val elevTitle = if (isArIronSights) stringResource(R.string.turret_front_sight_title) else stringResource(R.string.turret_elevation_title)
        val elevSubtitle = if (isArIronSights) stringResource(R.string.turret_front_sight_subtitle) else stringResource(R.string.turret_elevation_subtitle)

        val (elevRotationalGuide, isElevClockwise) = if (isArIronSights) {
            if (elevClicks >= 0) {
                stringResource(R.string.turn_cw) to true
            } else {
                stringResource(R.string.turn_ccw) to false
            }
        } else {
            if (elevClicks >= 0) {
                stringResource(R.string.turn_ccw) to false
            } else {
                stringResource(R.string.turn_cw) to true
            }
        }

        val elevSubtension = if (calibration.unit == MeasurementUnit.INCHES) {
            "${String.format(Locale.US, "%+.2f MOA", result.elevationOffsetMOA)} (${String.format(Locale.US, "%.2f\"", kotlin.math.abs(result.meanPointOfImpactYInches))})"
        } else {
            "${String.format(Locale.US, "%+.2f MIL", UnitConverterUtil.moaToMil(result.elevationOffsetMOA))} (${String.format(Locale.US, "%.2f cm", kotlin.math.abs(result.meanPointOfImpactYInches * 2.54f))})"
        }

        TurretDialTile(
            title = elevTitle,
            subtitle = elevSubtitle,
            clicks = elevClicks,
            direction = elevDirection,
            directionLabel = elevDirLabel,
            rotationalGuide = elevRotationalGuide,
            subtensionText = elevSubtension,
            accentColor = MaterialTheme.colorScheme.primary,
            isConfirmed = isElevationConfirmed,
            isClockwise = isElevClockwise,
            onToggleConfirm = onToggleElevationConfirm,
            modifier = Modifier.weight(1f)
        )

        // --- WINDAGE DIAL (RIGHT) ---
        val windClicks = result.windageClicks
        val windDirection = when {
            windClicks > 0 -> TurretDirection.RIGHT
            windClicks < 0 -> TurretDirection.LEFT
            else -> TurretDirection.NONE
        }
        val windDirLabel = if (windClicks >= 0) stringResource(R.string.direction_right) else stringResource(R.string.direction_left)

        val windTitle = if (isArIronSights) stringResource(R.string.turret_rear_sight_title) else stringResource(R.string.turret_windage_title)
        val windSubtitle = if (isArIronSights) stringResource(R.string.turret_rear_sight_subtitle) else stringResource(R.string.turret_windage_subtitle)

        val (windRotationalGuide, isWindClockwise) = if (windClicks >= 0) {
            stringResource(R.string.turn_ccw) to false
        } else {
            stringResource(R.string.turn_cw) to true
        }

        val windSubtension = if (calibration.unit == MeasurementUnit.INCHES) {
            "${String.format(Locale.US, "%+.2f MOA", result.windageOffsetMOA)} (${String.format(Locale.US, "%.2f\"", kotlin.math.abs(result.meanPointOfImpactXInches))})"
        } else {
            "${String.format(Locale.US, "%+.2f MIL", UnitConverterUtil.moaToMil(result.windageOffsetMOA))} (${String.format(Locale.US, "%.2f cm", kotlin.math.abs(result.meanPointOfImpactXInches * 2.54f))})"
        }

        TurretDialTile(
            title = windTitle,
            subtitle = windSubtitle,
            clicks = windClicks,
            direction = windDirection,
            directionLabel = windDirLabel,
            rotationalGuide = windRotationalGuide,
            subtensionText = windSubtension,
            accentColor = MaterialTheme.colorScheme.secondary,
            isConfirmed = isWindageConfirmed,
            isClockwise = isWindClockwise,
            onToggleConfirm = onToggleWindageConfirm,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun DiagnosticMpiOffsetRow(
    result: ShotGroupResult,
    unit: MeasurementUnit
) {
    val mpiY = result.meanPointOfImpactYInches
    val mpiX = result.meanPointOfImpactXInches

    val yText = if (unit == MeasurementUnit.INCHES) {
        val absVal = String.format(Locale.US, "%.2f\"", kotlin.math.abs(mpiY))
        if (mpiY >= 0) stringResource(R.string.offset_high, absVal) else stringResource(R.string.offset_low, absVal)
    } else {
        val absVal = String.format(Locale.US, "%.2f cm", kotlin.math.abs(mpiY * 2.54f))
        if (mpiY >= 0) stringResource(R.string.offset_high, absVal) else stringResource(R.string.offset_low, absVal)
    }

    val xText = if (unit == MeasurementUnit.INCHES) {
        val absVal = String.format(Locale.US, "%.2f\"", kotlin.math.abs(mpiX))
        if (mpiX >= 0) stringResource(R.string.offset_right, absVal) else stringResource(R.string.offset_left, absVal)
    } else {
        val absVal = String.format(Locale.US, "%.2f cm", kotlin.math.abs(mpiX * 2.54f))
        if (mpiX >= 0) stringResource(R.string.offset_right, absVal) else stringResource(R.string.offset_left, absVal)
    }

    val yColor = if (mpiY >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    val xColor = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = Icons.Default.TrackChanges,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.label_mpi_offset),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = yColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = yText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.Bold,
                        color = yColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = xColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = xText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        ),
                        fontWeight = FontWeight.Bold,
                        color = xColor,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
