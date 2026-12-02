package com.eli.ballisticspec.feature.sniper.ui.components

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableFloatStateOf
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w600dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperTurretLocalizationTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun text(key: Int, vararg args: Any) = String.format(Locale.US, context.getString(key), *args)
    private fun visible(value: String) { rule.onNodeWithText(value).assertExists() }
    private fun directions() {
        val state = mutableStateOf(hudSolution())
        rule.setContent { MaterialTheme { SniperLargeTurretDialView(state.value, true) } }
        visible(text(R.string.direction_up))
        visible(text(R.string.sniper_direction_right_short))
        visible("23"); visible("12"); visible("2.3 MIL"); visible("1.2 MIL")
        visible(text(R.string.sniper_turret_gust_clicks_format, text(R.string.sniper_direction_left_short), 18))
        visible(text(R.string.sniper_turret_drop_format, "-123.4 cm"))
        visible(text(R.string.sniper_turret_hold_format, "1.8", "MIL"))
        rule.runOnIdle { state.value = state.value.copy(dialDirectionElevation = VerticalDirection.DOWN, dialDirectionWindage = HorizontalDirection.LEFT,
            dialClicksElevation = 23, dialClicksWindageAvg = -12, dialClicksWindageGust = 18) }
        visible(text(R.string.direction_down)); visible(text(R.string.sniper_direction_left_short))
        visible("23"); visible("12")
        visible(text(R.string.sniper_turret_gust_clicks_format, text(R.string.sniper_direction_right_short), 18))
    }
    @Test fun germanActualDialsKeepDirectionsSeparateFromCounts() {
        assertEquals("Verstelltürme - Cockpit", text(R.string.sniper_turret_cockpit_title))
        assertNotEquals("OPTIC TURRET COCKPIT", text(R.string.sniper_turret_cockpit_title))
        directions(); visible("Verstelltürme - Cockpit")
    }
    @Test @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun hebrewActualDials() {
        assertNotEquals("OPTIC TURRET COCKPIT", text(R.string.sniper_turret_cockpit_title))
        directions(); visible(text(R.string.sniper_turret_cockpit_title))
    }
    @Test fun allFiveIncrementsAndImperialMoaNumbers() {
        val state = mutableStateOf(hudSolution().copy(isMilOptic = false))
        rule.setContent { MaterialTheme { SniperLargeTurretDialView(state.value, false) } }
        val labels = listOf(TurretIncrement.MOA_QUARTER to R.string.turret_quarter_moa,
            TurretIncrement.MOA_HALF to R.string.turret_half_moa,
            TurretIncrement.MOA_EIGHTH to R.string.turret_eighth_moa,
            TurretIncrement.MIL_TENTH to R.string.turret_tenth_mil,
            TurretIncrement.MIL_HALF_TENTH to R.string.turret_half_tenth_mil)
        for ((increment, key) in labels) {
            rule.runOnIdle { state.value = state.value.copy(turretIncrement = increment) }
            visible(text(R.string.sniper_turret_increment_clicks_format, text(key)))
            visible("7.9 MOA"); visible("4.1 MOA")
            visible(text(R.string.sniper_turret_drop_format, "-48.6\""))
            visible(text(R.string.sniper_turret_hold_format, "6.2", "MOA"))
        }
    }
    @Test fun bothRealTogglesPartialAllDialedAndReset() {
        val dialedElevation = mutableFloatStateOf(0f)
        val dialedWindage = mutableFloatStateOf(0f)
        rule.setContent {
            MaterialTheme {
                SniperLargeTurretDialView(
                    solution = hudSolution(),
                    isMetric = true,
                    dialedElevationMil = dialedElevation.floatValue,
                    dialedWindageMil = dialedWindage.floatValue,
                    onUpdateDialedTurret = { elev, wind ->
                        dialedElevation.floatValue = elev
                        dialedWindage.floatValue = wind
                    }
                )
            }
        }
        visible(text(R.string.sniper_turrets_ready))
        rule.onNodeWithText(text(R.string.sniper_turrets_reset)).assertDoesNotExist()
        rule.onAllNodesWithText(text(R.string.sniper_turret_tap_dialed)).assertCountEquals(2)
        rule.onAllNodesWithText(text(R.string.sniper_turret_tap_dialed))[0].performClick()
        visible(text(R.string.sniper_turret_dialed)); visible(text(R.string.sniper_turrets_ready))
        visible(text(R.string.sniper_turrets_reset))
        rule.onNodeWithText(text(R.string.sniper_turret_tap_dialed)).performClick()
        rule.onAllNodesWithText(text(R.string.sniper_turret_dialed)).assertCountEquals(2)
        visible(text(R.string.sniper_turrets_all_dialed))
        assertTrue(text(R.string.sniper_turret_dialed).contains('\u2713'))
        rule.onAllNodes(hasText("Ã", substring = true) or hasText("â", substring = true)).assertCountEquals(0)
        rule.onAllNodesWithText(text(R.string.sniper_turret_dialed))[1].performClick()
        visible(text(R.string.sniper_turrets_ready))
        rule.onNodeWithText(text(R.string.sniper_turrets_reset)).performClick()
        rule.onAllNodesWithText(text(R.string.sniper_turret_tap_dialed)).assertCountEquals(2)
        rule.onNodeWithText(text(R.string.sniper_turrets_reset)).assertDoesNotExist()
    }
    @Test fun zeroAndNullUnavailable() {
        val state = mutableStateOf<SniperFiringSolution?>(hudSolution().copy(dialClicksElevation = 0, dialClicksWindageAvg = 0,
            dialClicksWindageGust = 0, elevationMil = 0f, windageMilAvg = 0f, windageMilGust = 0f))
        rule.setContent { MaterialTheme { SniperLargeTurretDialView(state.value, true) } }
        visible(text(R.string.direction_up)); visible(text(R.string.sniper_direction_right_short))
        rule.onAllNodesWithText("0").assertCountEquals(2)
        rule.onAllNodesWithText("0.0 MIL").assertCountEquals(2)
        rule.runOnIdle { state.value = null }
        visible(text(R.string.sniper_solution_unavailable))
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }
}
