package com.eli.ballisticspec.core.ui.preview

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.DenseTrajectoryPoint
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.ui.components.chart.BallisticTrajectoryChart
import com.eli.ballisticspec.core.ui.components.grid.BallisticDataGrid
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.atan2
import kotlin.math.roundToInt

internal object CoreUiPreviewFixtures {
    val params = BallisticTrajectoryParams(
        ammoPreset = AmmoTrajectoryPreset.WIN_308_M118LR,
        zeroDistance = 200f,
        muzzleVelocityMps = 800f,
        ballisticCoefficientG1 = 0.475f,
        sightHeightInches = 1.5f,
        riserHeightInches = 0f,
        bulletWeightGrains = 175f,
        unitSystem = MeasurementUnitSystem.METRIC,
        customDistances = listOf(175f)
    )

    private const val k = 100.0 * 9.80665 / (2.0 * 800.0 * 800.0)
    private const val b = 3.81 / 200.0 + k * 200.0
    private val near = (3.81 / (k * 200.0)).toFloat()
    private val apex = (b / (2 * k)).toFloat()

    private fun height(distance: Float) = (-3.81 + b * distance - k * distance * distance).toFloat()

    fun point(distance: Float): TrajectoryPoint {
        val cm = height(distance)
        val rad = if (distance == 0f) 0f else atan2(-cm / 100f, distance)
        val moa = (rad * 180f / Math.PI.toFloat() * 60f)
        val mil = rad * 1000f
        return TrajectoryPoint(
            distance = distance,
            deviationCm = cm,
            deviationInches = cm / 2.54f,
            elevationMOA = moa,
            elevationMIL = mil,
            turretClicksQuarterMOA = (moa * 4f).roundToInt(),
            turretClicksTenthMIL = (mil * 10f).roundToInt(),
            remainingVelocityMps = 800f,
            remainingVelocityFps = 800f / 0.3048f,
            energyJoules = (0.5 * 175 * 0.00006479891 * 800 * 800).toFloat(),
            flightTimeMs = distance / 800f * 1000f,
            isZeroDistance = distance == 200f,
            isCustomDistance = distance == 175f
        )
    }

    val samplePoints = listOf(0f, 50f, 100f, 150f, 175f, 200f, 250f, 300f, 400f, 500f).map(::point).toImmutableList()

    val sampleTrajectoryResult = BallisticTrajectoryResult(
        params = params,
        points = samplePoints,
        denseCurvePoints = ((0..100).map { it * 5f } + listOf(near, apex)).distinct().sorted().map {
            val p = point(it)
            DenseTrajectoryPoint(
                distance = p.distance,
                deviationCm = p.deviationCm,
                deviationInches = p.deviationInches,
                remainingVelocityMps = p.remainingVelocityMps,
                remainingVelocityFps = p.remainingVelocityFps,
                flightTimeMs = p.flightTimeMs,
                elevationMOA = p.elevationMOA,
                elevationMIL = p.elevationMIL
            )
        },
        nearZeroDistance = near,
        farZeroDistance = 200f,
        apexDistance = apex,
        apexHeightDeviation = height(apex)
    )

    val defaultColumns = persistentSetOf(
        BallisticColumn.DISTANCE,
        BallisticColumn.DROP_OFFSET,
        BallisticColumn.ELEVATION_ANGLE,
        BallisticColumn.TURRET_CLICKS,
        BallisticColumn.REMAINING_VELOCITY
    )
}

@BallisticThemePreviews
@Composable
fun BallisticTrajectoryChart_Nominal_Preview() {
    BallisticPreviewEnvironment {
        BallisticTrajectoryChart(
            result = CoreUiPreviewFixtures.sampleTrajectoryResult,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@BallisticThemePreviews
@Composable
fun BallisticDataGrid_Nominal_Preview() {
    BallisticPreviewEnvironment {
        BallisticDataGrid(
            points = CoreUiPreviewFixtures.samplePoints,
            selectedColumns = CoreUiPreviewFixtures.defaultColumns,
            unitSystem = MeasurementUnitSystem.METRIC,
            selectedCorrectionUnit = AngularCorrectionUnit.MOA,
            onCorrectionUnitChanged = {},
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            energyUnit = EnergyUnit.FOOT_POUNDS
        )
    }
}
