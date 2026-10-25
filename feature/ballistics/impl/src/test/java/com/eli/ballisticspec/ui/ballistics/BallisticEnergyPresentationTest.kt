package com.eli.ballisticspec.ui.ballistics

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.components.grid.BallisticDataGrid
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BallisticEnergyPresentationTest {
    @get:Rule val compose = createComposeRule()
    private val point = TrajectoryPoint(100f, 0f, 0f, 0f, 0f, 0, 0, 700f, 2296f, 1000.75f, 140f)

    private fun matrix(initial: MeasurementUnitSystem, initialEnergy: EnergyUnit) {
        val distance = mutableStateOf(initial)
        val energy = mutableStateOf(initialEnergy)
        compose.setContent {
            BallisticDataGrid(persistentListOf(point), persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ENERGY),
                distance.value, AngularCorrectionUnit.MOA, {}, energyUnit = energy.value)
        }
        val pairs = listOf(initial to initialEnergy) + MeasurementUnitSystem.entries.flatMap { d -> EnergyUnit.entries.map { d to it } }
        for ((d, e) in pairs) {
            compose.runOnIdle { distance.value = d; energy.value = e }
            compose.onNodeWithText("ENERGY (${e.symbol})").assertExists()
            compose.onNodeWithText(if (e == EnergyUnit.JOULES) "1001 J" else "738 ${e.symbol}").assertExists()
        }
    }
    @Test fun metricFootPoundsAndReactiveMatrix() = matrix(MeasurementUnitSystem.METRIC, EnergyUnit.FOOT_POUNDS)
    @Test fun imperialJoulesAndReactiveMatrix() = matrix(MeasurementUnitSystem.IMPERIAL, EnergyUnit.JOULES)

    @Test fun screenForwardsReactiveEnergyToGridWithoutReplacingTrajectory() {
        val params = BallisticTrajectoryParams(unitSystem = MeasurementUnitSystem.METRIC)
        val result = BallisticTrajectoryResult(params, listOf(point), nearZeroDistance = null,
            farZeroDistance = 100f, apexDistance = 50f, apexHeightDeviation = 1f)
        val state = mutableStateOf(BallisticTableUiState.Success(params, result,
            energyUnit = EnergyUnit.FOOT_POUNDS, selectedColumns = persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ENERGY)))
        compose.setContent {
            BallisticTableScreen(state.value, androidx.compose.material3.SnackbarHostState(), {}, {}, {})
        }
        for (energy in listOf(EnergyUnit.FOOT_POUNDS, EnergyUnit.JOULES, EnergyUnit.FOOT_POUNDS)) {
            compose.runOnIdle { state.value = state.value.copy(energyUnit = energy) }
            compose.onNodeWithText("ENERGY (${energy.symbol})").assertExists()
            compose.onNodeWithText(if (energy == EnergyUnit.JOULES) "1001 J" else "738 ${energy.symbol}").assertExists()
            compose.runOnIdle { org.junit.Assert.assertSame(result, state.value.result) }
        }
    }
}
