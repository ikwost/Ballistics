package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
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
class BallisticAmmunitionTemperaturePresentationTest {
    @get:Rule val rule = createComposeRule()
    private fun text(id: Int) = ApplicationProvider.getApplicationContext<android.content.Context>().getString(id)
    private fun render(enabled: Boolean, metric: Boolean, changed: (String) -> Unit = {}, toggle: (Boolean) -> Unit = {}, add: (MvTempNode) -> Unit = {}, remove: (Int) -> Unit = {}) {
        rule.setContent { MaterialTheme {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BallisticAmmunitionBallisticsSection(null, {}, "168", {}, ".5", {},
                    if (metric) "800" else "2800", changed, metric,
                    isMvTempTableEnabled = enabled, onToggleMvTempTable = toggle,
                    mvTempTable = listOf(MvTempNode(15f, 2800f)), onAddMvTempNode = add, onRemoveMvTempNode = remove)
            }
        } }
    }
    private fun assertManualVelocity(metric: Boolean, enabled: Boolean) {
        var changed: String? = null
        render(enabled, metric, { changed = it })
        rule.onNode(hasSetTextAction() and hasText(if (metric) "800" else "2800"))
            .performScrollTo().assertIsEnabled().performTextReplacement(if (metric) "850" else "2900")
        rule.runOnIdle { assertEquals(if (metric) "850" else "2900", changed) }
        rule.onNodeWithText(text(R.string.mv_temp_controlled_badge)).assertDoesNotExist()
    }
    @Test fun enabledTableKeepsManualFpsVelocityEditableWithoutControlledBadge() = assertManualVelocity(false, true)
    @Test fun enabledTableKeepsManualMetricVelocityEditableWithoutControlledBadge() = assertManualVelocity(true, true)
    @Test fun disabledTableKeepsManualVelocityEditableControl() = assertManualVelocity(false, false)
    @Test fun enabledTableRetainsToggleAddAndRemoveCallbacks() {
        var toggled: Boolean? = null
        var added: MvTempNode? = null
        var removed: Int? = null
        render(true, false, toggle = { toggled = it }, add = { added = it }, remove = { removed = it })
        rule.onNode(isToggleable()).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.mv_temp_add_node)).performScrollTo().performClick()
        rule.onNodeWithContentDescription(text(R.string.mv_temp_remove_node)).performScrollTo().performClick()
        rule.runOnIdle {
            assertEquals(false, toggled); assertEquals(0, removed)
            assertEquals(2800f, requireNotNull(added).velocityFps, 0f)
            assertEquals(25f, requireNotNull(added).temperatureCelsius, 0f)
        }
    }
}
