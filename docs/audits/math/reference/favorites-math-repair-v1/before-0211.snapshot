package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import org.junit.Assert.*
import org.junit.Test

/** Seeded actual-output snapshots; repeatability/compatibility, not an independent physical oracle. */
class WezSummaryMechanicalSnapshotTest {
    @Test fun captureExactSeededMechanicalOutputs() {
        val f = WezSummaryFixtures
        val cases = listOf("zero" to f.noError,
            "angle" to f.noError.copy(windAngleSdDegrees = 30f),
            "wind" to f.noError.copy(windSpeedSdMps = 1f),
            "precision" to f.noError.copy(riflePrecisionMoa = 1f),
            "clutter_zero" to f.noError.copy(terrainClutterEnabled = true),
            "range_precision" to f.noError.copy(rangeErrorSdPercent = .3f, riflePrecisionMoa = 1f, terrainClutterEnabled = true),
            "cant_mv" to f.noError.copy(cantErrorSdDegrees = 1f, muzzleVelocitySdFps = 41.88f),
            "dial_precision" to f.noError.copy(riflePrecisionMoa = 1f, aimingMethod = AimingMethod.TURRET_DIAL))
        for ((name, u) in cases) {
            val a = f.run(u); val b = f.run(u)
            val bits = a.impactCoordinatesPacked.map { it.toBits() }.toIntArray()
            assertArrayEquals(bits, b.impactCoordinatesPacked.map { it.toBits() }.toIntArray())
            assertEquals(a.hitsCount, b.hitsCount); assertEquals(a.wilsonInterval, b.wilsonInterval)
            assertEquals(a.ellipse50, b.ellipse50); assertEquals(a.ellipse90, b.ellipse90)
            assertEquals(a.elevationSpreadCm.toBits(), b.elevationSpreadCm.toBits())
            assertEquals(a.windageSpreadCm.toBits(), b.windageSpreadCm.toBits())
            val metrics = listOf(a.hitProbabilityPercent, a.elevationSpreadCm, a.windageSpreadCm,
                a.wilsonInterval.pointEstimatePercent, a.wilsonInterval.lowerBoundPercent,
                a.wilsonInterval.upperBoundPercent, a.wilsonInterval.marginOfErrorPercent,
                a.ellipse50.semiMajorAxisCm, a.ellipse50.semiMinorAxisCm, a.ellipse50.tiltAngleDegrees,
                a.ellipse90.semiMajorAxisCm, a.ellipse90.semiMinorAxisCm, a.ellipse90.tiltAngleDegrees)
            println("W08_MECHANICAL name=$name seed=42 hits=${a.hitsCount} n=${a.totalRounds} metric_bits=${metrics.joinToString(",") { it.toBits().toString() }} packed_bits=${bits.joinToString(",")}")
        }
    }
}
