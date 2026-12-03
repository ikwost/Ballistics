package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.eli.ballisticspec.core.model.*
import io.mockk.every
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SniperEnergyPresentationTest {
    @get:Rule val compose = createComposeRule()
    private fun matrix(compact: Boolean, metric: Boolean, initial: EnergyUnit) {
        val distance = mutableStateOf(metric)
        val energy = mutableStateOf(initial)
        val solution = mockk<SniperFiringSolution>(relaxed = true)
        every { solution.kineticEnergyJoules } returns 1000.75f
        every { solution.kineticEnergyFtLbs } returns 738.1152f
        compose.setContent { SniperElevationWindCard(solution, distance.value, isCompact = compact, energyUnit = energy.value) }
        val pairs = listOf(metric to initial) + listOf(false, true).flatMap { d -> EnergyUnit.entries.map { d to it } }
        for ((d, e) in pairs) {
            compose.runOnIdle { distance.value = d; energy.value = e }
            compose.onNodeWithText(if (e == EnergyUnit.JOULES) "ENG: 1000 J" else "ENG: 738 ${e.symbol}").assertExists()
        }
    }
    @Test fun compactMetricFootPounds() = matrix(true, true, EnergyUnit.FOOT_POUNDS)
    @Test fun compactImperialJoules() = matrix(true, false, EnergyUnit.JOULES)
    @Test fun expandedMetricFootPounds() = matrix(false, true, EnergyUnit.FOOT_POUNDS)
    @Test fun expandedImperialJoules() = matrix(false, false, EnergyUnit.JOULES)
}
