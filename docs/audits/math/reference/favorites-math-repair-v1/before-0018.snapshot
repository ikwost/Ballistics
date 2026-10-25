package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.eli.ballisticspec.core.model.MvTempNode
import com.eli.ballisticspec.ui.favorites.components.BallisticAmmunitionBallisticsSection
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MvTemperatureNodeButtonTest {
    @get:Rule val rule = createComposeRule()
    private fun clickNode(raw: String, metric: Boolean, previous: List<MvTempNode> = emptyList()): MvTempNode {
        var actual: MvTempNode? = null
        rule.setContent { MaterialTheme {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BallisticAmmunitionBallisticsSection(selectedAmmoPreset = null, onAmmoPresetSelected = {},
                    bulletGrain = "168", onBulletGrainChange = {}, ballisticCoefficient = ".5",
                    onBallisticCoefficientChange = {}, velocityValue = raw, onVelocityValueChange = {},
                    isVelocityMps = metric, isMvTempTableEnabled = true, mvTempTable = previous,
                    onAddMvTempNode = { actual = it })
            }
        } }
        rule.onNodeWithText("+ Add Temperature Node").performScrollTo().performClick()
        rule.runOnIdle { assertNotNull(actual) }
        return requireNotNull(actual)
    }
    @Test fun metricVelocityButtonCreatesCanonicalFpsNode() {
        val actual = clickNode("800", true)
        assertEquals(2624.671916f, actual.velocityFps, .001f)
        assertEquals(15f, actual.temperatureCelsius, 0f)
    }
    @Test fun imperialVelocityButtonPreservesFpsAndCelsiusSequence() {
        val actual = clickNode("2800", false, listOf(MvTempNode(25f, 2700f)))
        assertEquals(2800f, actual.velocityFps, 0f)
        assertEquals(35f, actual.temperatureCelsius, 0f)
    }
}
