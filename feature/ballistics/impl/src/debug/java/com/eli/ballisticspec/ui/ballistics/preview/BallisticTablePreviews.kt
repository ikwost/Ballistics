package com.eli.ballisticspec.ui.ballistics.preview

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.components.chart.BallisticTrajectoryChart
import com.eli.ballisticspec.ui.ballistics.BallisticTableScreen
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiState
import com.eli.ballisticspec.ui.ballistics.components.BallisticSummaryCard
import kotlinx.collections.immutable.persistentSetOf
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Analytic VACUUM illustration, not G1 solver/real-fire advice or a numerical benchmark.
 * 800m/s constant speed, g=9.80665m/s², sight 1.5in=3.81cm, zero 200m, 175gr.
 * y(cm)=-3.81+b*x-k*x²; k=100*g/(2*v²), b=3.81/200+k*200.
 * Energy=.5*(175*.00006479891)*800². Angles derive from the same y and x.
 * No solver, repository, DI, current time or asynchronous asset is executed.
 */
internal object BallisticTablePreviewFixtures {
    val params = BallisticTrajectoryParams(
        ammoPreset = AmmoTrajectoryPreset.WIN_308_M118LR, zeroDistance = 200f,
        muzzleVelocityMps = 800f, ballisticCoefficientG1 = 0.475f,
        sightHeightInches = 1.5f, riserHeightInches = 0f, bulletWeightGrains = 175f,
        unitSystem = MeasurementUnitSystem.METRIC, customDistances = listOf(175f)
    )
    private const val k = 100.0 * 9.80665 / (2.0 * 800.0 * 800.0)
    private const val b = 3.81 / 200.0 + k * 200.0
    private val near = (3.81 / (k * 200.0)).toFloat()
    private val apex = (b / (2 * k)).toFloat()
    private fun height(distance: Float) = (-3.81 + b * distance - k * distance * distance).toFloat()
    private fun point(distance: Float): TrajectoryPoint {
        val cm = height(distance)
        val rad = if (distance == 0f) 0f else atan2(-cm / 100f, distance)
        val moa = (rad * 180f / Math.PI.toFloat() * 60f)
        val mil = rad * 1000f
        return TrajectoryPoint(
            distance = distance, deviationCm = cm, deviationInches = cm / 2.54f,
            elevationMOA = moa, elevationMIL = mil,
            turretClicksQuarterMOA = (moa * 4f).roundToInt(), turretClicksTenthMIL = (mil * 10f).roundToInt(),
            remainingVelocityMps = 800f, remainingVelocityFps = 800f / 0.3048f,
            energyJoules = (0.5 * 175 * 0.00006479891 * 800 * 800).toFloat(),
            flightTimeMs = distance / 800f * 1000f,
            isZeroDistance = distance == 200f, isCustomDistance = distance == 175f
        )
    }
    val result = BallisticTrajectoryResult(
        params = params, points = (listOf(0f, 50f, 100f, 150f, 175f, 200f, 250f, 300f, 400f, 500f)).map(::point),
        denseCurvePoints = ((0..100).map { it * 5f } + listOf(near, apex)).distinct().sorted().map {
            val p = point(it)
            DenseTrajectoryPoint(p.distance, p.deviationCm, p.deviationInches, p.remainingVelocityMps,
                p.remainingVelocityFps, p.flightTimeMs, p.elevationMOA, p.elevationMIL)
        },
        nearZeroDistance = near, farZeroDistance = 200f, apexDistance = apex, apexHeightDeviation = height(apex)
    )
    val populated = BallisticTableUiState.Success(params, result, energyUnit = EnergyUnit.JOULES)
    val alternate = populated.copy(
        selectedCorrectionUnit = AngularCorrectionUnit.MIL,
        selectedColumns = persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION_ANGLE,
            BallisticColumn.TURRET_CLICKS, BallisticColumn.ENERGY, BallisticColumn.REMAINING_VELOCITY)
    )
}

@Composable
internal fun TablePreview(state: BallisticTableUiState, dark: Boolean = false) {
    BallisticPreviewEnvironment(darkTheme = dark) {
        BallisticTableScreen(uiState = state, snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {}, onAction = {}, onShareTable = {}, onShareCsv = {}, onNavigateToSniperMode = {})
    }
}

@Preview(name = "Table - loading", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun BallisticTableLoadingPreview() = TablePreview(BallisticTableUiState.Loading)

@Preview(name = "Table - error", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun BallisticTableErrorPreview() = TablePreview(BallisticTableUiState.Error(stringResource(R.string.err_failed_calculate_trajectory), BallisticTablePreviewFixtures.params))

@Preview(name = "Table - populated", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun BallisticTablePopulatedPreview() = TablePreview(BallisticTablePreviewFixtures.populated)

@Preview(name = "Table - custom distance complete", widthDp = 840, heightDp = 1800, locale = "en")
@Composable
private fun BallisticTableCustomDistancePreview() = TablePreview(BallisticTablePreviewFixtures.populated)

@Preview(name = "Table - alternate MIL columns", widthDp = 840, heightDp = 1800, locale = "en")
@Composable
private fun BallisticTableAlternateColumnsPreview() = TablePreview(BallisticTablePreviewFixtures.alternate)

@Preview(name = "Table - dense chart", widthDp = 840, heightDp = 520, locale = "en")
@Composable
private fun BallisticDenseChartPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        BallisticTrajectoryChart(result = BallisticTablePreviewFixtures.result)
    }
}

@Preview(name = "Table - zero and apex summary", widthDp = 840, heightDp = 180, locale = "en")
@Composable
private fun BallisticSummaryPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        BallisticSummaryCard(BallisticTablePreviewFixtures.populated)
    }
}

@BallisticThemePreviews
@Composable
private fun BallisticTableScreen_StateMatrix_Preview(
    @PreviewParameter(BallisticTableUiStateProvider::class) state: BallisticTableUiState
) {
    BallisticPreviewEnvironment {
        BallisticTableScreen(
            uiState = state,
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onAction = {},
            onShareTable = {},
            onShareCsv = {},
            onNavigateToSniperMode = {}
        )
    }
}
