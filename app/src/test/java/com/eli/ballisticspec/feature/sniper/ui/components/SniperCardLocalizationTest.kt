package com.eli.ballisticspec.feature.sniper.ui.components

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

internal fun hudSolution() = SniperFiringSolution(
    elevationMil = -2.3f, elevationMoa = -7.9f, dialClicksElevation = -23,
    linearDropCm = -123.4f, linearDropInches = -48.6f,
    windageMilAvg = 1.2f, windageMoaAvg = 4.1f, dialClicksWindageAvg = 12,
    windageMilGust = 1.8f, windageMoaGust = 6.2f, dialClicksWindageGust = -18,
    flightTimeSeconds = .678f, remainingVelocityMps = 567.9f, remainingVelocityFps = 1863.8f,
    remainingVelocityMach = 1.67f, kineticEnergyJoules = 1000.75f, kineticEnergyFtLbs = 738.1152f,
    transonicState = TransonicState.SUPERSONIC,
    dialDirectionElevation = VerticalDirection.UP, dialDirectionWindage = HorizontalDirection.RIGHT,
    spinDriftMil = .12f, coriolisHorizontalMil = -.23f, movingTargetLeadMil = .4f,
    maxOrdinateMeters = .456f, maxOrdinateInches = 17.95f,
    dangerSpaceMeters = 12.3f, dangerSpaceYards = 13.5f)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w600dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperCardLocalizationTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun text(key: Int, vararg args: Any) = String.format(Locale.US, context.getString(key), *args)
    private fun visible(value: String) { rule.onNodeWithText(value).assertExists() }

    private fun directions(compact: Boolean) {
        val state = mutableStateOf(hudSolution())
        rule.setContent { MaterialTheme { SniperElevationWindCard(state.value, true, isCompact = compact) } }
        visible(text(R.string.turret_elevation_title))
        visible(text(R.string.sniper_dial_clicks_format, text(R.string.direction_up), 23))
        visible(text(R.string.sniper_dial_clicks_format, text(R.string.sniper_direction_right_short), 12))
        // Hold signs remain angular signs, independent of the two dial direction fields.
        visible("${text(R.string.sniper_direction_down_short)} 2.3")
        visible("${text(R.string.sniper_direction_left_short)} 1.2-1.8")
        rule.runOnIdle { state.value = state.value.copy(
            elevationMil = 2.3f, windageMilAvg = -1.2f, windageMilGust = -1.8f,
            dialDirectionElevation = VerticalDirection.DOWN, dialDirectionWindage = HorizontalDirection.LEFT,
            dialClicksElevation = 23, dialClicksWindageAvg = -12) }
        visible(text(R.string.sniper_dial_clicks_format, text(R.string.direction_down), 23))
        visible(text(R.string.sniper_dial_clicks_format, text(R.string.sniper_direction_left_short), 12))
        visible("${text(R.string.sniper_direction_up_short)} 2.3")
        visible("${text(R.string.sniper_direction_right_short)} 1.2-1.8")
        if (!compact) visible(text(R.string.sniper_gust_clicks_format, text(R.string.sniper_direction_left_short), 18))
    }

    @Test fun compactGermanDirectionsIgnoreCountSigns() = directions(true)
    @Test fun expandedGermanDirectionsIgnoreCountSigns() {
        assertEquals("Windbereich", text(R.string.sniper_wind_bracket_title))
        assertNotEquals("WIND BRACKET", text(R.string.sniper_wind_bracket_title))
        directions(false)
        visible("Windbereich")
    }
    @Test @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun hebrewActualCard() {
        assertNotEquals("WIND BRACKET", text(R.string.sniper_wind_bracket_title))
        directions(false)
    }
    @Test fun expandedMetricsImperialMoaAndIndependentEnergyTruncation() {
        val metric = mutableStateOf(true)
        val energy = mutableStateOf(EnergyUnit.FOOT_POUNDS)
        val solution = mutableStateOf(hudSolution())
        rule.setContent { MaterialTheme { SniperElevationWindCard(solution.value, metric.value, energyUnit = energy.value) } }
        visible(text(R.string.sniper_drop_format, "-123.4 cm", "-7.9 MOA"))
        visible(text(R.string.sniper_flight_time_format, "0.68s"))
        visible(text(R.string.sniper_velocity_format, "567 m/s"))
        visible(text(R.string.sniper_energy_format, "738 ${EnergyUnit.FOOT_POUNDS.symbol}"))
        visible(text(R.string.sniper_apex_format, "45.6cm"))
        visible(text(R.string.sniper_danger_format, "12.3m"))
        visible(text(R.string.sniper_spin_format, "0.12"))
        visible(text(R.string.sniper_coriolis_format, "-0.23"))
        visible(text(R.string.sniper_lead_format, "0.4"))
        rule.runOnIdle { metric.value = false; energy.value = EnergyUnit.JOULES; solution.value = solution.value.copy(isMilOptic = false) }
        visible(text(R.string.sniper_drop_format, "-48.6\"", "-2.30 MIL"))
        visible(text(R.string.sniper_velocity_format, "1863 fps"))
        visible(text(R.string.sniper_energy_format, "1000 J"))
        visible(text(R.string.sniper_apex_format, "18.0\""))
        visible(text(R.string.sniper_danger_format, "13.5y"))
        rule.runOnIdle { solution.value = solution.value.copy(spinDriftMil = .01f, coriolisHorizontalMil = 0f, movingTargetLeadMil = .01f) }
        rule.onNodeWithText(text(R.string.sniper_spin_format, "0.01")).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.sniper_coriolis_format, "0.00")).assertDoesNotExist()
        rule.onNodeWithText(text(R.string.sniper_lead_format, "0.0")).assertDoesNotExist()
    }
    @Test fun compactOnlyMetricsAndUnusedFirePropsRemainInert() {
        var fires = 0
        rule.setContent { MaterialTheme { SniperElevationWindCard(hudSolution(), false, isCompact = true,
            onTriggerFire = { fires++ }, isSimulatingShot = true, energyUnit = EnergyUnit.JOULES) } }
        visible(text(R.string.sniper_velocity_format, "1863 fps"))
        visible(text(R.string.sniper_energy_format, "1000 J"))
        rule.onNodeWithText(text(R.string.sniper_gust_clicks_format, text(R.string.sniper_direction_right_short), 18)).assertDoesNotExist()
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
        rule.runOnIdle { assertEquals(0, fires) }
    }
    @Test fun zeroRetainsDirectionsAndNullIsUnavailable() {
        val solution = mutableStateOf<SniperFiringSolution?>(hudSolution().copy(elevationMil = 0f, windageMilAvg = 0f,
            windageMilGust = 0f, dialClicksElevation = 0, dialClicksWindageAvg = 0, dialClicksWindageGust = 0))
        rule.setContent { MaterialTheme { SniperElevationWindCard(solution.value, true) } }
        visible(text(R.string.sniper_dial_clicks_format, text(R.string.direction_up), 0))
        visible(text(R.string.sniper_dial_clicks_format, text(R.string.sniper_direction_right_short), 0))
        visible("${text(R.string.sniper_direction_up_short)} 0.0")
        visible("${text(R.string.sniper_direction_left_short)} 0.0-0.0")
        rule.runOnIdle { solution.value = null }
        visible(text(R.string.sniper_solution_unavailable))
        rule.onNodeWithText(text(R.string.turret_elevation_title)).assertDoesNotExist()
    }
}
