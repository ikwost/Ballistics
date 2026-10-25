package com.eli.ballisticspec.ui.target

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.mapper.nameRes
import com.eli.ballisticspec.ui.target.components.TargetGroupStatsCard
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** Opens the actual card picker, checks all technical values, selects each real row. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w600dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetTurretPickerLocalizationTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun exercise() {
        val selected = mutableListOf<TurretIncrement>()
        val r = ShotGroupResult(extremeSpreadInches = 1f, extremeSpreadMOA = 1f, extremeSpreadMIL = .3f,
            meanPointOfImpactXInches = 0f, meanPointOfImpactYInches = 0f,
            elevationOffsetMOA = 1f, windageOffsetMOA = 1f, elevationClicks = 4, windageClicks = 4,
            turretIncrement = TurretIncrement.MOA_QUARTER, shotCount = 3, furthestShotIndexA = 0, furthestShotIndexB = 1)
        rule.setContent { MaterialTheme { TargetGroupStatsCard(TargetCalibration(), null, r,
            onSelectTurretIncrement = selected::add) } }
        val technical = listOf(
            listOf("0.25 MOA", "0.26 in", "100 yd"), listOf("0.50 MOA", "0.52 in", "100 yd"),
            listOf("0.125 MOA", "0.13 in", "100 yd"), listOf("0.1 MIL", "1.0 cm", "100 m"),
            listOf("0.05 MIL", "0.5 cm", "100 m"))
        TurretIncrement.entries.forEachIndexed { index, option ->
            rule.onNodeWithContentDescription(context.getString(R.string.label_turret_clicks)).performClick()
            rule.onNodeWithText(context.getString(R.string.label_turret_clicks)).assertExists()
            technical.forEach { values ->
                val expected = String.format(Locale.US, context.getString(R.string.target_turret_increment_explanation_format), *values.toTypedArray())
                rule.onNodeWithText(expected).assertExists()
            }
            rule.onAllNodesWithText(context.getString(option.nameRes)).onLast().performClick()
            rule.runOnIdle { assertEquals(TurretIncrement.entries.take(index + 1), selected) }
            rule.onNodeWithText(context.getString(R.string.label_turret_clicks)).assertDoesNotExist()
        }
    }
    @Test fun actualGermanPickerLabelsAndAllFiveSelections() = exercise()
    @Test @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun actualHebrewPickerLabelsAndAllFiveSelections() = exercise()
}
