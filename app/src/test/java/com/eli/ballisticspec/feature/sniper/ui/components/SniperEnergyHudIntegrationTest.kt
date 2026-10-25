package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperEnergyHudIntegrationTest {
    @get:Rule val compose = createComposeRule()
    private fun hud(metric: Boolean, portrait: Boolean = true) {
        val solution = mockk<SniperFiringSolution>(relaxed = true)
        every { solution.kineticEnergyJoules } returns 1000.75f
        every { solution.kineticEnergyFtLbs } returns 738.1152f
        val state = mutableStateOf(SniperUiState(isMetric = metric, solution = solution))
        var density = Float.NaN
        compose.setContent {
            val d = LocalDensity.current.density
            SideEffect { density = d }
            MaterialTheme { SniperHudScreen(state.value, {}, {}) }
        }
        val bounds = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue(density.isFinite() && density > 0f)
        assertEquals("actual HUD layout", portrait, bounds.width / density <= 600f)
        for (energy in listOf(EnergyUnit.JOULES, EnergyUnit.FOOT_POUNDS, EnergyUnit.JOULES)) {
            compose.runOnIdle { state.value = state.value.copy(energyUnit = energy) }
            compose.onNodeWithText(if (energy == EnergyUnit.JOULES) "ENG: 1000 J" else "ENG: 738 ${energy.symbol}").assertExists()
            compose.runOnIdle { assertSame(solution, state.value.solution); assertEquals(metric, state.value.isMetric) }
        }
    }
    @Test fun portraitMetric() = hud(true)
    @Test fun portraitImperial() = hud(false)
    @Test @Config(sdk = [34], qualifiers = "w1400dp-h900dp") fun landscapeMetric() = hud(true, false)
    @Test @Config(sdk = [34], qualifiers = "w1400dp-h900dp") fun landscapeImperial() = hud(false, false)
}
