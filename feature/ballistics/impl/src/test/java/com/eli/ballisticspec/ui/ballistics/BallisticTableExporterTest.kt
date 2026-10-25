package com.eli.ballisticspec.ui.ballistics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BallisticTableExporterTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `exportTableBitmap creates valid cached png file`() = runTest {
        val params = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.RIMFIRE_22LR,
            zeroDistance = 50f,
            muzzleVelocityMps = 320f,
            ballisticCoefficientG1 = 0.12f,
            sightHeightInches = 1.5f,
            riserHeightInches = 0f
        )
        val state = BallisticTableUiState.Success(
            params = params,
            selectedColumns = kotlinx.collections.immutable.persistentSetOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION_ANGLE),
            selectedCorrectionUnit = AngularCorrectionUnit.MOA,
            result = BallisticTrajectoryResult(
                params = params,
                points = emptyList(),
                nearZeroDistance = 15f,
                farZeroDistance = 50f,
                apexDistance = 30f,
                apexHeightDeviation = 1.2f
            )
        )
        
        val file = BallisticTableExporter.exportTableBitmap(context, state)
        assertNotNull(file)
        org.junit.Assert.assertTrue(file?.exists() == true)
        org.junit.Assert.assertTrue(file?.length() ?: 0L > 0L)
        file?.delete()
    }

    @Test
    fun `exportToRfc4180Csv enforces Locale US decimal dot under European locale`() {
        val originalLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)

            val testPoint = com.eli.ballisticspec.core.model.TrajectoryPoint(
                distance = 100f,
                deviationCm = -5.87f,
                deviationInches = -2.31f,
                elevationMOA = 2.21f,
                elevationMIL = 0.64f,
                turretClicksQuarterMOA = 9,
                turretClicksTenthMIL = 6,
                remainingVelocityMps = 750.5f,
                remainingVelocityFps = 2462.3f,
                energyJoules = 2800f,
                flightTimeMs = 135f,
                windageMOA = 1.45f,
                windageGustMOA = 2.18f,
                leadMOA = 3.12f,
                dropInches = -2.31f,
                machNumber = 0.95f,
                hitProbabilityPercent = 88.5f,
                dangerSpaceYards = 14.2f,
                maxOrdinateInches = 3.4f
            )

            val columns = listOf(
                BallisticColumn.DISTANCE,
                BallisticColumn.ELEVATION_ANGLE,
                BallisticColumn.TURRET_CLICKS,
                BallisticColumn.WINDAGE_AVG,
                BallisticColumn.DROP_OFFSET,
                BallisticColumn.MACH_NUMBER
            )

            val csv = BallisticTableExporter.exportToRfc4180Csv(listOf(testPoint), columns)

            // Must end with RFC-4180 CRLF
            org.junit.Assert.assertTrue("CSV must contain CRLF line endings", csv.contains("\r\n"))

            // Verify header
            val lines = csv.split("\r\n").filter { it.isNotEmpty() }
            org.junit.Assert.assertEquals(2, lines.size)
            org.junit.Assert.assertEquals("DISTANCE,ELEVATION_ANGLE,TURRET_CLICKS,WINDAGE_AVG,DROP_OFFSET,MACH_NUMBER", lines[0])

            // Verify data row uses '.' not ',' for decimals
            val dataRow = lines[1]
            org.junit.Assert.assertEquals("100,2.21,9 clk,1.45,-2.3,0.95", dataRow)
            org.junit.Assert.assertFalse("Data fields must not contain decimal commas", dataRow.contains("2,21"))
        } finally {
            java.util.Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `exportTableCsv creates valid cached csv file`() = runTest {
        val params = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.WIN_308_M118LR,
            zeroDistance = 100f
        )
        val state = BallisticTableUiState.Success(
            params = params,
            selectedColumns = kotlinx.collections.immutable.persistentSetOf(
                BallisticColumn.DISTANCE,
                BallisticColumn.ELEVATION_ANGLE,
                BallisticColumn.MACH_NUMBER
            ),
            result = BallisticTrajectoryResult(
                params = params,
                points = listOf(
                    com.eli.ballisticspec.core.model.TrajectoryPoint(
                        distance = 100f,
                        deviationCm = 0f,
                        deviationInches = 0f,
                        elevationMOA = 0f,
                        elevationMIL = 0f,
                        turretClicksQuarterMOA = 0,
                        turretClicksTenthMIL = 0,
                        remainingVelocityMps = 750f,
                        remainingVelocityFps = 2460f,
                        energyJoules = 3200f,
                        flightTimeMs = 125f,
                        machNumber = 0.98f
                    )
                ),
                nearZeroDistance = null,
                farZeroDistance = 100f,
                apexDistance = 55f,
                apexHeightDeviation = 1.8f
            )
        )

        val file = BallisticTableExporter.exportTableCsv(context, state)
        assertNotNull(file)
        org.junit.Assert.assertTrue(file?.exists() == true)
        org.junit.Assert.assertTrue(file?.name?.endsWith(".csv") == true)
        val content = file?.readText() ?: ""
        org.junit.Assert.assertTrue(content.contains("DISTANCE_YD,ELEVATION_ANGLE_MOA,MACH_NUMBER"))
        org.junit.Assert.assertTrue(content.contains("100.0,0.00,0.98"))
        file?.delete()
    }

    private fun fractionalState(metric: Boolean, empty: Boolean = false): BallisticTableUiState.Success {
        val params = BallisticTrajectoryParams(unitSystem = if (metric) com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC else com.eli.ballisticspec.core.model.MeasurementUnitSystem.IMPERIAL)
        val point = com.eli.ballisticspec.core.model.TrajectoryPoint(distance = 25.5f,
            deviationCm = 99f, deviationInches = -2.3f, elevationMOA = 2.21f, elevationMIL = 77f,
            turretClicksQuarterMOA = 9, turretClicksTenthMIL = 88,
            remainingVelocityMps = 111f, remainingVelocityFps = 2462.3f,
            energyJoules = 2800f, flightTimeMs = 135f, windageMOA = 1.45f,
            windageGustMOA = 2.18f, leadMOA = 3.12f, dropInches = -2.31f,
            machNumber = .95f, hitProbabilityPercent = 88.5f, dangerSpaceYards = 14.2f, maxOrdinateInches = 3.4f)
        return BallisticTableUiState.Success(params = params,
            result = BallisticTrajectoryResult(params = params, points = if (empty) emptyList() else listOf(point), nearZeroDistance = null, farZeroDistance = 100f, apexDistance = 50f, apexHeightDeviation = 1f),
            selectedColumns = kotlinx.collections.immutable.persistentSetOf(*BallisticColumn.entries.reversed().toTypedArray()),
            selectedCorrectionUnit = AngularCorrectionUnit.MIL)
    }
    private suspend fun verifyLiveCsv(metric: Boolean) {
        val original = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY)
            val file = requireNotNull(BallisticTableExporter.exportTableCsv(context, fractionalState(metric)))
            val bytes = file.readBytes()
            val csv = bytes.toString(Charsets.UTF_8)
            val distanceHeader = if (metric) "DISTANCE_M" else "DISTANCE_YD"
            org.junit.Assert.assertEquals(distanceHeader + ",ELEVATION_ANGLE_MOA,TURRET_CLICKS_QUARTER_MOA,WINDAGE_AVG_MOA,WINDAGE_GUST_MOA,MOVING_LEAD_MOA,DROP_OFFSET_IN,REMAINING_VELOCITY_FPS,MACH_NUMBER,FLIGHT_TIME_S,ENERGY_J,HIT_PROBABILITY_PCT,DANGER_SPACE_YD,MAX_ORDINATE_IN\r\n" +
                "25.5,2.21,9 clk,1.45,2.18,3.12,-2.3,2462.3,0.95,0.135,2800,88.5%,14.2,3.4\r\n", csv)
            org.junit.Assert.assertEquals(25.5f, csv.split("\r\n")[1].split(',')[0].toFloat(), 0f)
            org.junit.Assert.assertFalse(bytes.take(3) == listOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            file.delete()
        } finally { java.util.Locale.setDefault(original) }
    }
    @Test fun liveMetricCsvLabelsActualFieldsAndPreservesFractionalDistance() = runTest { verifyLiveCsv(true) }
    @Test fun liveImperialCsvLabelsActualFieldsAndPreservesFractionalDistance() = runTest { verifyLiveCsv(false) }
    @Test fun emptyLiveCsvRetainsUnitHeaderAndSelectedEnumOrder() = runTest {
        val state = fractionalState(true, true).copy(selectedColumns = kotlinx.collections.immutable.persistentSetOf(BallisticColumn.ENERGY, BallisticColumn.DISTANCE))
        val file = requireNotNull(BallisticTableExporter.exportTableCsv(context, state))
        org.junit.Assert.assertEquals("DISTANCE_M,ENERGY_J\r\n", file.readText(Charsets.UTF_8))
        file.delete()
    }
    @Test fun pendingSelectedUnitDoesNotRelabelExistingResultSnapshot() = runTest {
        val oldResultState = fractionalState(false)
        val pendingMetric = oldResultState.copy(params = oldResultState.params.copy(unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC))
        val file = requireNotNull(BallisticTableExporter.exportTableCsv(context, pendingMetric))
        org.junit.Assert.assertTrue(file.readText(Charsets.UTF_8).startsWith("DISTANCE_YD,"))
        org.junit.Assert.assertEquals(25.5f, file.readText(Charsets.UTF_8).split("\r\n")[1].split(',')[0].toFloat(), 0f)
        file.delete()
    }
}
