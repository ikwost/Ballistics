package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.TargetGeometryType
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import com.sun.management.ThreadMXBean
import java.lang.management.ManagementFactory
import java.util.Locale
import org.junit.Test

/** Run explicitly by class. These probes record distributions; they do not assert elapsed time. */
class CalculationPerformanceProbeTest {
    private val threadBean = (ManagementFactory.getThreadMXBean() as? ThreadMXBean)
        ?.takeIf { it.isThreadAllocatedMemorySupported }
        ?.also { if (!it.isThreadAllocatedMemoryEnabled) it.isThreadAllocatedMemoryEnabled = true }

    @Test
    fun recordTrajectorySniperWezAndGroupScaling() {
        println("PROBE_ENV java.version=${System.getProperty("java.version")} java.vm.name=${System.getProperty("java.vm.name")} java.vendor=${System.getProperty("java.vendor")} java.home=${System.getProperty("java.home")} os.name=${System.getProperty("os.name")} os.arch=${System.getProperty("os.arch")} host=${System.getenv("COMPUTERNAME") ?: "unknown"}")
        val tableParams = BallisticTrajectoryParams(
            muzzleVelocityMps = 800f,
            ballisticCoefficientG1 = 0.5f,
            sightHeightInches = 1.5f,
            zeroDistance = 100f,
            unitSystem = MeasurementUnitSystem.METRIC,
            customDistances = listOf(500f, 1000f, 1500f)
        )
        val atmosphere = AtmosphericConditions.standardSeaLevel()
        fun solve() = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = atmosphere,
            targetInput = SniperTargetInput(distanceMeters = 900f),
            windBracket = WindBracket(speedAverageMps = 4f)
        )
        val nominal = solve()
        val gong = TargetDimensions.forType(TargetGeometryType.CIRCULAR_GONG)
        val uncertainties = WezUncertainties(
            muzzleVelocitySdFps = 12f,
            rangeErrorSdPercent = 1.5f,
            windSpeedSdMps = 1f,
            riflePrecisionMoa = 0.6f
        )

        measure("table_1500m") { BallisticTrajectoryMath.calculateTrajectory(tableParams).points.size }
        measure("sniper_900m") { solve().remainingVelocityMps }
        measure("wez_1000draws") {
            MonteCarloWezSimulator.simulate(
                nominalSolution = nominal,
                targetDistanceMeters = 900f,
                targetDimensions = gong,
                uncertainties = uncertainties,
                randomSeed = 42L
            ).hitProbabilityPercent
        }
        for (size in listOf(25, 100, 400)) {
            val impacts = List(size) { i ->
                BulletImpact(i.toString(), PointF((i * 73 % 997).toFloat(), (i * 307 % 991).toFloat()))
            }
            measure("group_extreme_spread_$size") {
                BallisticMath.calculateExtremeSpread(impacts, 100f, 100f).extremeSpreadInches
            }
        }
    }

    private fun measure(label: String, operation: () -> Number) {
        repeat(20) { blackHole = operation().toDouble() }
        val timeNs = LongArray(21)
        val allocatedBytes = LongArray(21)
        for (sample in timeNs.indices) {
            val beforeBytes = threadBean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            val beforeNs = System.nanoTime()
            blackHole = operation().toDouble()
            timeNs[sample] = System.nanoTime() - beforeNs
            val afterBytes = threadBean?.getThreadAllocatedBytes(Thread.currentThread().id) ?: -1L
            allocatedBytes[sample] = if (beforeBytes < 0 || afterBytes < 0) -1 else afterBytes - beforeBytes
        }
        val sorted = timeNs.sorted()
        val allocation = if (allocatedBytes.all { it >= 0 }) {
            allocatedBytes.sorted().joinToString(",")
        } else "NOT_RUN"
        println(String.format(
            Locale.US,
            "MATH_PROBE %s n=%d median_ms=%.6f p90_ms=%.6f min_ms=%.6f max_ms=%.6f samples_ns=%s allocated_bytes=%s",
            label, sorted.size, sorted[10] / 1e6, sorted[18] / 1e6,
            sorted.first() / 1e6, sorted.last() / 1e6,
            timeNs.joinToString(","), allocation
        ))
    }

    companion object {
        @Volatile private var blackHole = 0.0
    }
}
