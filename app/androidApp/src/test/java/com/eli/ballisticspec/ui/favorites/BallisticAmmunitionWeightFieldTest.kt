package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.components.BallisticAmmunitionBallisticsSection
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletWeightEditor
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BallisticAmmunitionWeightFieldTest {
    @get:Rule val rule = createComposeRule()
    private val source = MutableStateFlow(AddEditProfileUiState(bulletGrain = "62"))
    private val settings = MutableStateFlow(UserSettings(bulletWeightUnit = BulletWeightUnit.GRAMS))
    private val commits = mutableListOf<String>()
    private fun content() {
        rule.setContent {
            val scope = rememberCoroutineScope()
            val editor = remember { ProfileBulletWeightEditor(source, settings, scope) {
                commits += it; source.value = source.value.copy(bulletGrain = it)
            } }
            val currentField by editor.state.collectAsState()
            val field = currentField
            MaterialTheme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    BallisticAmmunitionBallisticsSection(selectedAmmoPreset = null, onAmmoPresetSelected = {},
                        bulletGrain = field.text,
                        onBulletGrainChange = { editor.edit(it, field.unit, field.generation) },
                        bulletWeightUnit = field.unit, ballisticCoefficient = ".5",
                        onBallisticCoefficientChange = {}, velocityValue = "2800", onVelocityValueChange = {},
                        isVelocityMps = false,
                        grainErrorMessage = if (source.value.bulletGrain == ".") "Invalid weight" else null)
                }
            }
        }
        rule.waitForIdle()
    }
    private fun weightField() = rule.onNode(hasSetTextAction() and hasText("Bullet Weight"))
    @Test fun gramsBadgeAndValueReflectIndependentSetting() {
        content()
        weightField().assertTextContains("4.01753242")
        weightField().assertTextContains("4.01753242 g")
        rule.runOnIdle { assertEquals("62", source.value.bulletGrain); assertTrue(commits.isEmpty()) }
    }
    @Test fun editCommitsCanonicalGrainsAndKeepsTrailingDecimal() {
        content(); weightField().performTextReplacement("10.")
        weightField().assertTextContains("10.")
        rule.runOnIdle { assertEquals(154.3235835294, source.value.bulletGrain.toDouble(), .000001) }
    }
    @Test fun externalPresetAndUnitChangeDoNotCommitFormattedValues() {
        content()
        rule.runOnIdle { source.value = source.value.copy(bulletGrain = "175") }
        weightField().assertTextContains("11.33980925")
        rule.runOnIdle { settings.value = settings.value.copy(bulletWeightUnit = BulletWeightUnit.GRAINS) }
        weightField().assertTextContains("175")
        weightField().assertTextContains("175 gr")
        rule.runOnIdle { assertEquals("175", source.value.bulletGrain); assertTrue(commits.isEmpty()) }
    }
    @Test fun incompleteEditRemainsVisibleWithError() {
        content(); weightField().performTextReplacement(".")
        weightField().assertTextContains(".")
        rule.onNodeWithText("Invalid weight", substring = true).assertExists()
        rule.runOnIdle { assertEquals(".", source.value.bulletGrain) }
    }
}
