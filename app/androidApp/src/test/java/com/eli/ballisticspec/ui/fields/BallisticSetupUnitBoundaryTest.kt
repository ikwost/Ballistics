package com.eli.ballisticspec.ui.fields

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.AnnotatedString
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiAction
import com.eli.ballisticspec.ui.ballistics.components.BallisticTableSetupCard
import java.util.Locale
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticSetupUnitBoundaryTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var prior: Locale
    @Before fun setup() { prior=Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun restore() { Locale.setDefault(prior) }
    private val params = mutableStateOf(BallisticTrajectoryParams(muzzleVelocityMps=800.25f, unitSystem=MeasurementUnitSystem.METRIC))
    private val actions = mutableListOf<BallisticTableUiAction>()
    private fun mount() {
        rule.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            BallisticTableSetupCard(params.value, { action ->
                actions.add(action)
                when (action) {
                    is BallisticTableUiAction.ToggleUnitSystem -> params.value=params.value.copy(unitSystem=action.unitSystem)
                    is BallisticTableUiAction.UpdateMuzzleVelocity -> params.value=params.value.copy(muzzleVelocityMps=action.velocityMps)
                    else -> Unit
                }
            })
        } } }
        rule.onNodeWithText("Advanced Parameters").performScrollTo().performClick()
        rule.waitForIdle()
    }
    private fun velocity() = rule.onNode(hasSetTextAction() and hasText("Muzzle Velocity", substring=true))
    private fun raw(expected: String) = velocity().assert(SemanticsMatcher.expectValue(SemanticsProperties.InputText, AnnotatedString(expected)))
    @Test fun roundedMountAndActualUnitToggleRetainCanonicalBitsWithoutVelocityAction() {
        mount(); raw("800")
        rule.runOnIdle { assertTrue(actions.none { it is BallisticTableUiAction.UpdateMuzzleVelocity }) }
        rule.onNodeWithText("Imperial (yd, in, fps)").performScrollTo().performClick()
        raw("2625")
        rule.onNodeWithText("Metric (m, cm, m/s)").performScrollTo().performClick()
        raw("800")
        rule.runOnIdle {
            assertEquals(800.25f.toRawBits(), params.value.muzzleVelocityMps.toRawBits())
            assertTrue(actions.none { it is BallisticTableUiAction.UpdateMuzzleVelocity })
            assertEquals(2, actions.filterIsInstance<BallisticTableUiAction.ToggleUnitSystem>().size)
        }
    }
    @Test fun actualMetricFiniteEditEmitsMetricCanonicalAction() {
        mount(); velocity().performScrollTo().performTextReplacement("801.5"); raw("801.5")
        rule.runOnIdle {
            val updates=actions.filterIsInstance<BallisticTableUiAction.UpdateMuzzleVelocity>()
            assertEquals(1, updates.size); assertEquals(801.5f.toRawBits(), updates.single().velocityMps.toRawBits())
        }
    }
    @Test fun actualImperialFiniteEditEmitsMetersPerSecondCanonicalAction() {
        mount(); rule.onNodeWithText("Imperial (yd, in, fps)").performScrollTo().performClick()
        velocity().performScrollTo().performTextReplacement("2800"); raw("2800")
        rule.runOnIdle {
            val updates=actions.filterIsInstance<BallisticTableUiAction.UpdateMuzzleVelocity>()
            assertEquals(1, updates.size); assertEquals(853.44f.toRawBits(), updates.single().velocityMps.toRawBits())
        }
    }
}
