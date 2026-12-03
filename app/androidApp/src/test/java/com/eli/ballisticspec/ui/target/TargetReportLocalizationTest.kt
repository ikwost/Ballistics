package com.eli.ballisticspec.ui.target

import android.content.ClipboardManager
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

/** Exercises the real card's Copy Adjustments callback and Android clipboard. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w600dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetReportLocalizationTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun text(key: Int, vararg args: Any) = String.format(Locale.US, context.getString(key), *args)
    private fun result() = ShotGroupResult(
        extremeSpreadInches = 1.234f, extremeSpreadMOA = 2.345f, extremeSpreadMIL = .68f,
        meanPointOfImpactXInches = .2f, meanPointOfImpactYInches = -.4f,
        elevationOffsetMOA = -2.375f, windageOffsetMOA = 1.125f,
        elevationClicks = 7, windageClicks = -3, turretIncrement = TurretIncrement.MOA_QUARTER,
        shotCount = 5, furthestShotIndexA = 0, furthestShotIndexB = 1, meanRadiusInches = .12345f)

    private fun copy(r: ShotGroupResult = result(), c: TargetCalibration = TargetCalibration(distanceValue = 123.9f),
                     name: String? = "User %1\$s .308 אבجد") {
        val group = name?.let { ShotGroup(id = "user", name = it, colorHex = 0xFFFF0000) }
        rule.setContent { MaterialTheme { TargetGroupStatsCard(c, group, r, showGroupRow = true) } }
        if (name != null) rule.onNodeWithText(text(R.string.label_group_name_format, name)).assertExists()
        rule.onNodeWithContentDescription(text(R.string.btn_expand_details)).performClick()
        rule.onNodeWithText(text(R.string.btn_copy_adjustments)).performScrollTo().performClick()
        rule.runOnIdle {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val actual = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            val elevation = if (c.gunType == GunTypePreset.AR15 && c.isRiserAbsent) r.frontSightElevationClicks ?: r.elevationClicks else r.elevationClicks
            val lines = mutableListOf(
                text(R.string.target_zero_report_title_format, text(R.string.label_group_name_format, name ?: "A"), r.shotCount),
                text(R.string.target_zero_report_range_turret_format, text(R.string.add_distance), c.distanceValue.toInt(),
                    text(if (c.distanceUnit == DistanceUnit.YARDS) R.string.unit_yards_label else R.string.unit_meters_label),
                    text(R.string.label_turret, text(c.turretIncrement.nameRes))),
                "----------------------------------------",
                text(R.string.target_zero_report_dial_format, text(R.string.turret_elevation_title), text(R.string.label_clicks_format, kotlin.math.abs(elevation)),
                    text(if (elevation >= 0) R.string.direction_up else R.string.direction_down), String.format(Locale.US, "%+.2f MOA", r.elevationOffsetMOA)),
                text(R.string.target_zero_report_dial_format, text(R.string.turret_windage_title), text(R.string.label_clicks_format, kotlin.math.abs(r.windageClicks)),
                    text(if (r.windageClicks >= 0) R.string.direction_right else R.string.direction_left), String.format(Locale.US, "%+.2f MOA", r.windageOffsetMOA)),
                "----------------------------------------",
                text(R.string.target_zero_report_spread_format, String.format(Locale.US, "%.2f in", r.extremeSpreadInches), String.format(Locale.US, "%.2f MOA", r.extremeSpreadMOA)))
            if (r.meanRadiusInches > .001f) lines += text(R.string.label_mean_radius) + ":    " + String.format(Locale.US, "%.3f in", r.meanRadiusInches)
            assertEquals(lines.joinToString("\n", postfix = "\n"), actual)
        }
    }
    @Test fun actualGermanClipboardPreservesNameClicksSignedMoaAndCanonicalUnits() = copy()
    @Test @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun actualHebrewClipboard() = copy()
    @Test @Config(sdk = [34], qualifiers = "ar-w600dp-h1600dp")
    fun actualArabicClipboard() = copy()
    @Test @Config(sdk = [34], qualifiers = "fa-w600dp-h1600dp")
    fun actualPersianClipboard() = copy()
    @Test fun zeroClicksRetainUpAndRightAndFallbackGroup() = copy(result().copy(elevationClicks = 0, windageClicks = 0, meanRadiusInches = 0f), name = null)
    @Test fun thresholdMeanRadiusOmittedAndMetersTruncated() = copy(result().copy(meanRadiusInches = .001f), TargetCalibration(distanceValue = 99.9f, distanceUnit = DistanceUnit.METERS, unit = MeasurementUnit.CENTIMETERS))
    @Test fun aboveThresholdMeanRadiusIncluded() = copy(result().copy(meanRadiusInches = .00101f))
    @Test fun positiveWindageUsesRightWithoutLosingNegativeSignedOffset() = copy(result().copy(windageClicks = 9, windageOffsetMOA = -1.125f))
    @Test fun ar15FrontSightCountKeepsSeparateSignedMoa() = copy(result().copy(frontSightElevationClicks = -2), TargetCalibration(gunType = GunTypePreset.AR15, riserHeightInches = 0f))
    @Test fun ar15NullFrontSightFallsBackToElevation() = copy(result().copy(elevationClicks = -7), TargetCalibration(gunType = GunTypePreset.AR15, riserHeightInches = 0f), name = "")
    @Test fun ar15WithRiserRetainsScopeCount() = copy(result().copy(frontSightElevationClicks = -2), TargetCalibration(gunType = GunTypePreset.AR15, riserHeightInches = 1f))
}
