package com.eli.ballisticspec.domain.export

import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.TrajectoryPoint
import kotlin.test.Test
import kotlin.test.assertEquals

class BallisticCsvEncoderParityTest {
    @Test
    fun encodesRfc4180AndLiveCsvWithCrlfAndLocaleUsDecimals() {
        val points = listOf(
            TrajectoryPoint(
                distance = 250f,
                deviationCm = -18.64f,
                deviationInches = -7.34f,
                elevationMOA = 2.814f,
                elevationMIL = 0.82f,
                turretClicksQuarterMOA = 11,
                turretClicksTenthMIL = 8,
                remainingVelocityMps = 714.96f,
                remainingVelocityFps = 2345.67f,
                energyJoules = 2150.4f,
                flightTimeMs = 312.5f,
                windageMOA = 0.654f,
                windageMIL = 0.19f,
                windageGustMOA = 1.309f,
                windageGustMIL = 0.38f,
                leadMOA = 1.25f,
                leadMIL = 0.36f,
                dropInches = -7.34f,
                dropCm = -18.64f,
                machNumber = 2.114f,
                hitProbabilityPercent = 94.26f,
                dangerSpaceYards = 12.34f,
                dangerSpaceMeters = 11.28f,
                maxOrdinateInches = 4.56f,
                maxOrdinateCm = 11.58f
            )
        )
        val columns = BallisticColumn.entries

        val rfc = BallisticCsvEncoder.exportToRfc4180Csv(points, columns)
        val expectedRfc =
            "DISTANCE,ELEVATION_ANGLE,TURRET_CLICKS,WINDAGE_AVG,WINDAGE_GUST,MOVING_LEAD,DROP_OFFSET,REMAINING_VELOCITY,MACH_NUMBER,FLIGHT_TIME,ENERGY,HIT_PROBABILITY,DANGER_SPACE,MAX_ORDINATE\r\n" +
                "250,2.81,11 clk,0.65,1.31,1.25,-7.3,2345.7,2.11,0.313,2150,94.3%,12.3,4.6\r\n"
        assertEquals(expectedRfc, rfc)

        val liveMetric = BallisticCsvEncoder.encodeLiveCsv(points, listOf(BallisticColumn.DISTANCE, BallisticColumn.ELEVATION_ANGLE), isMetric = true)
        assertEquals("DISTANCE_M,ELEVATION_ANGLE_MOA\r\n250.0,2.81\r\n", liveMetric)
    }
}
